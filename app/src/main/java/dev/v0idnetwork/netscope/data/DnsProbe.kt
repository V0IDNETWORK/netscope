package dev.v0idnetwork.netscope.data

import dev.v0idnetwork.netscope.domain.DnsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** Sends a real DNS A query over UDP/53 to a specific resolver, so resolvers can be compared head to head. */
@Singleton
class DnsProbe @Inject constructor() {
    suspend fun query(server: String, host: String, timeoutMs: Int = 3000): DnsResult = withContext(Dispatchers.IO) {
        val t0 = System.nanoTime()
        try {
            val id = Random.nextInt(0x10000)
            val bos = ByteArrayOutputStream(); val d = DataOutputStream(bos)
            d.writeShort(id); d.writeShort(0x0100); d.writeShort(1); d.writeShort(0); d.writeShort(0); d.writeShort(0)
            host.trim('.').split('.').forEach { d.writeByte(it.length); d.write(it.toByteArray()) }
            d.writeByte(0); d.writeShort(1); d.writeShort(1)
            val data = bos.toByteArray()
            DatagramSocket().use { s ->
                s.soTimeout = timeoutMs
                s.send(DatagramPacket(data, data.size, InetAddress.getByName(server), 53))
                val buf = ByteArray(512); s.receive(DatagramPacket(buf, buf.size))
                val ms = (System.nanoTime() - t0) / 1e6
                val rid = ((buf[0].toInt() and 0xff) shl 8) or (buf[1].toInt() and 0xff)
                val rcode = buf[3].toInt() and 0x0f
                val an = ((buf[6].toInt() and 0xff) shl 8) or (buf[7].toInt() and 0xff)
                when {
                    rid != id -> DnsResult(server, ms, error = "Mismatched transaction id")
                    rcode == 3 -> DnsResult(server, ms, error = "NXDOMAIN")
                    rcode != 0 -> DnsResult(server, ms, error = "RCODE $rcode")
                    else -> DnsResult(server, ms, answers = an)
                }
            }
        } catch (e: SocketTimeoutException) { DnsResult(server, null, error = "Timeout after ${timeoutMs}ms") }
        catch (e: Exception) { DnsResult(server, null, error = e.message ?: e.javaClass.simpleName) }
    }
}
