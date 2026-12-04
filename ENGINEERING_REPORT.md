# NETSCOPE – Phase 1 audit & Phase 2 status
Author: Iliya Yousfvand · https://github.com/V0IDNETWORK

## Verification actually performed
| Check | Result |
|---|---|
| `SubnetCalculator` + `LatencyStats` compiled with kotlinc 2.0.21 and 15 assertions run (same cases as `SubnetCalculatorTest` plus /0, /22, /31, /32, loss, average) | **Passed** (run via a plain `main`, not JUnit) |
| Gradle wrapper files fetched from the `gradle/gradle` v8.10.2 tag; `gradlew` passes `sh -n` | Files present; wrapper **not executed** (services.gradle.org unreachable here) |
| Android compile (AGP/Hilt/KSP/Compose), lint, instrumented tests, APK, on-device run | **Not performed – no Android SDK, no Google Maven access in this environment** |

## Audit findings on the existing scaffold
| # | Finding | Severity | Action |
|---|---|---|---|
| 1 | `gradle.properties` missing (`android.useAndroidX` unset → build fails) | Blocker | Fixed |
| 2 | No Gradle wrapper | Blocker | Added (8.10.2, matches AGP 8.7.3) |
| 3 | No `.gitignore`, no `proguard-rules.pro`, no launcher icon, no `androidTest` | Medium | First two added; icon/tests open |
| 4 | DNS probe supports only an A query over UDP; no TCP fallback, no record parsing | Gap vs spec §7 | Phase 3 |
| 5 | Two broad `catch (Exception)` blocks convert errors to messages; not logged | Medium (spec §2.5) | Phase 3: structured logging |
| 6 | ViewModel calls data sources directly; no repositories/use cases, no navigation, single screen | Architecture gap | Phase 3–5 |
| 7 | Latency target hardcoded to 1.1.1.1:443 (external, no consent step) | Medium | Make configurable, add confirmation |
| 8 | Port inspector allows any host once the box is ticked; no local-network default | Gap vs spec §9 | Phase 4 |
| 9 | `WifiManager.connectionInfo` is deprecated; channel width/security not read | Medium | Move to `NetworkCapabilities.transportInfo` |
| 10 | Strings hardcoded in Compose; no Persian resources | Gap vs spec §17 | Phase 6 |
| 11 | All code unverified on Android | Open | Needs a machine with the SDK |

## Spec coverage (honest)
Implemented but unverified on Android: IPv4 subnet math (verified on JVM), interface/gateway/DNS/MTU, A-record DNS compare, TCP latency/loss, TCP port check, basic Wi-Fi info, LAN discovery, network change callback.
Not started: Room/history, DataStore, navigation and 7 destinations, DNS record types/DoH/DoT, IPv6 tools, subnet-calculator UI, traceroute, monitoring/WorkManager, topology, security auditor, PDF/JSON/CSV reports, localization, ads layer, privacy controls, UI/integration tests, icon, release config.

## Decisions needed from the owner
1. **License** (no LICENSE file is added until you confirm).
2. **Ad provider**: AdMob needs a consent flow (UMP) and Play policy review; the ads layer will ship with a no-op provider and Google test IDs only.
3. **DoH endpoints** to document (e.g. Cloudflare, Google, Quad9) – these contact third parties, so they will be opt-in.
4. Traceroute approach: unprivileged Android can't send TTL-limited ICMP; options are UDP/TCP with TTL via `Os.setsockoptInt`, which needs on-device testing.

## Next phase
Phase 3 on a machine with the Android SDK: build and run first, fix compile errors, then DNS message codec (A/AAAA/CNAME/MX/NS/TXT/SOA/PTR), repositories, Room schema v1, and IPv6 tools with tests.
