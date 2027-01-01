package com.endroid.latch.engine

/**
 * Pure rule matching helpers — no Android deps so JVM unit tests can cover them.
 */
object RuleLogic {
    private val PACKAGE_NAME = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")

    /**
     * True only for a well-formed Android package name. Anything else must never be
     * placed on a shell command line (force-stop builds "am force-stop <pkg>").
     */
    fun isValidPackageName(name: String?): Boolean =
        name != null && name.length <= 255 && PACKAGE_NAME.matches(name)

    /** Only plain http(s) URLs may be requested by the HTTP GET action. */
    fun isHttpUrl(url: String): Boolean {
        val u = url.trim()
        return (u.startsWith("http://", ignoreCase = true) || u.startsWith("https://", ignoreCase = true)) &&
            u.length > 8 && u.none { it.isWhitespace() }
    }

    /** Host only (no path/query) so secrets in a URL never reach the on-device log. */
    fun hostForLog(url: String): String = try {
        java.net.URI(url.trim()).host ?: "?"
    } catch (_: Exception) {
        "?"
    }

    fun batteryBelow(percent: Int, threshold: Int): Boolean = percent <= threshold
    fun batteryAbove(percent: Int, threshold: Int): Boolean = percent >= threshold

    /**
     * True when [cooldownSec] has elapsed since [lastFiredMs] at [nowMs].
     * A non-positive cooldown always allows firing.
     */
    fun cooldownOk(cooldownSec: Int, lastFiredMs: Long, nowMs: Long): Boolean {
        if (cooldownSec <= 0) return true
        return nowMs - lastFiredMs >= cooldownSec * 1000L
    }

    /**
     * Fire when force, first time condition is true (!latched), or threshold was crossed
     * since [prevPercent] (-1 = unknown).
     */
    fun shouldFireBattery(
        prevPercent: Int,
        percent: Int,
        threshold: Int,
        below: Boolean,
        latched: Boolean,
        force: Boolean,
    ): Boolean {
        val match = if (below) batteryBelow(percent, threshold) else batteryAbove(percent, threshold)
        if (!match) return false
        if (force) return true
        if (!latched) return true
        if (prevPercent < 0) return true
        val crossed = if (below) prevPercent > threshold else prevPercent < threshold
        return crossed
    }

    fun ssidMatches(current: String?, target: String): Boolean {
        if (target.isBlank() || current.isNullOrBlank()) return false
        return current.trim('"').equals(target.trim('"'), ignoreCase = true)
    }

    /** Minutes since midnight. Window can wrap past midnight. */
    fun inTimeWindow(nowMin: Int, startMin: Int, endMin: Int): Boolean {
        return if (startMin <= endMin) nowMin in startMin..endMin
        else nowMin >= startMin || nowMin <= endMin
    }

    fun dayBitSet(mask: Int, dayOfWeekCalendar: Int): Boolean {
        // Calendar: SUNDAY=1 … SATURDAY=7 → bit 0..6
        val bit = 1 shl (dayOfWeekCalendar - 1)
        return (mask and bit) != 0
    }

    /** True for a 24-hour "H:MM" or "HH:MM" clock string. */
    fun isClockTime(s: String): Boolean = Regex("([01]?[0-9]|2[0-3]):[0-5][0-9]").matches(s.trim())

    /** Human label for a day mask (Calendar SUNDAY=bit 0 … SATURDAY=bit 6). */
    fun dayNames(mask: Int): String {
        val m = mask and 0x7F
        val weekdays = 0b0111110 // Mon..Fri
        val weekend = 0b1000001 // Sun, Sat
        return when (m) {
            0 -> "No days"
            0x7F -> "Every day"
            weekdays -> "Weekdays"
            weekend -> "Weekends"
            else -> listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 0 to "Sun")
                .filter { (m shr it.first) and 1 == 1 }
                .joinToString(", ") { it.second }
        }
    }

    /**
     * Next time a clock rule is due, strictly after [nowMs]; null for triggers that are not clock based.
     * DAY_OF_WEEK keeps its mask in [value] and the minute of the day in [value2] (negative = midnight).
     */
    fun nextFireAt(
        nowMs: Long,
        trigger: com.endroid.latch.data.TriggerType,
        value: Int,
        value2: Int,
        zone: java.util.TimeZone = java.util.TimeZone.getDefault(),
    ): Long? {
        val weekly = trigger == com.endroid.latch.data.TriggerType.DAY_OF_WEEK
        val minuteOfDay = when (trigger) {
            com.endroid.latch.data.TriggerType.TIME_DAILY,
            com.endroid.latch.data.TriggerType.TIME_WINDOW -> value.coerceIn(0, 23) * 60 + value2.coerceIn(0, 59)
            com.endroid.latch.data.TriggerType.DAY_OF_WEEK -> value2.coerceIn(0, 24 * 60 - 1)
            else -> return null
        }
        for (days in 0..7) {
            val cal = java.util.Calendar.getInstance(zone).apply {
                timeInMillis = nowMs
                add(java.util.Calendar.DAY_OF_YEAR, days)
                set(java.util.Calendar.HOUR_OF_DAY, minuteOfDay / 60)
                set(java.util.Calendar.MINUTE, minuteOfDay % 60)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis > nowMs && (!weekly || dayBitSet(value, cal.get(java.util.Calendar.DAY_OF_WEEK)))) {
                return cal.timeInMillis
            }
        }
        return null
    }

    /**
     * True when a rule needs the foreground monitor. Clock, boot, app-open and plugin triggers arrive
     * through alarms, manifest receivers or the accessibility service, so they only need it when their
     * actions would outlive a broadcast (long waits) or need a live Shizuku connection.
     */
    fun needsMonitor(rule: com.endroid.latch.data.Rule): Boolean = when (rule.trigger) {
        com.endroid.latch.data.TriggerType.TIME_DAILY,
        com.endroid.latch.data.TriggerType.TIME_WINDOW,
        com.endroid.latch.data.TriggerType.DAY_OF_WEEK,
        com.endroid.latch.data.TriggerType.BOOT_COMPLETED,
        com.endroid.latch.data.TriggerType.APP_OPENED,
        com.endroid.latch.data.TriggerType.CUSTOM_BROADCAST ->
            rule.actions.any { needsElevation(it.type) } ||
                rule.actions.filter { it.type == com.endroid.latch.data.ActionType.WAIT_MS }
                    .sumOf { it.param.toLongOrNull()?.coerceIn(0, 60_000) ?: 0L } > 5_000L
        else -> true
    }

    fun clampPercent(v: Int): Int = v.coerceIn(0, 100)
    fun brightnessRaw(percent: Int): Int {
        val p = clampPercent(percent)
        if (p <= 0) return 1
        return (p * 255 / 100).coerceIn(1, 255)
    }

    /** Single-quotes [s] so it is one inert word in `sh -c`, whatever it contains (SSIDs are attacker-controlled). */
    fun shellQuote(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    /** Percent-encodes [s] for use inside a URL query/path. */
    fun urlEncode(s: String): String = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /**
     * Hard floor between two fires of the same rule, whatever its own cooldown says. Clock-style triggers
     * are reached by two paths (exact alarm and minute tick), so they get a full minute; everything else
     * gets a short floor that breaks self-triggering loops such as "Wi-Fi off" rules that toggle Wi-Fi.
     */
    fun minGapSec(trigger: com.endroid.latch.data.TriggerType): Int = when (trigger) {
        com.endroid.latch.data.TriggerType.TIME_DAILY,
        com.endroid.latch.data.TriggerType.TIME_WINDOW,
        com.endroid.latch.data.TriggerType.DAY_OF_WEEK -> 60
        else -> 2
    }

    /** Bluetooth filter: empty matches any device; otherwise a case-insensitive part of the name or the address. */
    fun deviceMatches(filter: String, name: String?, address: String?): Boolean {
        val f = filter.trim()
        if (f.isEmpty()) return true
        return (name?.contains(f, ignoreCase = true) == true) || (address?.equals(f, ignoreCase = true) == true)
    }

    private val VAR_NAMES = Regex("%(battery|ssid|time|date|profile|rule|day|charging|wifi)", RegexOption.IGNORE_CASE)

    /**
     * Expands %variables in ONE pass, so a value that itself contains "%time" (an SSID is attacker-controlled)
     * is never expanded again. [resolve] is called lazily, only for variables the text actually uses.
     */
    fun expandVars(input: String, quote: (String) -> String, resolve: (String) -> String): String {
        if (input.indexOf('%') < 0) return input
        return VAR_NAMES.replace(input) { m -> quote(resolve(m.groupValues[1].lowercase())) }
    }

    /** "just now", "5 min ago", "3 h ago", "2 d ago"; empty when [thenMs] is not set. */
    fun relativeTime(nowMs: Long, thenMs: Long): String {
        if (thenMs <= 0L) return ""
        val s = ((nowMs - thenMs) / 1000).coerceAtLeast(0)
        return when {
            s < 45 -> "just now"
            s < 3600 -> "${(s / 60).coerceAtLeast(1)} min ago"
            s < 86_400 -> "${s / 3600} h ago"
            else -> "${s / 86_400} d ago"
        }
    }

    /** Finds a rule by exact id first, then by case-insensitive name. Null when nothing (or no unique name) matches. */
    fun <T> findByRef(items: List<T>, ref: String, id: (T) -> String, name: (T) -> String): T? {
        val r = ref.trim()
        if (r.isEmpty()) return null
        items.firstOrNull { id(it) == r }?.let { return it }
        val byName = items.filter { name(it).trim().equals(r, ignoreCase = true) }
        return byName.singleOrNull() ?: byName.firstOrNull()
    }

    /** Actions that need Shizuku or root to do anything. */
    fun needsElevation(type: com.endroid.latch.data.ActionType): Boolean = when (type) {
        com.endroid.latch.data.ActionType.SHELL,
        com.endroid.latch.data.ActionType.FORCE_STOP,
        com.endroid.latch.data.ActionType.MOBILE_DATA,
        com.endroid.latch.data.ActionType.AIRPLANE_MODE,
        com.endroid.latch.data.ActionType.WIFI_ENABLE,
        com.endroid.latch.data.ActionType.BLUETOOTH_ENABLE -> true
        else -> false
    }

    /** True for the "off"-style spellings used by on/off action params. */
    fun isOff(param: String): Boolean = param.trim().lowercase() in setOf("off", "false", "0")

    /** Search text match: every word must appear in [haystack]. */
    fun matchesQuery(haystack: String, query: String): Boolean {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.all { haystack.contains(it, ignoreCase = true) }
    }
}
