# Política de privacidad — ChimeraWire

[English](PRIVACY.md) · [Русский](PRIVACY.ru.md) · **Español** · [中文](PRIVACY.zh.md) · [العربية](PRIVACY.ar.md) · [Français](PRIVACY.fr.md)

**Última actualización:** diciembre de 2026

---

## En resumen

ChimeraWire no recopila, almacena ni transmite ningún dato personal.
Sin servidores de analítica. Sin telemetría. Sin registro. Sin cuentas.

Todo lo que la app guarda permanece en tu dispositivo. No tenemos servidores propios y, por tanto, ninguna forma de saber quién eres ni qué haces.

---

## Lo que NO recopilamos

No recopilamos ni tenemos acceso a:

- tu tráfico de internet, consultas DNS o sitios visitados
- tu dirección IP, ubicación o información del dispositivo
- registros de conexión (marcas de tiempo, duración de sesión)
- ningún identificador de usuario
- informes de fallos, eventos o métricas de uso

La app no contiene ningún SDK de analítica (ni Firebase, Amplitude, Mixpanel ni similares).

---

## Lo que se guarda localmente en tu dispositivo

La app guarda datos **solo en tu dispositivo** mediante Android SharedPreferences y el almacenamiento interno:

| Datos | Dónde se guardan | Finalidad |
|---|---|---|
| Configuraciones de servidor (nombre, dirección, puerto, protocolo, UUID) | SharedPreferences | Funcionamiento de la VPN |
| URL de suscripciones | SharedPreferences | Actualizar la lista de servidores |
| Ajustes (Kill Switch, fragmentación, ruido, etc.) | SharedPreferences | Preferencias de la app |
| Registros del núcleo (opcional) | Almacenamiento interno | Depuración — se eliminan al desinstalar la app |
| Copia cifrada de servidores (opcional) | Archivo que elijas | AES-256, protegido por tu contraseña |
| Registro de la prueba de bloqueos y ajustes aprendidos | Almacenamiento interno | Repetir lo que funciona en tu red; el registro se puede borrar |

Estos datos **nunca salen de tu dispositivo** y no nos resultan accesibles en ninguna circunstancia.

---

## Suscripciones (Subscription URL)

Si añades una URL de suscripción, la app contacta periódicamente esa dirección para obtener una lista de servidores actualizada. Esta solicitud va **directamente** de tu dispositivo al servidor de suscripción — no somos intermediarios y no vemos ni la solicitud ni la respuesta. Cómo trata los datos ese servidor de suscripción es responsabilidad de su proveedor, no nuestra.

---

## Peticiones que la app hace por sí misma

Estos servicios reciben tu dirección IP como cualquier sitio web. Nosotros no recibimos nada.

- **Al iniciar:** GitHub Releases (`api.github.com`) para buscar actualizaciones.
- **Prueba de bloqueos**, cuando la inicias: los sitios de tu lista y DNS sobre HTTPS a `1.1.1.1`.
- **Rodeo y DNS:** los servidores DNS que elijas (AdGuard si está activado); DNS sobre HTTPS a `1.1.1.1` y `8.8.8.8` si se detectan respuestas falsificadas.
- **«¿Por qué no conecta?»**, cuando la ejecutas: `1.1.1.1`, `dns.google`, tu servidor y, si estás conectado, `speed.cloudflare.com`.
- **Modo ruido / Black Wall Wraith**, si está activado: peticiones periódicas a sitios populares (Bing, Cloudflare, estáticos de Google).
- **Herramientas y extras**, solo al usarlos: prueba de fugas (`api.ipify.org`, `ipapi.co`), huella y pantalla de depuración (`ip-api.com`, por HTTP sin cifrar), mapa de tráfico (`ipwho.is`), mapa y búsqueda del falseo de GPS (OpenStreetMap, Google), registro WARP (Cloudflare), comprobaciones de conectividad (`connectivitycheck.gstatic.com`).

El informe de problemas se crea en el dispositivo, con claves, contraseñas, IP y dominios ocultos, y solo sale si tú lo copias o compartes.

---

## Tráfico de la VPN

ChimeraWire crea un túnel cifrado con el protocolo que elijas (VLESS, VMess, Trojan, Hysteria2, WireGuard, etc.). Tu tráfico pasa **por el servidor VPN que tú mismo indicaste**. No operamos esos servidores ni somos responsables de las políticas de sus operadores. Elige servidores en los que confíes.

---

## Permisos de Android

La app solicita los siguientes permisos:

| Permiso | Motivo |
|---|---|
| `BIND_VPN_SERVICE` | Crear el túnel VPN mediante la API VpnService de Android |
| `INTERNET` | Conectar al servidor VPN y descargar suscripciones |
| `CAMERA` *(opcional)* | Escanear códigos QR con configuraciones |
| `QUERY_ALL_PACKAGES` | Listar apps para el túnel dividido y el cortafuegos |
| `REQUEST_INSTALL_PACKAGES` | Instalar las actualizaciones que aceptes |
| `FOREGROUND_SERVICE` | Mantener la VPN en segundo plano con la pantalla apagada |
| `RECEIVE_BOOT_COMPLETED` | Conexión automática al arrancar el dispositivo (si está activada) |
| `ACCESS_FINE_LOCATION` *(opcional)* | Solo para la función de falseo de GPS (GeoSpoof) — se solicita aparte |
| `MOCK_LOCATION` *(opcional)* | Solo para la función de falseo de GPS |

Ninguno de estos permisos se usa para recopilar datos sobre ti.

---

## Falseo de GPS (GeoSpoof)

La función de falseo de GPS cambia las coordenadas que Android comunica a las apps. Funciona totalmente en local — ninguna coordenada (real o falsa) se nos envía a nosotros ni a terceros. Requiere activar la «app de ubicación simulada» en las opciones de desarrollador de Android.

---

## Menores

La app no está destinada a menores de 13 años. No recopilamos ningún dato, tampoco de menores.

---

## Cambios en esta política

Si la política cambia de forma sustancial, actualizaremos la fecha en la parte superior de este documento. El historial completo de cambios está disponible en el historial de git del repositorio.

---

## Contacto

Preguntas sobre privacidad: abre un issue en [github.com/voksed/ChimeraWire/issues](https://github.com/voksed/ChimeraWire/issues).
