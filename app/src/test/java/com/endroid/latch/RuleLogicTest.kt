package com.endroid.latch

import com.endroid.latch.engine.RuleLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RuleLogicTest {
    @Test fun batteryBelow() {
        assertTrue(RuleLogic.batteryBelow(50, 98))
        assertTrue(RuleLogic.batteryBelow(98, 98))
        assertFalse(RuleLogic.batteryBelow(99, 98))
    }

    @Test fun batteryAbove() {
        assertTrue(RuleLogic.batteryAbove(80, 20))
        assertFalse(RuleLogic.batteryAbove(10, 20))
    }

    @Test fun batteryThresholdZero() {
        assertTrue(RuleLogic.batteryBelow(0, 0))
        assertFalse(RuleLogic.batteryBelow(1, 0))
        assertTrue(RuleLogic.batteryAbove(0, 0))
    }

    @Test fun batteryThresholdHundred() {
        assertTrue(RuleLogic.batteryBelow(100, 100))
        assertTrue(RuleLogic.batteryAbove(100, 100))
        assertFalse(RuleLogic.batteryAbove(99, 100))
    }

    @Test fun batteryFirstRunUnknownPreviousFires() {
        assertTrue(
            RuleLogic.shouldFireBattery(
                prevPercent = -1, percent = 80, threshold = 90,
                below = true, latched = true, force = false,
            ),
        )
        assertTrue(
            RuleLogic.shouldFireBattery(
                prevPercent = -1, percent = 100, threshold = 100,
                below = false, latched = true, force = false,
            ),
        )
    }

    @Test fun batteryCrossesZeroThreshold() {
        assertTrue(
            RuleLogic.shouldFireBattery(
                prevPercent = 1, percent = 0, threshold = 0,
                below = true, latched = true, force = false,
            ),
        )
    }

    @Test fun batteryCrossesHundredThreshold() {
        assertTrue(
            RuleLogic.shouldFireBattery(
                prevPercent = 99, percent = 100, threshold = 100,
                below = false, latched = true, force = false,
            ),
        )
    }

    @Test fun fireOnForceEvenIfLatched() {
        assertTrue(
            RuleLogic.shouldFireBattery(
                prevPercent = 50, percent = 50, threshold = 98,
                below = true, latched = true, force = true,
            ),
        )
    }

    @Test fun fireWhenCrossesBelow() {
        assertTrue(
            RuleLogic.shouldFireBattery(
                prevPercent = 99, percent = 97, threshold = 98,
                below = true, latched = true, force = false,
            ),
        )
    }

    @Test fun noFireWhileStillBelowAndLatched() {
        assertFalse(
            RuleLogic.shouldFireBattery(
                prevPercent = 50, percent = 49, threshold = 98,
                below = true, latched = true, force = false,
            ),
        )
    }

    @Test fun fireFirstTimeNotLatched() {
        assertTrue(
            RuleLogic.shouldFireBattery(
                prevPercent = 50, percent = 50, threshold = 98,
                below = true, latched = false, force = false,
            ),
        )
    }

    @Test fun ssid() {
        assertTrue(RuleLogic.ssidMatches("\"Home\"", "Home"))
        assertTrue(RuleLogic.ssidMatches("Home", "home"))
        assertFalse(RuleLogic.ssidMatches(null, "Home"))
    }

    @Test fun ssidBlankPatternOrCurrentDoesNotMatch() {
        assertFalse(RuleLogic.ssidMatches("Home", ""))
        assertFalse(RuleLogic.ssidMatches("Home", "   "))
        assertFalse(RuleLogic.ssidMatches(null, "Home"))
        assertFalse(RuleLogic.ssidMatches("", "Home"))
    }

    @Test fun ssidCaseInsensitive() {
        assertTrue(RuleLogic.ssidMatches("Home", "hOmE"))
        assertTrue(RuleLogic.ssidMatches("\"Home\"", "\"HOME\""))
    }

    @Test fun ssidQuotesAreTrimmed() {
        assertTrue(RuleLogic.ssidMatches("\"Home\"", "Home"))
        assertTrue(RuleLogic.ssidMatches("Home", "\"Home\""))
        assertTrue(RuleLogic.ssidMatches("\"Home\"", "\"home\""))
    }

    @Test fun ssidSpacesArePartOfTheName() {
        assertTrue(RuleLogic.ssidMatches("Home Office", "home office"))
        assertFalse(RuleLogic.ssidMatches(" Home", "Home"))
        assertFalse(RuleLogic.ssidMatches("Home ", "Home"))
    }

    @Test fun timeWindowNormal() {
        assertTrue(RuleLogic.inTimeWindow(10 * 60, 9 * 60, 12 * 60))
        assertFalse(RuleLogic.inTimeWindow(8 * 60, 9 * 60, 12 * 60))
    }

    @Test fun timeWindowWrap() {
        assertTrue(RuleLogic.inTimeWindow(23 * 60, 22 * 60, 2 * 60))
        assertTrue(RuleLogic.inTimeWindow(1 * 60, 22 * 60, 2 * 60))
        assertFalse(RuleLogic.inTimeWindow(12 * 60, 22 * 60, 2 * 60))
    }

    @Test fun timeWindowStartEqualsEndIsOneMinute() {
        // Bounds are inclusive, so start == end covers that single minute.
        assertTrue(RuleLogic.inTimeWindow(10 * 60, 10 * 60, 10 * 60))
        assertFalse(RuleLogic.inTimeWindow(10 * 60 + 1, 10 * 60, 10 * 60))
    }

    @Test fun timeWindowEndingAtMidnight() {
        assertTrue(RuleLogic.inTimeWindow(23 * 60 + 30, 23 * 60, 0))
        assertTrue(RuleLogic.inTimeWindow(0, 23 * 60, 0))
        assertFalse(RuleLogic.inTimeWindow(1, 23 * 60, 0))
    }

    @Test fun timeWindow23_59ToMidnight() {
        assertTrue(RuleLogic.inTimeWindow(23 * 60 + 59, 23 * 60 + 59, 0))
        assertTrue(RuleLogic.inTimeWindow(0, 23 * 60 + 59, 0))
        assertFalse(RuleLogic.inTimeWindow(1, 23 * 60 + 59, 0))
    }

    @Test fun dayBits() {
        assertTrue(RuleLogic.dayBitSet(0b1111111, Calendar.SUNDAY))
        assertTrue(RuleLogic.dayBitSet(0b0000010, Calendar.MONDAY))
        assertFalse(RuleLogic.dayBitSet(0b0000010, Calendar.SUNDAY))
    }

    @Test fun brightnessRaw() {
        assertEquals(1, RuleLogic.brightnessRaw(0))
        assertEquals(255, RuleLogic.brightnessRaw(100))
        assertEquals(76, RuleLogic.brightnessRaw(30))
    }

    @Test fun ssidPartialContains() {
        // current RuleLogic is equality-ish; document behavior
        assertFalse(RuleLogic.ssidMatches("Office-Guest", "Office"))
    }

    @Test fun dayBitsSaturday() {
        assertTrue(RuleLogic.dayBitSet(0b1111111, Calendar.SATURDAY))
    }

    @Test fun dayMaskZeroMatchesNoDay() {
        for (day in Calendar.SUNDAY..Calendar.SATURDAY) {
            assertFalse(RuleLogic.dayBitSet(0, day))
        }
    }

    @Test fun dayMaskAllDaysMatchesEveryDay() {
        for (day in Calendar.SUNDAY..Calendar.SATURDAY) {
            assertTrue(RuleLogic.dayBitSet(0b1111111, day))
        }
    }

    @Test fun dayMaskSundayBoundary() {
        assertTrue(RuleLogic.dayBitSet(0b0000001, Calendar.SUNDAY))
        assertFalse(RuleLogic.dayBitSet(0b0000001, Calendar.MONDAY))
    }

    @Test fun dayMaskSaturdayBoundary() {
        assertTrue(RuleLogic.dayBitSet(0b1000000, Calendar.SATURDAY))
        assertFalse(RuleLogic.dayBitSet(0b1000000, Calendar.SUNDAY))
    }

    @Test fun cooldownAllowsWhenDisabled() {
        assertTrue(RuleLogic.cooldownOk(0, 1000L, 1000L))
        assertTrue(RuleLogic.cooldownOk(-5, 1000L, 1000L))
    }

    @Test fun cooldownBlocksInsideWindow() {
        assertFalse(RuleLogic.cooldownOk(60, 0L, 59_000L))
        assertTrue(RuleLogic.cooldownOk(60, 0L, 60_000L))
        assertTrue(RuleLogic.cooldownOk(60, 0L, 61_000L))
    }

    @Test fun cooldownEdgeExactlyOnBoundary() {
        assertFalse(RuleLogic.cooldownOk(1, 1000L, 1999L))
        assertTrue(RuleLogic.cooldownOk(1, 1000L, 2000L))
    }

    @Test fun packageNameAcceptsRealNames() {
        assertTrue(RuleLogic.isValidPackageName("com.android.chrome"))
        assertTrue(RuleLogic.isValidPackageName("org.example.app_2"))
    }

    @Test fun packageNameRejectsShellMetacharacters() {
        val bad = listOf(
            null, "", "chrome", "com.a;reboot", "com.a && id", "com.a|id", "com.a\nid",
            "\$(id).app", "com.a`id`", "com.a b", "com.a>x", "-f.com.a", ".com.a", "com.a.",
            "com..a", "1com.a", "a".repeat(300) + ".b",
        )
        for (b in bad) assertFalse("accepted: $b", RuleLogic.isValidPackageName(b))
    }

    @Test fun httpUrlOnlyHttpAndHttps() {
        assertTrue(RuleLogic.isHttpUrl("https://example.com/hook?x=1"))
        assertTrue(RuleLogic.isHttpUrl("http://192.168.1.5/on"))
        assertFalse(RuleLogic.isHttpUrl("httpfoo://x"))
        assertFalse(RuleLogic.isHttpUrl("file:///etc/passwd"))
        assertFalse(RuleLogic.isHttpUrl("https://a b"))
        assertFalse(RuleLogic.isHttpUrl("https://"))
    }

    @Test fun hostForLogDropsPathAndQuery() {
        assertEquals("example.com", RuleLogic.hostForLog("https://example.com/hook?token=SECRET"))
        assertEquals("?", RuleLogic.hostForLog("not a url"))
    }

    @Test fun dayNamesLabels() {
        assertEquals("Every day", RuleLogic.dayNames(0x7F))
        assertEquals("Weekdays", RuleLogic.dayNames(0b0111110))
        assertEquals("Weekends", RuleLogic.dayNames(0b1000001))
        assertEquals("Mon, Wed", RuleLogic.dayNames(0b0001010))
        assertEquals("No days", RuleLogic.dayNames(0))
    }

    @Test fun clockTimeValidation() {
        assertTrue(RuleLogic.isClockTime("06:30"))
        assertTrue(RuleLogic.isClockTime("6:05"))
        assertTrue(RuleLogic.isClockTime("23:59"))
        assertFalse(RuleLogic.isClockTime("24:00"))
        assertFalse(RuleLogic.isClockTime("12:60"))
        assertFalse(RuleLogic.isClockTime("noon"))
        assertFalse(RuleLogic.isClockTime(""))
    }
}

class RuleLogicHardeningTest {
    @org.junit.Test fun shellQuoteNeutralisesInjection() {
        org.junit.Assert.assertEquals("'a;reboot;'", RuleLogic.shellQuote("a;reboot;"))
        org.junit.Assert.assertEquals("'x'\\''; id; '\\''y'", RuleLogic.shellQuote("x'; id; 'y"))
        org.junit.Assert.assertEquals("''", RuleLogic.shellQuote(""))
    }

    @org.junit.Test fun urlEncodeEscapesReservedCharacters() {
        org.junit.Assert.assertEquals("My%20Wi-Fi%26x%3D1", RuleLogic.urlEncode("My Wi-Fi&x=1"))
    }

    @org.junit.Test fun clockTriggersGetAFullMinuteFloor() {
        org.junit.Assert.assertEquals(60, RuleLogic.minGapSec(com.endroid.latch.data.TriggerType.TIME_DAILY))
        org.junit.Assert.assertEquals(60, RuleLogic.minGapSec(com.endroid.latch.data.TriggerType.DAY_OF_WEEK))
        org.junit.Assert.assertEquals(2, RuleLogic.minGapSec(com.endroid.latch.data.TriggerType.WIFI_CONNECTED))
    }
}

class BluetoothFilterTest {
    @org.junit.Test fun emptyFilterMatchesAnything() {
        org.junit.Assert.assertTrue(RuleLogic.deviceMatches("", null, null))
    }

    @org.junit.Test fun matchesNamePartOrAddress() {
        org.junit.Assert.assertTrue(RuleLogic.deviceMatches("car", "My Car Audio", null))
        org.junit.Assert.assertTrue(RuleLogic.deviceMatches("aa:bb:cc:dd:ee:ff", null, "AA:BB:CC:DD:EE:FF"))
        org.junit.Assert.assertFalse(RuleLogic.deviceMatches("car", "Headset", "11:22"))
        org.junit.Assert.assertFalse(RuleLogic.deviceMatches("car", null, null))
    }
}

class VariableExpansionTest {
    private val id: (String) -> String = { it }

    @org.junit.Test fun expandsKnownVariablesCaseInsensitively() {
        val out = RuleLogic.expandVars("%Battery and %TIME", id) { if (it == "battery") "42" else "08:30" }
        org.junit.Assert.assertEquals("42 and 08:30", out)
    }

    @org.junit.Test fun valuesAreNeverExpandedTwice() {
        // A hostile SSID that spells another variable must stay literal text.
        val out = RuleLogic.expandVars("%ssid %time", id) { if (it == "ssid") "%time" else "08:30" }
        org.junit.Assert.assertEquals("%time 08:30", out)
    }

    @org.junit.Test fun unknownVariablesAndPlainTextAreUntouched() {
        org.junit.Assert.assertEquals("100% sure %foo", RuleLogic.expandVars("100% sure %foo", id) { "x" })
    }

    @org.junit.Test fun resolverRunsOnlyForUsedVariables() {
        val asked = mutableListOf<String>()
        RuleLogic.expandVars("hello %day", id) { asked += it; "Mon" }
        org.junit.Assert.assertEquals(listOf("day"), asked)
    }

    @org.junit.Test fun quotingAppliesToEveryValue() {
        val out = RuleLogic.expandVars("echo %ssid", RuleLogic::shellQuote) { "a;reboot;" }
        org.junit.Assert.assertEquals("echo 'a;reboot;'", out)
    }
}

class RuleListHelpersTest {
    @org.junit.Test fun relativeTimeBuckets() {
        val now = 1_000_000_000L
        org.junit.Assert.assertEquals("", RuleLogic.relativeTime(now, 0L))
        org.junit.Assert.assertEquals("just now", RuleLogic.relativeTime(now, now - 10_000))
        org.junit.Assert.assertEquals("5 min ago", RuleLogic.relativeTime(now, now - 5 * 60_000))
        org.junit.Assert.assertEquals("3 h ago", RuleLogic.relativeTime(now, now - 3 * 3_600_000))
        org.junit.Assert.assertEquals("2 d ago", RuleLogic.relativeTime(now, now - 2 * 86_400_000L))
        org.junit.Assert.assertEquals("just now", RuleLogic.relativeTime(now, now + 5_000))
    }

    @org.junit.Test fun findByRefPrefersIdThenName() {
        val items = listOf("a1" to "Work", "b2" to "Home", "c3" to "home")
        val id: (Pair<String, String>) -> String = { it.first }
        val name: (Pair<String, String>) -> String = { it.second }
        org.junit.Assert.assertEquals("a1", RuleLogic.findByRef(items, "a1", id, name)?.first)
        org.junit.Assert.assertEquals("a1", RuleLogic.findByRef(items, " work ", id, name)?.first)
        org.junit.Assert.assertEquals("b2", RuleLogic.findByRef(items, "HOME", id, name)?.first)
        org.junit.Assert.assertNull(RuleLogic.findByRef(items, "nope", id, name))
        org.junit.Assert.assertNull(RuleLogic.findByRef(items, "  ", id, name))
    }

    @org.junit.Test fun queryNeedsEveryWord() {
        val text = "Night mode time window dnd"
        org.junit.Assert.assertTrue(RuleLogic.matchesQuery(text, ""))
        org.junit.Assert.assertTrue(RuleLogic.matchesQuery(text, "night DND"))
        org.junit.Assert.assertFalse(RuleLogic.matchesQuery(text, "night wifi"))
    }

    @org.junit.Test fun elevationAndOffSpellings() {
        org.junit.Assert.assertTrue(RuleLogic.needsElevation(com.endroid.latch.data.ActionType.SHELL))
        org.junit.Assert.assertFalse(RuleLogic.needsElevation(com.endroid.latch.data.ActionType.TOAST))
        org.junit.Assert.assertTrue(RuleLogic.isOff(" Off "))
        org.junit.Assert.assertTrue(RuleLogic.isOff("0"))
        org.junit.Assert.assertFalse(RuleLogic.isOff("on"))
        org.junit.Assert.assertFalse(RuleLogic.isOff(""))
    }

    private val utc = java.util.TimeZone.getTimeZone("UTC")
    private val day = 86_400_000L
    // 1970-01-01 was a Thursday.
    private fun next(now: Long, type: com.endroid.latch.data.TriggerType, value: Int, value2: Int) =
        RuleLogic.nextFireAt(now, type, value, value2, utc)

    @org.junit.Test fun nextDailyFireIsStrictlyLater() {
        val type = com.endroid.latch.data.TriggerType.TIME_DAILY
        org.junit.Assert.assertEquals(8 * 3_600_000L, next(0L, type, 8, 0))
        org.junit.Assert.assertEquals(day + 8 * 3_600_000L, next(8 * 3_600_000L, type, 8, 0))
    }

    @org.junit.Test fun nextWeeklyFireSkipsToMaskedDay() {
        val type = com.endroid.latch.data.TriggerType.DAY_OF_WEEK
        val monday = 1 shl 1
        org.junit.Assert.assertEquals(4 * day + 450 * 60_000L, next(0L, type, monday, 450))
        org.junit.Assert.assertNull(next(0L, type, 0, 450))
    }

    @org.junit.Test fun monitorOnlyWhenNeeded() {
        fun rule(t: com.endroid.latch.data.TriggerType, vararg a: com.endroid.latch.data.RuleAction) =
            com.endroid.latch.data.Rule(name = "r", trigger = t, actions = a.toList())
        val toast = com.endroid.latch.data.RuleAction(com.endroid.latch.data.ActionType.TOAST)
        val wait = com.endroid.latch.data.RuleAction(com.endroid.latch.data.ActionType.WAIT_MS, param = "20000")
        val time = com.endroid.latch.data.TriggerType.TIME_DAILY
        org.junit.Assert.assertFalse(RuleLogic.needsMonitor(rule(time, toast)))
        org.junit.Assert.assertTrue(RuleLogic.needsMonitor(rule(time, wait)))
        org.junit.Assert.assertTrue(RuleLogic.needsMonitor(rule(com.endroid.latch.data.TriggerType.SCREEN_ON, toast)))
    }
}
