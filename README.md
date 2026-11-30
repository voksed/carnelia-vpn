<div align="center">

# ChimeraWire

**A free, multi-core Android VPN client for bypassing censorship, with a built-in local bypass that needs no server.**

[![Android](https://img.shields.io/badge/Android-8%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/voksed/ChimeraWire)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a-555?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20·%20Material%203-FFB690?style=flat-square)](https://developer.android.com/jetpack/compose)
[![CI](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml/badge.svg)](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=flat-square)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.2.4-success?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)

**English** · [Русский](README.ru.md) · [Español](README.es.md) · [中文](README.zh.md) · [العربية](README.ar.md) · [Français](README.fr.md)

</div>

---

## What is it

**ChimeraWire** is an Android client written from scratch in Kotlin and Jetpack Compose on top of the native `VpnService`. It carries several native cores and picks the right one for your server, so one app speaks VLESS/REALITY, WireGuard, AmneziaWG, Hysteria2, TUIC and WARP. Its **Black Wall** engine can also get past blocking by site name without any server.

---

## What's new in 1.2.4

- Black Wall rebuilt around a **block test** that finds a technique working on your network and verifies it by loading a real page
- **Strategy editor**, **hybrid mode** (chosen sites go direct, the rest through your VPN) and a test log
- Crashes fixed: the tunnel bridge is now **hev-socks5-tunnel built from source**
- The VPN reconnects by itself when the network changes
- Masked **problem report** and a "Why does it not connect?" check
- arm64-v8a only; the closed-source library and the P2P chat are gone

---

## Black Wall: bypass without a server

Providers often block a site by reading its name (SNI) in the first TLS packet. Black Wall changes how that packet is sent (small fragments, splitting the TLS record, an urgent byte, an out-of-order segment) so the filter does not recognise it, while the site still receives it whole.

1. **Test**: DNS, TCP and TLS are checked for your list of sites; techniques are tried repeatedly and only one that loads a real page is kept, separately for Wi-Fi and mobile
2. **Run** without a server, or turn on **hybrid mode** on top of your VPN server
3. **Tune** by hand in the strategy editor and check your settings against your sites

### What it does not do

- It is **not privacy**: without a VPN server your provider still sees which addresses you connect to and your IP does not change
- It is **not a guarantee**: blocking methods differ and change, and under heavy censorship it may not work
- Blocking by IP address, or throttled foreign hosting, needs a server. REALITY connections are not fragmented, REALITY disguises its own handshake

---

## Features

- **Kill Switch** (in the app, plus guidance for the system Always-on setting) and IPv6 leak protection
- **Split tunneling**: only the selected apps through the VPN, or all but the selected ones
- **Auto-connect** and automatic reconnect on network change
- **Double tunnel** (multi-hop)
- Server import by URI or QR, subscriptions with auto-update, encrypted backup
- Traffic statistics, graph and map; core logs
- **Tools Hub**: DNS audit, leak test, packet inspector, route tracer, TLS inspector, fingerprint check, port scanner, terminal
- **Problem report** with keys, UUIDs, passwords, IPs and domains masked; **connection check** that also spots transfers dying near 16 KB
- Share the installed APK from Settings
- **Panic** button, icon disguise (calculator / notes), GPS spoofing
- Material 3 interface: light, dark and AMOLED themes, Material You on Android 12+
- **6 languages**: English, Русский, Español, 中文, العربية, Français

---

## Protocols

VLESS (REALITY / TLS / WS / gRPC), VMess, Trojan, Shadowsocks, WireGuard, AmneziaWG, Hysteria2, TUIC, Cloudflare WARP.

Import from `vless://` `vmess://` `ss://` `trojan://` `wireguard://` `hysteria2://` `tuic://` links, WireGuard/AmneziaWG INI and Amnezia JSON configs, QR codes and subscription links.

---

## Cores

| Core | Native library | Handles |
|---|---|---|
| **Xray-core** 26.3.27 | `libxray_core.so` | VLESS / VMess / Trojan / Shadowsocks / WireGuard |
| **sing-box** 1.13.12 | `libsingbox.so` | Hysteria2 / TUIC / modern transports |
| **AmneziaWG** 0.2.18 | `libamneziawg.so` | AmneziaWG obfuscation (Jc / S1-S4 / H1-H4 / I1-I5) |
| **Hysteria2** | `libhysteria2.so` | the Hysteria2 QUIC protocol |
| **hev-socks5-tunnel** 2.20.0 | `libhev-socks5-tunnel.so` | bridge between the Android tunnel and the cores, built from source |
| **Cloudflare WARP** | (WireGuard) | WARP registration and connection |

---

## Download and install

Get `ChimeraWire-<version>-arm64-v8a.apk` from [**Releases**](https://github.com/voksed/ChimeraWire/releases/latest). It needs Android 8 or newer on a **64-bit ARM** device; there is no x86 or 32-bit build. The app checks for updates on start and can install them in place.

---

## Build from source

Requirements: JDK 17, Android SDK (API 34). Signing secrets are read from `keystore.properties` (git-ignored) or environment variables, never from the repository.

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleRelease
```

The APK appears at `android/app/build/outputs/apk/release/app-arm64-v8a-release.apk`. Every push runs the unit tests, builds the APK and checks the native cores (the CI APK is signed with a throwaway key). Versions, SHA-256 and the build recipe of the native libraries are in [THIRD_PARTY.md](THIRD_PARTY.md).

---

## License

GPLv3, see [LICENSE](LICENSE). Bundled cores and their licenses: [THIRD_PARTY.md](THIRD_PARTY.md).

---

## Privacy

No analytics, no accounts and no servers of our own. What the app contacts on its own is listed in the [Privacy Policy](PRIVACY.md); see also the [Security Policy](SECURITY.md).
