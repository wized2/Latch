package com.endroid.latch.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.endroid.latch.data.RuleStore
import com.endroid.latch.receiver.DailyAlarmReceiver

/**
 * One alarm per clock rule (daily time, time window start, day of week). Alarms wake the device and
 * the process, so clock rules do not depend on the monitor service or on the screen being on.
 */
object TimeScheduler {
    private const val PREFS = "latch_alarms"
    private const val KEY_IDS = "ids"
    private const val KEY_LEGACY_CLEARED = "legacy_cleared"

    @Synchronized
    fun rescheduleAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Versions up to 0.11 used request codes 0..63; clear those once so nothing fires twice.
        if (!prefs.getBoolean(KEY_LEGACY_CLEARED, false)) {
            for (code in 0 until 64) am.cancel(legacyPending(context, code))
        }
        prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().forEach { am.cancel(pending(context, it)) }

        val now = System.currentTimeMillis()
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        val armed = HashSet<String>()
        for (rule in RuleStore(context).load()) {
            if (!rule.enabled) continue
            val at = RuleLogic.nextFireAt(now, rule.trigger, rule.triggerValue, rule.triggerValue2) ?: continue
            val pi = pending(context, rule.id)
            try {
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
            armed += rule.id
        }
        prefs.edit().putStringSet(KEY_IDS, armed).putBoolean(KEY_LEGACY_CLEARED, true).apply()
    }

    private fun alarmIntent(context: Context) =
        Intent(context, DailyAlarmReceiver::class.java).setAction(DailyAlarmReceiver.ACTION)

    private fun pending(context: Context, ruleId: String): PendingIntent {
        val intent = alarmIntent(context)
            .setData(Uri.parse("latch://alarm/" + Uri.encode(ruleId)))
            .putExtra(DailyAlarmReceiver.EXTRA_RULE_ID, ruleId)
        return PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun legacyPending(context: Context, code: Int): PendingIntent = PendingIntent.getBroadcast(
        context, code, alarmIntent(context), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
