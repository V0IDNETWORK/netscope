package dev.v0idnetwork.netscope.data

import android.content.Context
import android.net.*
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.v0idnetwork.netscope.domain.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import java.net.Inet4Address
import java.net.Inet6Address
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkInfoSource @Inject constructor(@ApplicationContext ctx: Context) {
    private val cm = ctx.getSystemService(ConnectivityManager::class.java)

    fun current(): NetInfo? {
        val net = cm.activeNetwork ?: return null
        val lp = cm.getLinkProperties(net) ?: return null
        val caps = cm.getNetworkCapabilities(net)
        val v4 = lp.linkAddresses.firstOrNull { it.address is Inet4Address }
        val transport = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true -> "VPN"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
            else -> "Other"
        }
        val bytes = v4?.address?.address
        val gw = lp.routes.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress
            ?: lp.routes.firstOrNull { it.isDefaultRoute && it.gateway != null }?.gateway?.hostAddress
        return NetInfo(
            transport, lp.interfaceName, bytes, v4?.prefixLength ?: 0,
            lp.linkAddresses.filter { it.address is Inet6Address }.mapNotNull { it.address.hostAddress },
            gw, lp.dnsServers.mapNotNull { it.hostAddress }, lp.mtu,
            if (bytes != null && v4.prefixLength in 8..32) SubnetCalculator.calculate(bytes, v4.prefixLength) else null,
        )
    }

    /** Emits on every change of the default network (type change, link change, loss). */
    val changes: Flow<NetInfo?> = callbackFlow {
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(current()) }
            override fun onLinkPropertiesChanged(network: Network, lp: LinkProperties) { trySend(current()) }
            override fun onCapabilitiesChanged(network: Network, c: NetworkCapabilities) { trySend(current()) }
            override fun onLost(network: Network) { trySend(null) }
        }
        trySend(current())
        cm.registerDefaultNetworkCallback(cb)
        awaitClose { cm.unregisterNetworkCallback(cb) }
    }.distinctUntilChanged { a, b -> a?.toString() == b?.toString() }
}
