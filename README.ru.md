<div align="center">

# ChimeraWire

**Бесплатный многоядерный VPN-клиент для Android для обхода блокировок, со встроенным локальным обходом без сервера.**

[![Android](https://img.shields.io/badge/Android-8%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/voksed/ChimeraWire)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a-555?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20·%20Material%203-FFB690?style=flat-square)](https://developer.android.com/jetpack/compose)
[![CI](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml/badge.svg)](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=flat-square)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.2.4-success?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)

[English](README.md) · **Русский** · [Español](README.es.md) · [中文](README.zh.md) · [العربية](README.ar.md) · [Français](README.fr.md)

</div>

---

## Что это

**ChimeraWire** — Android-клиент, написанный с нуля на Kotlin и Jetpack Compose поверх системного `VpnService`. Внутри несколько нативных ядер, нужное выбирается под ваш сервер: одно приложение работает с VLESS/REALITY, WireGuard, AmneziaWG, Hysteria2, TUIC и WARP. Движок **Black Wall** умеет обходить блокировку по имени сайта вообще без сервера.

---

## Что нового в 1.2.4

- Black Wall построен вокруг **теста блокировок**: он находит приём, работающий в вашей сети, и проверяет его загрузкой настоящей страницы
- **Редактор стратегии**, **гибридный режим** (выбранные сайты напрямую, остальное через VPN) и журнал проверки
- Исправлены падения: мост туннеля теперь **hev-socks5-tunnel, собранный из исходника**
- VPN сам переподключается при смене сети
- **Отчёт о проблеме** со скрытием данных и проверка «Почему не коннектится?»
- Только arm64-v8a; закрытая библиотека и P2P-чат убраны

---

## Black Wall: обход без сервера

Провайдеры часто блокируют сайт, читая его имя (SNI) в первом TLS-пакете. Black Wall меняет способ отправки этого пакета (мелкие фрагменты, разбиение TLS-записи, urgent-байт, сегмент вне порядка): фильтр его не узнаёт, а сайт получает целым.

1. **Тест**: проверяются DNS, TCP и TLS до сайтов из вашего списка; приёмы пробуются несколько раз, остаётся только тот, с которым грузится настоящая страница, отдельно для Wi-Fi и мобильной сети
2. **Запуск** без сервера или **гибридный режим** поверх вашего VPN-сервера
3. **Настройка** вручную в редакторе стратегии с проверкой на ваших сайтах

### Чего он не делает

- Это **не приватность**: без VPN-сервера провайдер видит, к каким адресам вы подключаетесь, а ваш IP не меняется
- Это **не гарантия**: методы блокировки различаются и меняются, при сильной цензуре обход может не работать
- Блокировка по IP или урезанный зарубежный хостинг требуют сервера. Соединения REALITY не фрагментируются: REALITY сам маскирует рукопожатие

---

## Возможности

- **Kill Switch** (в приложении и подсказка про системный «Always-on») и защита от утечки IPv6
- **Раздельное туннелирование**: через VPN только выбранные приложения или все, кроме выбранных
- **Автоподключение** и переподключение при смене сети
- **Двойной туннель** (multi-hop)
- Импорт серверов по ссылке или QR, подписки с автообновлением, зашифрованный бэкап
- Статистика, график и карта трафика; логи ядер
- **Инструменты**: аудит DNS, тест утечек, инспектор пакетов, трассировка, TLS-инспектор, проверка отпечатка, сканер портов, терминал
- **Отчёт о проблеме** со скрытием ключей, UUID, паролей, IP и доменов; **проверка соединения**, замечающая обрыв около 16 КБ
- Отправка установленного APK из настроек
- Кнопка **паники**, маскировка иконки (калькулятор / заметки), подмена GPS
- Интерфейс Material 3: светлая, тёмная и AMOLED темы, Material You на Android 12+
- **6 языков**: English, Русский, Español, 中文, العربية, Français

---

## Протоколы

VLESS (REALITY / TLS / WS / gRPC), VMess, Trojan, Shadowsocks, WireGuard, AmneziaWG, Hysteria2, TUIC, Cloudflare WARP.

Импорт из ссылок `vless://` `vmess://` `ss://` `trojan://` `wireguard://` `hysteria2://` `tuic://`, конфигов WireGuard/AmneziaWG INI и Amnezia JSON, QR-кодов и подписок.

---

## Ядра

| Ядро | Нативная библиотека | Что делает |
|---|---|---|
| **Xray-core** 26.3.27 | `libxray_core.so` | VLESS / VMess / Trojan / Shadowsocks / WireGuard |
| **sing-box** 1.13.12 | `libsingbox.so` | Hysteria2 / TUIC / современные транспорты |
| **AmneziaWG** 0.2.18 | `libamneziawg.so` | обфускация AmneziaWG (Jc / S1-S4 / H1-H4 / I1-I5) |
| **Hysteria2** | `libhysteria2.so` | QUIC-протокол Hysteria2 |
| **hev-socks5-tunnel** 2.20.0 | `libhev-socks5-tunnel.so` | мост между туннелем Android и ядрами, собран из исходника |
| **Cloudflare WARP** | (WireGuard) | регистрация и подключение WARP |

---

## Скачать и установить

Возьмите `ChimeraWire-<версия>-arm64-v8a.apk` на странице [**Releases**](https://github.com/voksed/ChimeraWire/releases/latest). Нужен Android 8 или новее на **64-битном ARM**; сборок для x86 и 32-битных устройств нет. Приложение проверяет обновления при запуске и ставит их само.

---

## Сборка из исходников

Нужны JDK 17 и Android SDK (API 34). Данные подписи берутся из `keystore.properties` (в .gitignore) или переменных окружения, в репозитории их нет.

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleRelease
```

APK появится в `android/app/build/outputs/apk/release/app-arm64-v8a-release.apk`. На каждый push запускаются тесты, сборка и проверка нативных ядер (APK из CI подписан одноразовым ключом). Версии, SHA-256 и рецепт сборки нативных библиотек в [THIRD_PARTY.md](THIRD_PARTY.md).

---

## Лицензия

GPLv3, см. [LICENSE](LICENSE). Встроенные ядра и их лицензии: [THIRD_PARTY.md](THIRD_PARTY.md).

---

## Конфиденциальность

Без аналитики, аккаунтов и собственных серверов. К чему приложение обращается само, перечислено в [политике конфиденциальности](PRIVACY.ru.md); см. также [политику безопасности](SECURITY.md).
