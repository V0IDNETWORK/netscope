package dev.v0idnetwork.netscope.data

import dev.v0idnetwork.netscope.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Host discovery on the device's own subnet only. A host counts as alive if a TCP connect to a common port succeeds or is
 * actively refused (a RST proves a live host). Hosts that silently drop packets are missed.
 * MAC/vendor are NOT available: Android 10+ blocks /proc/net/arp and netlink neighbour access for apps.
 */
@Singleton
class LanScanner @Inject constructor(private val tcp: TcpProbe) {
    fun scan(net: NetInfo, maxHosts: Int = 1024): Flow<Device> = channelFlow {
        val ip = net.ipv4 ?: return@channelFlow
        val sub = net.subnet ?: return@channelFlow
        val own = SubnetCalculator.toLong(ip)
        var start = sub.firstL; var end = sub.lastL
        if (end - start + 1 > maxHosts) { start = maxOf(sub.firstL, own - maxHosts / 2); end = minOf(sub.lastL, start + maxHosts - 1) }
        val gate = Semaphore(64)
        for (l in start..end) {
            if (l == own) continue
            launch(Dispatchers.IO) {
                gate.withPermit {
                    val addr = SubnetCalculator.fmt(l)
                    val alive = listOf(80, 443, 53).any { p -> tcp.connect(addr, p, 350).state.let { it == ProbeState.OPEN || it == ProbeState.CLOSED } }
                    if (alive) {
                        val name = withTimeoutOrNull(800) { withContext(Dispatchers.IO) { InetAddress.getByName(addr).canonicalHostName } }
                        send(Device(addr, name?.takeIf { it != addr }))
                    }
                }
            }
        }
    }
}
