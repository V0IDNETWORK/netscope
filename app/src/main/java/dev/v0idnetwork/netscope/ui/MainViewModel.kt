package dev.v0idnetwork.netscope.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.v0idnetwork.netscope.data.*
import dev.v0idnetwork.netscope.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class UiState(
    val net: NetInfo? = null, val wifi: WifiDetails? = null,
    val dns: List<DnsResult> = emptyList(), val dnsBusy: Boolean = false,
    val latency: LatencyStats? = null,
    val ports: List<PortResult> = emptyList(), val portError: String? = null, val portsBusy: Boolean = false,
    val devices: List<Device> = emptyList(), val scanning: Boolean = false,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val netSource: NetworkInfoSource, private val wifiSource: WifiSource,
    private val dnsProbe: DnsProbe, private val tcp: TcpProbe, private val scanner: LanScanner,
) : ViewModel() {
    private val _ui = MutableStateFlow(UiState())
    val ui = _ui.asStateFlow()
    private var scanJob: Job? = null
    private var latencyJob: Job? = null

    init { viewModelScope.launch { netSource.changes.collect { n -> _ui.update { it.copy(net = n, wifi = wifiSource.read()) } } } }

    fun refreshWifi() = _ui.update { it.copy(wifi = wifiSource.read()) }

    fun runDns(domain: String) = viewModelScope.launch {
        _ui.update { it.copy(dnsBusy = true, dns = emptyList()) }
        val servers = (ui.value.net?.dnsServers.orEmpty() + listOf("1.1.1.1", "8.8.8.8", "9.9.9.9")).distinct()
        val res = servers.map { async { dnsProbe.query(it, domain) } }.awaitAll()
        _ui.update { it.copy(dns = res, dnsBusy = false) }
    }

    fun runLatency(host: String, port: Int = 443, count: Int = 20) {
        latencyJob?.cancel()
        latencyJob = viewModelScope.launch {
            val samples = mutableListOf<Double?>()
            _ui.update { it.copy(latency = LatencyStats(host, emptyList(), true)) }
            repeat(count) {
                val r = tcp.connect(host, port, 2000)
                samples += if (r.state == ProbeState.OPEN || r.state == ProbeState.CLOSED) r.ms else null
                _ui.update { it.copy(latency = LatencyStats(host, samples.toList(), samples.size < count)) }
                delay(500)
            }
        }
    }

    /** Only runs when the user has ticked the authorization box in the UI; capped at 20 ports. */
    fun runPorts(host: String, portsText: String, authorized: Boolean) = viewModelScope.launch {
        if (!authorized) return@launch _ui.update { it.copy(portError = "Confirm you are authorized to test this target.") }
        val ports = portsText.split(',', ' ').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..65535 }.distinct()
        if (host.isBlank() || ports.isEmpty()) return@launch _ui.update { it.copy(portError = "Enter a host and at least one valid port.") }
        if (ports.size > 20) return@launch _ui.update { it.copy(portError = "Maximum 20 ports per run.") }
        _ui.update { it.copy(portsBusy = true, portError = null, ports = emptyList()) }
        val res = ports.map { p -> async { tcp.connect(host.trim(), p, 2500).let { PortResult(p, it.state, it.ms) } } }.awaitAll()
        _ui.update { it.copy(ports = res, portsBusy = false) }
    }

    fun startScan() {
        val net = ui.value.net ?: return
        scanJob?.cancel()
        _ui.update { it.copy(devices = emptyList(), scanning = true) }
        scanJob = viewModelScope.launch {
            scanner.scan(net).onCompletion { _ui.update { s -> s.copy(scanning = false) } }
                .collect { d -> _ui.update { s -> s.copy(devices = (s.devices + d).sortedBy { x -> x.ip.substringAfterLast('.').toInt() }) } }
        }
    }
    fun stopScan() { scanJob?.cancel() }
}
