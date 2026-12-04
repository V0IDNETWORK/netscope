package dev.v0idnetwork.netscope.data

import android.content.Context
import android.net.wifi.WifiManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.v0idnetwork.netscope.domain.WifiDetails
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WifiSource @Inject constructor(@ApplicationContext ctx: Context) {
    private val wm = ctx.applicationContext.getSystemService(WifiManager::class.java)

    /** Without location permission Android returns "<unknown ssid>" / 02:00:00:00:00:00; those are mapped to null. */
    @Suppress("DEPRECATION")
    fun read(): WifiDetails? {
        val i = wm?.connectionInfo ?: return null
        if (i.networkId == -1) return null
        val f = i.frequency
        val channel = when { f in 2412..2472 -> (f - 2407) / 5; f == 2484 -> 14; f in 5160..5885 -> (f - 5000) / 5; f in 5955..7115 -> (f - 5950) / 5; else -> null }
        return WifiDetails(
            i.ssid?.trim('"')?.takeIf { it != "<unknown ssid>" },
            i.bssid?.takeIf { it != "02:00:00:00:00:00" }, i.rssi, f, channel, i.linkSpeed,
        )
    }
}
