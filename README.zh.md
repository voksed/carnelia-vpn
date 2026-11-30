<div align="center">

# ChimeraWire

**免费的多内核 Android VPN 客户端，用于突破审查，内置无需服务器的本地绕过功能。**

[![Android](https://img.shields.io/badge/Android-8%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/voksed/ChimeraWire)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a-555?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20·%20Material%203-FFB690?style=flat-square)](https://developer.android.com/jetpack/compose)
[![CI](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml/badge.svg)](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=flat-square)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.2.4-success?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)

[English](README.md) · [Русский](README.ru.md) · [Español](README.es.md) · **中文** · [العربية](README.ar.md) · [Français](README.fr.md)

</div>

---

## 这是什么

**ChimeraWire** 是基于原生 `VpnService`、用 Kotlin 与 Jetpack Compose 从零编写的 Android 客户端。它内置多个原生内核，按服务器协议自动选用：VLESS/REALITY、WireGuard、AmneziaWG、Hysteria2、TUIC、WARP。其 **Black Wall** 引擎还能在没有任何服务器的情况下绕过按网站名称的封锁。

---

## 1.2.4 新增内容

- Black Wall 围绕**封锁检测**重做：找出在你的网络上有效的手段，并通过加载真实页面验证
- **策略编辑器**、**混合模式**（所选网站直连，其余走你的 VPN）和检测日志
- 修复崩溃：隧道桥接改为**从源码编译的 hev-socks5-tunnel**
- 网络变化时 VPN 自动重连
- 自动遮盖敏感信息的**问题报告**和「为什么连不上？」检查
- 仅提供 arm64-v8a；移除了闭源库和 P2P 聊天

---

## Black Wall：无需服务器的绕过

运营商常通过读取第一个 TLS 数据包中的网站名称（SNI）来封锁网站。Black Wall 改变该数据包的发送方式（小分片、拆分 TLS 记录、紧急字节、乱序发送分段），让过滤器认不出它，而网站仍能完整收到。

1. **检测**：对你列表中的网站检查 DNS、TCP、TLS；各手段多次尝试，只保留能加载真实页面的那一种，Wi-Fi 与移动网络分别保存
2. 无服务器**启动**，或在你的 VPN 服务器之上开启**混合模式**
3. 在策略编辑器中手动**调整**，并用你的网站检验设置

### 它不能做什么

- 它**不提供隐私**：没有 VPN 服务器时，运营商仍能看到你连接的地址，你的 IP 也不会改变
- 它**不是保证**：封锁方式因运营商而异且会变化，在严格审查下可能无效
- 按 IP 封锁或被限速的境外托管需要服务器。REALITY 连接不做分片，REALITY 自己伪装握手

---

## 功能

- **Kill Switch**（应用内，并提供系统「始终开启」指引）与 IPv6 泄漏防护
- **分应用代理**：仅所选应用走 VPN，或除所选应用外全部走 VPN
- **自动连接**，网络变化时自动重连
- **双重隧道**（多跳）
- 通过链接或二维码导入服务器、订阅自动更新、加密备份
- 流量统计、图表与地图；内核日志
- **工具箱**：DNS 审计、泄漏测试、数据包检查、路由追踪、TLS 检查、指纹检测、端口扫描、终端
- 遮盖密钥、UUID、密码、IP 和域名的**问题报告**；能发现约 16 KB 处中断的**连接检查**
- 在设置中分享已安装的 APK
- **紧急**按钮、图标伪装（计算器 / 备忘录）、GPS 伪装
- Material 3 界面：浅色、深色与 AMOLED 主题，Android 12+ 支持 Material You
- **6 种语言**：English、Русский、Español、中文、العربية、Français

---

## 协议

VLESS（REALITY / TLS / WS / gRPC）、VMess、Trojan、Shadowsocks、WireGuard、AmneziaWG、Hysteria2、TUIC、Cloudflare WARP。

支持从 `vless://` `vmess://` `ss://` `trojan://` `wireguard://` `hysteria2://` `tuic://` 链接、WireGuard/AmneziaWG INI 与 Amnezia JSON 配置、二维码和订阅链接导入。

---

## 内核

| 内核 | 原生库 | 负责 |
|---|---|---|
| **Xray-core** 26.3.27 | `libxray_core.so` | VLESS / VMess / Trojan / Shadowsocks / WireGuard |
| **sing-box** 1.13.12 | `libsingbox.so` | Hysteria2 / TUIC / 现代传输 |
| **AmneziaWG** 0.2.18 | `libamneziawg.so` | AmneziaWG 混淆（Jc / S1-S4 / H1-H4 / I1-I5） |
| **Hysteria2** | `libhysteria2.so` | Hysteria2 QUIC 协议 |
| **hev-socks5-tunnel** 2.20.0 | `libhev-socks5-tunnel.so` | Android 隧道与内核之间的桥接，从源码编译 |
| **Cloudflare WARP** | (WireGuard) | WARP 注册与连接 |

---

## 下载与安装

从 [**Releases**](https://github.com/voksed/ChimeraWire/releases/latest) 下载 `ChimeraWire-<版本>-arm64-v8a.apk`。需要 **64 位 ARM** 设备上的 Android 8 或更高版本；没有 x86 或 32 位版本。应用启动时检查更新并可直接安装。

---

## 从源码构建

需要 JDK 17 和 Android SDK（API 34）。签名信息从 `keystore.properties`（已被 git 忽略）或环境变量读取，仓库中不包含。

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleRelease
```

APK 位于 `android/app/build/outputs/apk/release/app-arm64-v8a-release.apk`。每次推送都会运行单元测试、构建 APK 并检查原生内核（CI 的 APK 使用一次性密钥签名）。原生库的版本、SHA-256 和编译方法见 [THIRD_PARTY.md](THIRD_PARTY.md)。

---

## 许可证

GPLv3，见 [LICENSE](LICENSE)。内置内核及其许可证见 [THIRD_PARTY.md](THIRD_PARTY.md)。

---

## 隐私

无分析、无账号、没有我们自己的服务器。应用自行访问的内容列于[隐私政策](PRIVACY.zh.md)；另见[安全政策](SECURITY.md)。
