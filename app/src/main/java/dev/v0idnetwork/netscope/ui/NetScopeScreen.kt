package dev.v0idnetwork.netscope.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.v0idnetwork.netscope.domain.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetScopeScreen(vm: MainViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsStateWithLifecycle()
    var domain by remember { mutableStateOf("example.com") }
    var host by remember { mutableStateOf("") }
    var ports by remember { mutableStateOf("22,80,443") }
    var authorized by remember { mutableStateOf(false) }
    val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshWifi() }

    NetScopeTheme {
        Scaffold(topBar = { TopAppBar(title = { Text("NETSCOPE") }) }) { pad ->
            LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Section("Network") {
                    val n = s.net
                    if (n == null) Text("No active network. Connect to Wi-Fi, cellular or Ethernet.", color = MaterialTheme.colorScheme.error)
                    else {
                        Text("${n.transport} · ${n.iface ?: "?"} · MTU ${n.mtu}")
                        Text("IPv4: ${n.ipv4Text ?: "none"}/${n.prefix}")
                        n.subnet?.let { Text("Subnet ${it.network} mask ${it.mask}\nRange ${it.firstHost} – ${it.lastHost} (${it.hostCount} hosts)\nBroadcast ${it.broadcast}") }
                        Text("IPv6: ${n.ipv6.joinToString().ifEmpty { "none" }}")
                        Text("Gateway: ${n.gateway ?: "unknown"}")
                        Text("DNS: ${n.dnsServers.joinToString().ifEmpty { "none reported" }}")
                    }
                } }
                item { Section("Wi-Fi") {
                    val w = s.wifi
                    if (w == null) Text("Not connected to Wi-Fi.")
                    else {
                        Text("SSID: ${w.ssid ?: "hidden by Android"}   BSSID: ${w.bssid ?: "hidden by Android"}")
                        Text("Signal ${w.rssiDbm} dBm · ${w.frequencyMhz} MHz · channel ${w.channel ?: "?"} · link ${w.linkMbps} Mbps")
                        if (w.ssid == null) {
                            Text("Android only reveals SSID/BSSID to apps holding location permission.", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { locPerm.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) { Text("Grant location permission") }
                        }
                    }
                } }
                item { Section("DNS analyzer") {
                    OutlinedTextField(domain, { domain = it }, label = { Text("Domain") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { vm.runDns(domain) }, enabled = !s.dnsBusy) { Text(if (s.dnsBusy) "Querying…" else "Compare resolvers") }
                    s.dns.forEach { Text("${it.server}: " + (it.error?.let { e -> "error – $e" } ?: "%.1f ms, %d answer(s)".format(it.ms, it.answers))) }
                } }
                item { Section("Connectivity (TCP latency)") {
                    Text("Unprivileged Android apps cannot send ICMP, so this measures TCP connect time.", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { vm.runLatency("1.1.1.1") }) { Text("Test 1.1.1.1:443 (20 samples)") }
                    s.latency?.let { l ->
                        Text("avg ${l.avgMs?.let { "%.1f ms".format(it) } ?: "–"} · loss ${"%.0f".format(l.lossPct)}% · ${l.samples.size} samples")
                        Sparkline(l.samples)
                    }
                } }
                item { Section("Port inspector") {
                    OutlinedTextField(host, { host = it }, label = { Text("Target host / IP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(ports, { ports = it }, label = { Text("Ports (comma-separated, max 20)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row { Checkbox(authorized, { authorized = it }); Text("I own this target or have explicit permission to test it.", Modifier.padding(top = 12.dp)) }
                    Button(onClick = { vm.runPorts(host, ports, authorized) }, enabled = !s.portsBusy) { Text("Check ports") }
                    s.portError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    s.ports.forEach { Text("${it.port}: ${it.state}" + if (it.state == ProbeState.OPEN) " (%.0f ms)".format(it.ms) else "") }
                } }
                item { Section("Local network discovery") {
                    Text("Scans only your own subnet. MAC/vendor are not available to apps on Android 10+.", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = vm::startScan, enabled = !s.scanning && s.net?.subnet != null) { Text("Scan") }
                        if (s.scanning) OutlinedButton(onClick = vm::stopScan) { Text("Stop") }
                    }
                    if (s.scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
                    s.devices.forEach { Text(it.ip + (it.hostname?.let { h -> "  ($h)" } ?: "")) }
                    if (!s.scanning && s.devices.isEmpty()) Text("No devices found yet.")
                } }
                item { Section("About") {
                    Text("NETSCOPE v0.1.0 — created by Iliya Yousfvand\nhttps://github.com/V0IDNETWORK")
                } ; Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable private fun Section(title: String, body: @Composable ColumnScope.() -> Unit) =
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary); body() } }

@Composable private fun Sparkline(samples: List<Double?>) {
    val color = MaterialTheme.colorScheme.primary; val err = MaterialTheme.colorScheme.error
    Canvas(Modifier.fillMaxWidth().height(80.dp)) {
        val max = (samples.filterNotNull().maxOrNull() ?: 1.0).coerceAtLeast(1.0)
        val dx = size.width / (samples.size - 1).coerceAtLeast(1)
        val path = Path(); var pen = false
        samples.forEachIndexed { i, v ->
            if (v == null) { pen = false; drawLine(err, Offset(i * dx, 0f), Offset(i * dx, size.height), 2f) }
            else { val p = Offset(i * dx, size.height - (v / max).toFloat() * size.height); if (pen) path.lineTo(p.x, p.y) else path.moveTo(p.x, p.y); pen = true }
        }
        drawPath(path, color, style = Stroke(4f))
    }
}
