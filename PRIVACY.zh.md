# 隐私政策 — ChimeraWire

[English](PRIVACY.md) · [Русский](PRIVACY.ru.md) · [Español](PRIVACY.es.md) · **中文** · [العربية](PRIVACY.ar.md) · [Français](PRIVACY.fr.md)

**最后更新：** 2026 年 12 月

---

## 简述

ChimeraWire 不收集、不存储、不传输任何个人数据。
没有分析服务器。没有遥测。无需注册。没有账户。

应用保存的一切都留在你的设备上。我们没有自己的服务器，因此无从得知你是谁、你在做什么。

---

## 我们不收集什么

我们不收集、也无法访问：

- 你的网络流量、DNS 查询或访问过的网站
- 你的 IP 地址、位置或设备信息
- 连接日志（时间戳、会话时长）
- 任何用户标识符
- 崩溃报告、事件或使用指标

应用中不含任何分析 SDK（没有 Firebase、Amplitude、Mixpanel 等）。

---

## 本地存储在你设备上的内容

应用**仅在你的设备上**通过 Android SharedPreferences 和内部存储保存数据：

| 数据 | 存储位置 | 目的 |
|---|---|---|
| 服务器配置（名称、地址、端口、协议、UUID） | SharedPreferences | 运行 VPN |
| 订阅 URL | SharedPreferences | 更新服务器列表 |
| 设置（网络断路器、分片、噪声等） | SharedPreferences | 应用偏好 |
| 核心日志（可选） | 内部存储 | 调试 — 卸载应用时删除 |
| 加密的服务器备份（可选） | 你选择的文件 | AES-256，由你的密码保护 |
| 封锁检测日志和已学到的绕过设置 | 内部存储 | 复用在你网络上有效的方案；日志可清除 |

这些数据**绝不离开你的设备**，在任何情况下我们都无法访问。

---

## 订阅（Subscription URL）

如果你添加了订阅 URL，应用会定期访问该地址以获取最新的服务器列表。此请求**直接**从你的设备发往订阅服务器 — 我们不是中间人，既看不到请求也看不到响应。该订阅服务器如何处理数据由其提供者负责，与我们无关。

---

## 应用自行发起的请求

下列服务会像任何网站一样看到你的 IP 地址。我们什么也收不到。

- **启动时：** GitHub Releases（`api.github.com`）检查更新。
- **封锁检测**（由你启动）：你列表中的网站，以及发往 `1.1.1.1` 的 DNS over HTTPS。
- **绕过与 DNS：** 你选择的 DNS 服务器（开启时为 AdGuard）；检测到伪造应答时向 `1.1.1.1` 和 `8.8.8.8` 使用 DNS over HTTPS。
- **「为什么连不上？」**（由你运行）：`1.1.1.1`、`dns.google`、你的服务器，已连接时还有 `speed.cloudflare.com`。
- **噪声模式 / Black Wall Wraith**（若开启）：定期访问热门网站（Bing、Cloudflare、Google 静态资源）。
- **工具与附加功能**（仅使用时）：泄漏测试（`api.ipify.org`、`ipapi.co`）、指纹检测与调试页面（`ip-api.com`，未加密的 HTTP）、流量地图（`ipwho.is`）、GPS 伪装的地图与搜索（OpenStreetMap、Google）、WARP 注册（Cloudflare）、连通性检查（`connectivitycheck.gstatic.com`）。

问题报告在设备上生成，密钥、密码、IP 和域名已遮盖，只有你自己复制或分享时才会离开设备。

---

## VPN 流量

ChimeraWire 使用你选择的协议（VLESS、VMess、Trojan、Hysteria2、WireGuard 等）建立加密隧道。你的流量通过**你自己指定的 VPN 服务器**传输。我们不运营这些服务器，也不对其运营者的政策负责。请选择你信任的服务器。

---

## Android 权限

应用请求以下权限：

| 权限 | 原因 |
|---|---|
| `BIND_VPN_SERVICE` | 通过 Android VpnService API 建立 VPN 隧道 |
| `INTERNET` | 连接 VPN 服务器并下载订阅 |
| `CAMERA`（可选） | 扫描含服务器配置的二维码 |
| `QUERY_ALL_PACKAGES` | 为分应用代理和防火墙列出应用 |
| `REQUEST_INSTALL_PACKAGES` | 安装你同意的应用更新 |
| `FOREGROUND_SERVICE` | 在屏幕关闭时让 VPN 在后台运行 |
| `RECEIVE_BOOT_COMPLETED` | 设备开机时自动连接（若已启用） |
| `ACCESS_FINE_LOCATION` *（可选）* | 仅用于 GPS 伪装功能（GeoSpoof）— 单独请求 |
| `MOCK_LOCATION` *（可选）* | 仅用于 GPS 伪装功能 |

这些权限均不用于收集你的数据。

---

## GPS 伪装（GeoSpoof）

GPS 伪装功能会更改 Android 报告给各应用的坐标。它完全在本地运行 — 任何坐标（真实或虚假）都不会发送给我们或任何第三方。它需要在 Android 开发者选项中启用“模拟位置应用”。

---

## 儿童

本应用不面向 13 岁以下人群。我们不收集任何数据，包括来自儿童的数据。

---

## 政策变更

若政策发生重大变更，我们会更新本文顶部的日期。完整的变更历史可在仓库的 git 历史中查看。

---

## 联系方式

隐私相关问题：在 [github.com/voksed/ChimeraWire/issues](https://github.com/voksed/ChimeraWire/issues) 提交 issue。
