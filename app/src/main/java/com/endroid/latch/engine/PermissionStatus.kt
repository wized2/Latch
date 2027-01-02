package com.endroid.latch.engine

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.endroid.latch.R

data class PermRow(
    val id: String,
    val title: String,
    val detail: String,
    val granted: Boolean,
)

object PermissionStatus {
    fun all(context: Context): List<PermRow> = listOf(
        notif(context), battery(context), exactAlarm(context), accessibility(context), usage(context),
        writeSettings(context), dnd(context), bluetooth(context), location(context), shizuku(context), root(context),
    )

    private fun row(context: Context, id: String, title: Int, detail: Int, granted: Boolean) =
        PermRow(id, context.getString(title), context.getString(detail), granted)

    private fun has(context: Context, permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun notif(context: Context) = row(
        context, "notif", R.string.perm_notif, R.string.perm_notif_desc,
        Build.VERSION.SDK_INT < 33 || has(context, Manifest.permission.POST_NOTIFICATIONS),
    )

    private fun battery(context: Context) = row(
        context, "battery", R.string.perm_battery, R.string.perm_battery_desc,
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true,
    )

    private fun usage(context: Context): PermRow {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return row(context, "usage", R.string.perm_usage, R.string.perm_usage_desc, mode == AppOpsManager.MODE_ALLOWED)
    }

    private fun writeSettings(context: Context) = row(
        context, "write_settings", R.string.perm_write, R.string.perm_write_desc, Settings.System.canWrite(context),
    )

    private fun exactAlarm(context: Context) = row(
        context, "exact_alarm", R.string.perm_alarm, R.string.perm_alarm_desc,
        Build.VERSION.SDK_INT < 31 ||
            context.getSystemService(android.app.AlarmManager::class.java)?.canScheduleExactAlarms() == true,
    )

    private fun dnd(context: Context) = row(
        context, "dnd", R.string.perm_dnd, R.string.perm_dnd_desc,
        context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted,
    )

    private fun bluetooth(context: Context) = row(
        context, "bt", R.string.perm_bt, R.string.perm_bt_desc,
        Build.VERSION.SDK_INT < 31 || has(context, Manifest.permission.BLUETOOTH_CONNECT),
    )

    private fun location(context: Context) = row(
        context, "location", R.string.perm_location, R.string.perm_location_desc,
        has(context, Manifest.permission.ACCESS_FINE_LOCATION) || has(context, Manifest.permission.ACCESS_COARSE_LOCATION),
    )

    private fun accessibility(context: Context): PermRow {
        val ok = LatchAccessibilityService.isEnabled(context)
        val detail = if (ok) R.string.perm_accessibility_on else R.string.perm_accessibility_off
        return row(context, "accessibility", R.string.perm_accessibility, detail, ok)
    }

    private fun shizuku(context: Context): PermRow {
        val ok = Elevated.shizukuPermissionGranted()
        val detail = when {
            ok -> R.string.perm_shizuku_ok
            Elevated.shizukuAvailable() -> R.string.perm_shizuku_auth
            else -> R.string.perm_shizuku_off
        }
        return row(context, "shizuku", R.string.perm_shizuku, detail, ok)
    }

    private fun root(context: Context): PermRow {
        val ok = Elevated.hasSu()
        return row(context, "root", R.string.perm_root, if (ok) R.string.perm_root_ok else R.string.perm_root_off, ok)
    }
}
