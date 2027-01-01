package com.endroid.latch.engine

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.endroid.latch.MainActivity
import com.endroid.latch.R
import com.endroid.latch.data.RuleStore
import com.endroid.latch.data.SettingsStore
import com.endroid.latch.receiver.ConnectivityReceiver
import com.endroid.latch.receiver.HeadsetReceiver
import com.endroid.latch.receiver.PowerReceiver
import com.endroid.latch.receiver.SystemEventReceiver

/**
 * Sticky "monitor" foreground service — host for dynamic BroadcastReceivers.
 *
 * Modern Android drops most implicit manifest receivers; registering here while
 * startForeground(specialUse) is active keeps Wi‑Fi, power, screen, and package
 * events flowing offline without WorkManager polling.
 *
 * It only runs while an enabled rule needs it (see [RuleLogic.needsMonitor]). A watchdog alarm and
 * [MonitorJobService] restart it if the OS kills it.
 */
class LatchMonitorService : Service() {
    private val power = PowerReceiver()
    private val headset = HeadsetReceiver()
    private val connectivity = ConnectivityReceiver()
    private val systemEvents = SystemEventReceiver()
    private var registered = false
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var wifi: WifiMonitor? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        ensureMonitorChannel()
        // Rules are evaluated off the main thread so a busy event stream never stalls the UI.
        thread = HandlerThread("latch-monitor").also { it.start(); handler = Handler(it.looper) }
        val st = SettingsStore(this)
        st.lastMonitorStartMs = System.currentTimeMillis()
        st.monitorHeals = st.monitorHeals + 1
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureMonitorChannel()
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif: Notification = NotificationCompat.Builder(this, MONITOR_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_latch)
            .setContentTitle(getString(R.string.monitor_title))
            .setContentText(getString(R.string.monitor_text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        } catch (_: Exception) {
            // Android 12+ can refuse a background restart; the watchdog tries again later.
            scheduleWatchdog(this)
            stopSelf()
            return START_NOT_STICKY
        }
        registerAll()
        scheduleWatchdog(this)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        scheduleWatchdog(this, delayMs = 2_000L)
        super.onTaskRemoved(rootIntent)
    }

    private fun registerAll() {
        if (registered) return
        try {
            val powerFilter = IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_BATTERY_LOW)
                addAction(Intent.ACTION_BATTERY_OKAY)
            }
            register(power, powerFilter)
            register(headset, IntentFilter(Intent.ACTION_HEADSET_PLUG))
            val netFilter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            }
            register(connectivity, netFilter)
            val sysFilter = IntentFilter().apply {
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(Intent.ACTION_DEVICE_STORAGE_LOW)
                addAction(Intent.ACTION_DEVICE_STORAGE_OK)
                addAction(Intent.ACTION_DOCK_EVENT)
                addAction(Intent.ACTION_SHUTDOWN)
            }
            register(systemEvents, sysFilter)
            val pkgFilter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            }
            register(systemEvents, pkgFilter)
            val mediaFilter = IntentFilter(Intent.ACTION_MEDIA_MOUNTED).apply { addDataScheme("file") }
            register(connectivity, mediaFilter)
            wifi = handler?.let { WifiMonitor(this, it).also { m -> m.start() } }
            registered = true
        } catch (_: Exception) {
            registered = false
        }
    }

    private fun register(receiver: BroadcastReceiver, filter: IntentFilter) {
        ContextCompat.registerReceiver(this, receiver, filter, null, handler, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() {
        running = false
        wifi?.stop()
        wifi = null
        if (registered) {
            runCatching { unregisterReceiver(power) }
            runCatching { unregisterReceiver(headset) }
            runCatching { unregisterReceiver(connectivity) }
            runCatching { unregisterReceiver(systemEvents) }
            registered = false
        }
        thread?.quitSafely()
        scheduleWatchdog(this, delayMs = 3_000L)
        super.onDestroy()
    }

    private fun ensureMonitorChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(
                MONITOR_CHANNEL,
                getString(R.string.monitor_channel),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.monitor_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(ch)
        }
    }

    companion object {
        const val MONITOR_CHANNEL = "latch_monitor"
        const val NOTIF_ID = 41
        private const val WATCHDOG_MS = 15 * 60 * 1000L

        /** True while the service exists in this process. */
        @Volatile var running = false
            private set

        private fun wanted(context: Context): Boolean =
            RuleStore(context).load().any { it.enabled && RuleLogic.needsMonitor(it) }

        fun refresh(context: Context) {
            val needs = wanted(context)
            val i = Intent(context, LatchMonitorService::class.java)
            MonitorJobService.sync(context, needs)
            if (needs) {
                if (!running) {
                    try {
                        context.startForegroundService(i)
                    } catch (_: Exception) { }
                }
                scheduleWatchdog(context)
            } else {
                context.stopService(i)
                // What the monitor last saw goes stale once it stops watching.
                context.getSharedPreferences("latch_net", Context.MODE_PRIVATE).edit().clear().apply()
                cancelWatchdog(context)
            }
        }

        /**
         * Deliberately not a wake-up alarm: it runs the next time the device is awake, which is when
         * events happen, and costs no extra wake-ups. Exact so that it may restart the service.
         */
        fun scheduleWatchdog(context: Context, delayMs: Long = WATCHDOG_MS) {
            if (!wanted(context)) return
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = watchdogPi(context)
            val trigger = SystemClock.elapsedRealtime() + delayMs
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME, trigger, pi)
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME, trigger, pi)
            } catch (_: Exception) { }
        }

        fun cancelWatchdog(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(watchdogPi(context))
        }

        private fun watchdogPi(context: Context): PendingIntent {
            val i = Intent(context, com.endroid.latch.receiver.WatchdogReceiver::class.java).apply {
                action = com.endroid.latch.receiver.WatchdogReceiver.ACTION
            }
            return PendingIntent.getBroadcast(
                context, 99, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
