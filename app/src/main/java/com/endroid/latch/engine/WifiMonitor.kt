package com.endroid.latch.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Handler

/**
 * Wi-Fi connect / disconnect / network name changes through [ConnectivityManager.NetworkCallback],
 * which replaces the deprecated CONNECTIVITY_ACTION broadcast. All work happens on [handler].
 */
class WifiMonitor(context: Context, private val handler: Handler) {
    private val app = context.applicationContext
    private val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val networks = HashSet<Network>()
    private val update = Runnable { publish() }

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            networks.add(network)
            settle(500L)
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            networks.add(network)
            settle(500L)
        }

        override fun onLost(network: Network) {
            networks.remove(network)
            // Roaming or switching networks drops one before the next appears.
            settle(1_500L)
        }
    }

    fun start() {
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        runCatching { cm.registerNetworkCallback(request, callback, handler) }
        // With no Wi-Fi no callback arrives, so compare with what was last seen.
        settle(3_000L)
    }

    fun stop() {
        runCatching { cm.unregisterNetworkCallback(callback) }
        handler.removeCallbacks(update)
    }

    private fun settle(delayMs: Long) {
        handler.removeCallbacks(update)
        handler.postDelayed(update, delayMs)
    }

    private fun publish() {
        val connected = networks.isNotEmpty()
        val ssid = if (connected) currentSsid() else null
        val prefs = app.getSharedPreferences("latch_net", Context.MODE_PRIVATE)
        val was = prefs.getBoolean("wifi", false)
        val last = prefs.getString("ssid", null)
        // Nothing seen yet (the monitor was off): remember the state without treating it as an event.
        if (!prefs.contains("wifi")) {
            prefs.edit().putBoolean("wifi", connected).putString("ssid", ssid).apply()
        } else if (connected != was) {
            prefs.edit().putBoolean("wifi", connected).putString("ssid", ssid).apply()
            RuleEngine.onWifi(app, connected, ssid)
        } else if (connected && ssid != null && ssid != last) {
            prefs.edit().putString("ssid", ssid).apply()
            // A name that arrives late is not a new connection.
            if (last == null) RuleEngine.onSsid(app, ssid) else RuleEngine.onWifi(app, true, ssid)
        }
    }

    private fun currentSsid(): String? = try {
        val wm = app.getSystemService(Context.WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION")
        wm.connectionInfo?.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
    } catch (_: Exception) {
        null
    }
}
