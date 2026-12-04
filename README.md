# NETSCOPE

Android network diagnostics app (Kotlin, Jetpack Compose, Material 3, Hilt, coroutines/Flow, MVVM).

**Author:** Iliya Yousfvand — https://github.com/V0IDNETWORK

See [ENGINEERING_REPORT.md](ENGINEERING_REPORT.md) for the audit.

## ⚠️ Status: early scaffold, NOT yet compiled or tested
This code was written in an environment without the Android SDK/Gradle, so it has **never been built or run**.
Expect compile errors to fix on first build. No feature below should be considered verified until you run it on a device.

| Module | State |
|---|---|
| IP intelligence (IPv4/IPv6, subnet math, gateway, DNS, interface, MTU) | Implemented, unverified. Subnet math has unit tests (not yet run). |
| DNS analyzer (real UDP/53 query per resolver, timing, errors) | Implemented, unverified |
| Connectivity (TCP-connect latency, loss, sparkline) | Implemented, unverified |
| Port inspector (TCP connect, authorization checkbox, 20-port cap) | Implemented, unverified |
| Wi-Fi analyzer (SSID/BSSID/RSSI/frequency/channel/link speed) | Implemented, unverified; uses deprecated `WifiManager.connectionInfo` |
| LAN discovery (own subnet, TCP liveness + reverse DNS) | Implemented, unverified |
| Live network change monitoring (`registerDefaultNetworkCallback`) | Implemented, unverified |
| Room history, historical graphs, data usage | **Not implemented** |
| Traceroute | **Not implemented** |
| PDF / JSON reports | **Not implemented** |
| Persian RTL localisation, animated topology, UI tests | **Not implemented** (`supportsRtl` is enabled; strings are English-only) |
| Clean-architecture use-case layer, structured logging | **Not implemented** (ViewModel calls data sources directly) |

## Platform limitations (Android 10+)
- **No MAC addresses / vendor lookup** for LAN devices: apps can't read `/proc/net/arp` or neighbour tables.
- **No ICMP ping**: unprivileged apps can't open raw sockets; latency uses TCP connect time.
- **SSID/BSSID** require `ACCESS_FINE_LOCATION`; otherwise Android returns placeholders.
- LAN scan only finds hosts that answer (or refuse) TCP on 80/443/53; hosts that drop packets are missed.
- Traceroute would need a TTL-limited UDP/ICMP approach that is unreliable without root.

## Build
1. Open in Android Studio (it will generate the Gradle wrapper), or run `gradle wrapper`.
2. `./gradlew testDebugUnitTest` then `./gradlew installDebug`.
3. Bump `compileSdk`/`targetSdk` in `app/build.gradle.kts` to the newest stable SDK you have.

## Responsible use
Probe only networks and hosts you own or are explicitly authorized to test.
"# netscope" 
