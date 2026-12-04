package dev.v0idnetwork.netscope.data

import dev.v0idnetwork.netscope.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.*
import javax.inject.Inject
import javax.inject.Singleton

/** TCP connect probe. Used for latency (unprivileged apps cannot send raw ICMP), port checks and LAN liveness. */
@Singleton
class TcpProbe @Inject constructor() {
    suspend fun connect(host: String, port: Int, timeoutMs: Int): ProbeResult = withContext(Dispatchers.IO) {
        val t0 = System.nanoTime()
        fun ms() = (System.nanoTime() - t0) / 1e6
        try { Socket().use { it.connect(InetSocketAddress(host, port), timeoutMs) }; ProbeResult(ProbeState.OPEN, ms()) }
        catch (e: SocketTimeoutException) { ProbeResult(ProbeState.TIMEOUT, ms()) }
        catch (e: ConnectException) {
            if (e.message?.contains("refused", true) == true) ProbeResult(ProbeState.CLOSED, ms()) else ProbeResult(ProbeState.ERROR, ms(), e.message)
        } catch (e: Exception) { ProbeResult(ProbeState.ERROR, ms(), e.message) }
    }
}
