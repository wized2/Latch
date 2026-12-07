package com.endroid.latch.engine

import android.content.Context
import android.net.wifi.WifiManager
import com.endroid.latch.receiver.PowerReceiver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Variables {
    enum class Quote { NONE, SHELL, URL }

    fun expand(context: Context, input: String, quote: Quote = Quote.NONE): String {
        if (input.isEmpty() || !input.contains('%')) return input
        val battery = PowerReceiver.batteryPercent(context, null).coerceAtLeast(0)
        val ssid = try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            wm.connectionInfo?.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" } ?: "unknown"
        } catch (_: Exception) { "unknown" }
        val time = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fun q(v: String): String = when (quote) {
            Quote.NONE -> v
            Quote.SHELL -> com.endroid.latch.engine.RuleLogic.shellQuote(v)
            Quote.URL -> com.endroid.latch.engine.RuleLogic.urlEncode(v)
        }
        return input
            .replace("%battery", q(battery.toString()), ignoreCase = true)
            .replace("%ssid", q(ssid), ignoreCase = true)
            .replace("%time", q(time), ignoreCase = true)
            .replace("%date", q(date), ignoreCase = true)
            .replace("%profile", q(SettingsActive.profileName(context)), ignoreCase = true)
    }
}

object SettingsActive {
    fun profileName(context: Context): String {
        val id = com.endroid.latch.data.SettingsStore(context).activeProfileId
        return com.endroid.latch.data.ProfileStore(context).load().find { it.id == id }?.name ?: id
    }
}
