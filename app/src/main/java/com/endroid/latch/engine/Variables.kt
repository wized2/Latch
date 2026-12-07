package com.endroid.latch.engine

import android.content.Context
import android.net.wifi.WifiManager
import com.endroid.latch.receiver.PowerReceiver
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * %variables usable in text, URLs and shell commands:
 * %battery %ssid %time %date %day %profile %rule %charging %wifi
 */
object Variables {
    enum class Quote { NONE, SHELL, URL }

    val NAMES = listOf("%battery", "%ssid", "%time", "%date", "%day", "%profile", "%rule", "%charging", "%wifi")

    fun expand(context: Context, input: String, quote: Quote = Quote.NONE, ruleName: String = ""): String {
        if (!input.contains('%')) return input
        val q: (String) -> String = when (quote) {
            Quote.NONE -> { v -> v }
            Quote.SHELL -> RuleLogic::shellQuote
            Quote.URL -> RuleLogic::urlEncode
        }
        // Each variable is resolved only if the text uses it (battery/Wi-Fi/profile lookups are not free).
        return RuleLogic.expandVars(input, q) { name ->
            when (name) {
                "battery" -> PowerReceiver.batteryPercent(context, null).coerceAtLeast(0).toString()
                "ssid" -> ssid(context)
                "time" -> SimpleDateFormat("HH:mm", Locale.US).format(Date())
                "date" -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                "day" -> SimpleDateFormat("EEEE", Locale.US).format(Calendar.getInstance().time)
                "profile" -> SettingsActive.profileName(context)
                "rule" -> ruleName
                "charging" -> if (Conditions.charging(context)) "yes" else "no"
                "wifi" -> if (Conditions.wifiOn(context)) "on" else "off"
                else -> ""
            }
        }
    }

    private fun ssid(context: Context): String = try {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION")
        wm.connectionInfo?.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" } ?: "unknown"
    } catch (_: Exception) {
        "unknown"
    }
}

object SettingsActive {
    fun profileName(context: Context): String {
        val id = com.endroid.latch.data.SettingsStore(context).activeProfileId
        return com.endroid.latch.data.ProfileStore(context).load().find { it.id == id }?.name ?: id
    }
}
