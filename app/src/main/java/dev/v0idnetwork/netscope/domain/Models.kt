package dev.v0idnetwork.netscope.domain

data class NetInfo(
    val transport: String, val iface: String?, val ipv4: ByteArray?, val prefix: Int,
    val ipv6: List<String>, val gateway: String?, val dnsServers: List<String>, val mtu: Int, val subnet: SubnetCalculator.Result?,
) { val ipv4Text get() = ipv4?.let { SubnetCalculator.fmt(SubnetCalculator.toLong(it)) } }

data class WifiDetails(val ssid: String?, val bssid: String?, val rssiDbm: Int, val frequencyMhz: Int, val channel: Int?, val linkMbps: Int)
data class DnsResult(val server: String, val ms: Double?, val answers: Int = 0, val error: String? = null)
enum class ProbeState { OPEN, CLOSED, TIMEOUT, ERROR }
data class ProbeResult(val state: ProbeState, val ms: Double, val detail: String? = null)
data class PortResult(val port: Int, val state: ProbeState, val ms: Double)
data class Device(val ip: String, val hostname: String?)
data class LatencyStats(val host: String, val samples: List<Double?>, val running: Boolean) {
    val lossPct get() = if (samples.isEmpty()) 0.0 else samples.count { it == null } * 100.0 / samples.size
    val avgMs get() = samples.filterNotNull().takeIf { it.isNotEmpty() }?.average()
}
