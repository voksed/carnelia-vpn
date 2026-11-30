<div align="center">

# ChimeraWire

**Cliente VPN gratuito y multinúcleo para Android para sortear la censura, con un rodeo local integrado que no necesita servidor.**

[![Android](https://img.shields.io/badge/Android-8%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/voksed/ChimeraWire)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a-555?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20·%20Material%203-FFB690?style=flat-square)](https://developer.android.com/jetpack/compose)
[![CI](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml/badge.svg)](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=flat-square)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.2.4-success?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)

[English](README.md) · [Русский](README.ru.md) · **Español** · [中文](README.zh.md) · [العربية](README.ar.md) · [Français](README.fr.md)

</div>

---

## ¿Qué es?

**ChimeraWire** es un cliente Android escrito desde cero en Kotlin y Jetpack Compose sobre el `VpnService` nativo. Incluye varios núcleos nativos y elige el adecuado para tu servidor: VLESS/REALITY, WireGuard, AmneziaWG, Hysteria2, TUIC y WARP. Su motor **Black Wall** también sortea el bloqueo por nombre de sitio sin ningún servidor.

---

## Novedades en 1.2.4

- Black Wall se basa ahora en una **prueba de bloqueos** que encuentra una técnica válida en tu red y la verifica cargando una página real
- **Editor de estrategia**, **modo híbrido** (sitios elegidos directos, el resto por tu VPN) y registro de la prueba
- Cierres corregidos: el puente del túnel es ahora **hev-socks5-tunnel compilado desde el código fuente**
- La VPN se reconecta sola al cambiar de red
- **Informe de problemas** con datos ocultos y la comprobación «¿Por qué no conecta?»
- Solo arm64-v8a; se eliminan la biblioteca cerrada y el chat P2P

---

## Black Wall: sortear sin servidor

Los proveedores suelen bloquear un sitio leyendo su nombre (SNI) en el primer paquete TLS. Black Wall cambia cómo se envía ese paquete (fragmentos pequeños, división del registro TLS, un byte urgente, un segmento desordenado) para que el filtro no lo reconozca y el sitio lo reciba entero.

1. **Prueba**: se comprueban DNS, TCP y TLS de tu lista de sitios; las técnicas se repiten y solo se guarda la que carga una página real, por separado para Wi-Fi y datos móviles
2. **Inicia** sin servidor o activa el **modo híbrido** sobre tu servidor VPN
3. **Ajusta** a mano en el editor y comprueba tus ajustes con tus sitios

### Lo que no hace

- **No es privacidad**: sin servidor VPN tu proveedor sigue viendo a qué direcciones te conectas y tu IP no cambia
- **No es una garantía**: los métodos de bloqueo varían y cambian; con censura fuerte puede no funcionar
- El bloqueo por IP o el hosting extranjero estrangulado requieren un servidor. Las conexiones REALITY no se fragmentan: REALITY disfraza su propio saludo

---

## Características

- **Kill Switch** (en la app, con guía para «Siempre activada» del sistema) y protección contra fugas IPv6
- **Túnel dividido**: solo las apps elegidas por la VPN, o todas menos las elegidas
- **Conexión automática** y reconexión al cambiar de red
- **Doble túnel** (multisalto)
- Importación de servidores por URI o QR, suscripciones con actualización automática, copia cifrada
- Estadísticas, gráfica y mapa de tráfico; registros de los núcleos
- **Herramientas**: auditoría DNS, prueba de fugas, inspector de paquetes, trazado de rutas, inspector TLS, huella, escáner de puertos, terminal
- **Informe de problemas** con claves, UUID, contraseñas, IP y dominios ocultos; **comprobación de conexión** que detecta cortes cerca de 16 KB
- Compartir el APK instalado desde Ajustes
- Botón de **pánico**, icono disfrazado (calculadora / notas), falseo de GPS
- Interfaz Material 3: temas claro, oscuro y AMOLED, Material You en Android 12+
- **6 idiomas**: English, Русский, Español, 中文, العربية, Français

---

## Protocolos

VLESS (REALITY / TLS / WS / gRPC), VMess, Trojan, Shadowsocks, WireGuard, AmneziaWG, Hysteria2, TUIC, Cloudflare WARP.

Importa desde enlaces `vless://` `vmess://` `ss://` `trojan://` `wireguard://` `hysteria2://` `tuic://`, configuraciones WireGuard/AmneziaWG INI y Amnezia JSON, códigos QR y suscripciones.

---

## Núcleos

| Núcleo | Biblioteca nativa | Función |
|---|---|---|
| **Xray-core** 26.3.27 | `libxray_core.so` | VLESS / VMess / Trojan / Shadowsocks / WireGuard |
| **sing-box** 1.13.12 | `libsingbox.so` | Hysteria2 / TUIC / transportes modernos |
| **AmneziaWG** 0.2.18 | `libamneziawg.so` | ofuscación AmneziaWG (Jc / S1-S4 / H1-H4 / I1-I5) |
| **Hysteria2** | `libhysteria2.so` | el protocolo QUIC Hysteria2 |
| **hev-socks5-tunnel** 2.20.0 | `libhev-socks5-tunnel.so` | puente entre el túnel de Android y los núcleos, compilado desde el código fuente |
| **Cloudflare WARP** | (WireGuard) | registro y conexión WARP |

---

## Descargar e instalar

Descarga `ChimeraWire-<versión>-arm64-v8a.apk` en [**Releases**](https://github.com/voksed/ChimeraWire/releases/latest). Requiere Android 8 o posterior en un dispositivo **ARM de 64 bits**; no hay versión x86 ni de 32 bits. La app busca actualizaciones al iniciarse y puede instalarlas.

---

## Compilar desde el código

Requisitos: JDK 17 y Android SDK (API 34). Los datos de firma se leen de `keystore.properties` (ignorado por git) o de variables de entorno, nunca del repositorio.

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleRelease
```

El APK queda en `android/app/build/outputs/apk/release/app-arm64-v8a-release.apk`. Cada push ejecuta las pruebas, compila el APK y comprueba los núcleos (el APK de CI se firma con una clave desechable). Versiones, SHA-256 y receta de las bibliotecas nativas en [THIRD_PARTY.md](THIRD_PARTY.md).

---

## Licencia

GPLv3, ver [LICENSE](LICENSE). Núcleos incluidos y sus licencias: [THIRD_PARTY.md](THIRD_PARTY.md).

---

## Privacidad

Sin analítica, sin cuentas y sin servidores propios. Lo que la app contacta por sí misma figura en la [Política de privacidad](PRIVACY.es.md); ver también la [Política de seguridad](SECURITY.md).
