package com.endroid.latch.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.endroid.latch.data.ConditionType
import com.endroid.latch.data.Rule
import java.util.Calendar

object Conditions {
    fun holds(context: Context, rule: Rule): Boolean {
        val a = holdsOne(context, rule.condition, rule.conditionValue)
        if (rule.condition2 == ConditionType.NONE) return a
        val b = holdsOne(context, rule.condition2, rule.conditionValue)
        return if (rule.conditionMode.equals("OR", ignoreCase = true)) a || b else a && b
    }

    private fun holdsOne(context: Context, type: ConditionType, value: Int): Boolean {
        return when (type) {
            ConditionType.NONE -> true
            ConditionType.WIFI_ON -> wifiOn(context)
            ConditionType.WIFI_OFF -> !wifiOn(context)
            ConditionType.CHARGING -> charging(context)
            ConditionType.NOT_CHARGING -> !charging(context)
            ConditionType.SCREEN_ON -> screenOn(context)
            ConditionType.SCREEN_OFF -> !screenOn(context)
            ConditionType.BATTERY_BELOW -> batteryPct(context) <= value.coerceAtLeast(1)
            ConditionType.BATTERY_ABOVE -> batteryPct(context) >= value.coerceAtLeast(1)
            ConditionType.DAY_WEEKDAY -> {
                val d = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
                d in Calendar.MONDAY..Calendar.FRIDAY
            }
            ConditionType.DAY_WEEKEND -> {
                val d = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
                d == Calendar.SATURDAY || d == Calendar.SUNDAY
            }
            ConditionType.POWER_SAVE_ON -> {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                pm.isPowerSaveMode
            }
            ConditionType.POWER_SAVE_OFF -> {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                pm.isPowerSaveMode.not()
            }
            ConditionType.AIRPLANE_ON -> airplane(context)
            ConditionType.AIRPLANE_OFF -> !airplane(context)
            ConditionType.BLUETOOTH_ON -> bluetoothOn(context)
            ConditionType.BLUETOOTH_OFF -> !bluetoothOn(context)
            ConditionType.DEVICE_LOCKED -> locked(context)
            ConditionType.DEVICE_UNLOCKED -> !locked(context)
            ConditionType.HEADPHONES_IN -> headphones(context)
            ConditionType.HEADPHONES_OUT -> !headphones(context)
        }
    }

    fun wifiOn(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        if (Build.VERSION.SDK_INT >= 23) {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
        @Suppress("DEPRECATION")
        return cm.activeNetworkInfo?.type == ConnectivityManager.TYPE_WIFI
    }

    fun charging(context: Context): Boolean {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        return status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    }

    fun batteryPct(context: Context): Int {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        return if (level >= 0) (level * 100) / scale else 50
    }

    fun airplane(context: Context): Boolean = try {
        android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.AIRPLANE_MODE_ON, 0) != 0
    } catch (_: Exception) { false }

    fun bluetoothOn(context: Context): Boolean = try {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager)?.adapter?.isEnabled == true
    } catch (_: Exception) { false }

    fun locked(context: Context): Boolean = try {
        (context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked
    } catch (_: Exception) { false }

    fun headphones(context: Context): Boolean = try {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).any {
            when (it.type) {
                android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
                android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
                android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> true
                else -> false
            }
        }
    } catch (_: Exception) { false }

    fun screenOn(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isInteractive
    }
}
