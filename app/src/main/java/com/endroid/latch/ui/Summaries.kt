package com.endroid.latch.ui

import android.content.Context
import android.text.format.DateUtils
import com.endroid.latch.R
import com.endroid.latch.data.ActionType
import com.endroid.latch.data.ConditionType
import com.endroid.latch.data.Profile
import com.endroid.latch.data.RingerModeKind
import com.endroid.latch.data.Rule
import com.endroid.latch.data.RuleAction
import com.endroid.latch.data.TriggerType
import com.endroid.latch.engine.RuleLogic
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** Human descriptions of rules in the user's language. Logs stay in English so they can be shared. */

private fun clock(hour: Int, minute: Int): String = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)

/** "Weekdays", "Every day" or a list such as "Mon, Wed". Bit 0 is Sunday, as in Calendar. */
fun dayNames(context: Context, mask: Int): String = when (val m = mask and 0x7F) {
    0 -> context.getString(R.string.days_none)
    0x7F -> context.getString(R.string.days_all)
    0b0111110 -> context.getString(R.string.days_weekdays)
    0b1000001 -> context.getString(R.string.days_weekend)
    else -> DayOfWeek.entries.filter { (m shr (it.value % 7)) and 1 == 1 }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
}

fun Rule.describe(context: Context): String {
    val param = triggerParam.ifBlank { "?" }
    val label = context.getString(trigger.labelRes)
    val base = when (trigger) {
        TriggerType.BATTERY_BELOW -> context.getString(R.string.sum_battery_below, triggerValue)
        TriggerType.BATTERY_ABOVE -> context.getString(R.string.sum_battery_above, triggerValue)
        TriggerType.TIME_DAILY -> context.getString(R.string.sum_daily, clock(triggerValue, triggerValue2))
        TriggerType.TIME_WINDOW ->
            context.getString(R.string.sum_window, clock(triggerValue, triggerValue2), param)
        TriggerType.DAY_OF_WEEK -> {
            val days = dayNames(context, triggerValue)
            if (triggerValue2 < 0) days
            else context.getString(R.string.sum_at, days, clock(triggerValue2 / 60, triggerValue2 % 60))
        }
        TriggerType.WIFI_SSID, TriggerType.APP_OPENED, TriggerType.CUSTOM_BROADCAST -> "$label: $param"
        TriggerType.BLUETOOTH_CONNECTED, TriggerType.BLUETOOTH_DISCONNECTED,
        TriggerType.PACKAGE_ADDED, TriggerType.PACKAGE_REMOVED ->
            if (triggerParam.isBlank()) label else "$label ($triggerParam)"
        else -> label
    }
    val conditions = listOf(condition, condition2).filter { it != ConditionType.NONE }
    if (conditions.isEmpty()) return base
    val glue = context.getString(if (conditionMode.equals("OR", ignoreCase = true)) R.string.glue_or else R.string.glue_and)
    return base + " + " + conditions.joinToString(glue) { context.getString(it.labelRes).lowercase() }
}

fun RuleAction.describe(context: Context): String {
    val label = context.getString(type.labelRes)
    val detail = when (type) {
        ActionType.NOTIFY -> title.ifBlank { text }
        ActionType.TOAST, ActionType.CLIPBOARD -> text
        ActionType.SPEAK_TTS -> text.ifBlank { param }
        ActionType.RINGER_MODE -> context.getString(
            when (ringerMode) {
                RingerModeKind.NORMAL -> R.string.ringer_normal
                RingerModeKind.VIBRATE -> R.string.ringer_vibrate
                RingerModeKind.SILENT -> R.string.ringer_silent
            },
        )
        ActionType.SET_BRIGHTNESS, ActionType.MEDIA_VOLUME, ActionType.ALARM_VOLUME, ActionType.RING_VOLUME ->
            if (param.isBlank()) "" else "$param%"
        ActionType.WAIT_MS -> if (param.isBlank()) "" else "$param ms"
        ActionType.VIBRATE -> if (param.isBlank()) "" else "$param ms"
        ActionType.SCREEN_TIMEOUT -> if (param.isBlank()) "" else "$param s"
        ActionType.FLASHLIGHT, ActionType.WIFI_ENABLE, ActionType.BLUETOOTH_ENABLE, ActionType.MOBILE_DATA,
        ActionType.AIRPLANE_MODE, ActionType.DND_MODE, ActionType.PAUSE_AUTOMATION ->
            context.getString(if (RuleLogic.isOff(param)) R.string.off else R.string.on)
        else -> param
    }.take(28)
    return if (detail.isBlank()) label else "$label: $detail"
}

fun ringerName(context: Context, mode: RingerModeKind): String = context.getString(
    when (mode) {
        RingerModeKind.NORMAL -> R.string.ringer_normal
        RingerModeKind.VIBRATE -> R.string.ringer_vibrate
        RingerModeKind.SILENT -> R.string.ringer_silent
    },
)

fun statsLine(context: Context, rule: Rule): String {
    val last = if (rule.lastFiredMs <= 0L) "" else DateUtils.getRelativeTimeSpanString(
        rule.lastFiredMs, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
    ).toString()
    val stats = when {
        rule.fireCount > 0 -> context.getString(R.string.fired_times, rule.fireCount, last)
        last.isNotEmpty() -> context.getString(R.string.last_fired, last)
        else -> context.getString(R.string.never_fired)
    }
    return if (rule.tag.isBlank()) stats else "$stats · #${rule.tag.trim()}"
}

/** Built-in profiles are shown translated; renamed or custom ones keep their own name. */
fun profileName(context: Context, id: String, profiles: List<Profile>): String {
    val name = profiles.find { it.id == id }?.name
    val builtIn = when (id) {
        "default" -> "Default" to R.string.profile_default
        "home" -> "Home" to R.string.profile_home
        "work" -> "Work" to R.string.profile_work
        "sleep" -> "Sleep" to R.string.profile_sleep
        else -> null
    }
    return if (builtIn != null && (name == null || name == builtIn.first)) context.getString(builtIn.second) else name ?: id
}
