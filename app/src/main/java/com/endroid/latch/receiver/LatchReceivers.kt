package com.endroid.latch.receiver

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.endroid.latch.data.RuleStore
import com.endroid.latch.engine.AppWatchService
import com.endroid.latch.engine.LatchMonitorService
import com.endroid.latch.engine.RuleEngine
import com.endroid.latch.engine.TimeScheduler
import com.endroid.latch.widget.LatchWidgetProvider
import kotlin.concurrent.thread

/** Boot, app update and clock changes: all are delivered to the manifest and may start the monitor. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action !in REARM_ACTIONS) return
        val app = context.applicationContext
        // After a reboot, joining Wi-Fi is a new connection, not a leftover from before.
        if (action == Intent.ACTION_BOOT_COMPLETED) {
            app.getSharedPreferences("latch_net", Context.MODE_PRIVATE).edit()
                .putBoolean("wifi", false).remove("ssid").apply()
        }
        TimeScheduler.rescheduleAll(app)
        AppWatchService.refresh(app)
        LatchMonitorService.refresh(app)
        if (action == Intent.ACTION_BOOT_COMPLETED) {
            RuleEngine.onBoot(app)
            holdWhileRunning()
        }
    }

    private companion object {
        val REARM_ACTIONS = setOf(
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}

/** Keeps the process alive (up to the broadcast limit) while actions started by this broadcast run. */
private fun BroadcastReceiver.holdWhileRunning() {
    val pending = goAsync() ?: return
    thread {
        RuleEngine.awaitIdle(8_000L)
        pending.finish()
    }
}

class PowerReceiver : BroadcastReceiver() {
    /** Level and plug state last evaluated: BATTERY_CHANGED also fires for voltage and temperature. */
    private var lastState = ""

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        when (intent?.action) {
            Intent.ACTION_POWER_CONNECTED -> RuleEngine.onPowerConnected(app, true)
            Intent.ACTION_POWER_DISCONNECTED -> RuleEngine.onPowerConnected(app, false)
            Intent.ACTION_BATTERY_CHANGED, Intent.ACTION_BATTERY_LOW, Intent.ACTION_BATTERY_OKAY -> {
                val pct = batteryPercent(context, intent)
                val state = "$pct:${intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)}"
                if (pct >= 0 && state != lastState) {
                    lastState = state
                    RuleEngine.onBattery(app, pct)
                }
            }
        }
    }

    companion object {
        fun batteryPercent(context: Context, intent: Intent?): Int {
            if (intent != null && intent.hasExtra(BatteryManager.EXTRA_LEVEL)) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (level >= 0) return (level * 100) / scale
            }
            val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
            return if (level >= 0) (level * 100) / scale else -1
        }
    }
}

class HeadsetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // The current state is replayed on registration; that is not someone plugging in.
        if (intent?.action != Intent.ACTION_HEADSET_PLUG || isInitialStickyBroadcast) return
        val state = intent.getIntExtra("state", -1)
        if (state == 1) RuleEngine.onHeadphones(context.applicationContext, true)
        if (state == 0) RuleEngine.onHeadphones(context.applicationContext, false)
    }
}

class ConnectivityReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        when (intent?.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED, BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                val device: BluetoothDevice? = try {
                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                } catch (_: Exception) { null }
                // Reading the name needs the Bluetooth permission on Android 12+; fall back to the address.
                val name = try { device?.name } catch (_: SecurityException) { null }
                RuleEngine.onBluetooth(app, intent.action == BluetoothDevice.ACTION_ACL_CONNECTED, name, device?.address)
            }
            Intent.ACTION_SCREEN_ON -> RuleEngine.onScreen(app, true)
            Intent.ACTION_SCREEN_OFF -> RuleEngine.onScreen(app, false)
            Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                val on = intent.getBooleanExtra("state", false)
                RuleEngine.onAirplane(app, on)
            }
            Intent.ACTION_MEDIA_MOUNTED -> RuleEngine.onMediaMounted(app)
        }
    }
}

class DailyAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION) return
        val app = context.applicationContext
        val ruleId = intent.getStringExtra(EXTRA_RULE_ID)
        val store = RuleStore(app)
        store.load().find { it.id == ruleId && it.enabled }?.let { RuleEngine.runChecked(app, it) }
        TimeScheduler.rescheduleAll(app)
        holdWhileRunning()
    }

    companion object {
        const val ACTION = "com.endroid.latch.DAILY_ALARM"
        const val EXTRA_RULE_ID = "rule_id"
    }
}

/** Plugin API: other apps send broadcasts to fire CUSTOM_BROADCAST rules or run a rule by id. */
class PluginReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val app = context.applicationContext
        // The Settings switch "Plugin API" used to only gate outgoing broadcasts.
        if (!com.endroid.latch.data.SettingsStore(app).pluginApiEnabled) return
        when (intent.action) {
            ACTION_FIRE_TRIGGER -> {
                val custom = intent.getStringExtra(EXTRA_TRIGGER)
                if (!custom.isNullOrBlank()) RuleEngine.onCustomBroadcast(app, custom)
            }
            ACTION_RUN_RULE -> {
                val id = intent.getStringExtra(EXTRA_RULE_ID) ?: return
                RuleStore(app).load().find { it.id == id && it.enabled }?.let {
                    RuleEngine.runChecked(app, it)
                }
            }
        }
        holdWhileRunning()
    }

    companion object {
        const val ACTION_FIRE_TRIGGER = "com.endroid.latch.api.FIRE_TRIGGER"
        const val ACTION_RUN_RULE = "com.endroid.latch.api.RUN_RULE"
        const val EXTRA_TRIGGER = "trigger"
        const val EXTRA_RULE_ID = "rule_id"
    }
}

class WidgetToggleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_TOGGLE) return
        val id = intent.getStringExtra("rule_id") ?: return
        val store = RuleStore(context)
        val rule = store.load().find { it.id == id } ?: return
        store.setEnabled(id, !rule.enabled)
        LatchWidgetProvider.refreshAll(context)
    }

    companion object {
        const val ACTION_TOGGLE = "com.endroid.latch.WIDGET_TOGGLE"
    }
}
