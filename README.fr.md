<div align="center">

# ChimeraWire

**Client VPN Android gratuit et multi-noyaux pour contourner la censure, avec un contournement local intégré sans serveur.**

[![Android](https://img.shields.io/badge/Android-8%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/voksed/ChimeraWire)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a-555?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20·%20Material%203-FFB690?style=flat-square)](https://developer.android.com/jetpack/compose)
[![CI](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml/badge.svg)](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=flat-square)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.2.4-success?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)

[English](README.md) · [Русский](README.ru.md) · [Español](README.es.md) · [中文](README.zh.md) · [العربية](README.ar.md) · **Français**

</div>

---

## Qu'est-ce que c'est

**ChimeraWire** est un client Android écrit de zéro en Kotlin et Jetpack Compose sur le `VpnService` natif. Il embarque plusieurs noyaux natifs et choisit celui qui convient à votre serveur : VLESS/REALITY, WireGuard, AmneziaWG, Hysteria2, TUIC et WARP. Son moteur **Black Wall** contourne aussi le blocage par nom de site sans aucun serveur.

---

## Nouveautés de la 1.2.4

- Black Wall repose désormais sur un **test de blocage** qui trouve une technique valable sur votre réseau et la vérifie en chargeant une vraie page
- **Éditeur de stratégie**, **mode hybride** (sites choisis en direct, le reste par votre VPN) et journal du test
- Plantages corrigés : le pont du tunnel est maintenant **hev-socks5-tunnel compilé depuis les sources**
- Le VPN se reconnecte tout seul quand le réseau change
- **Rapport de problème** avec données masquées et vérification « Pourquoi ça ne se connecte pas ? »
- arm64-v8a uniquement ; la bibliothèque fermée et le chat P2P sont retirés

---

## Black Wall : contourner sans serveur

Les fournisseurs bloquent souvent un site en lisant son nom (SNI) dans le premier paquet TLS. Black Wall change la façon d'envoyer ce paquet (petits fragments, découpe de l'enregistrement TLS, octet urgent, segment dans le désordre) pour que le filtre ne le reconnaisse pas, tandis que le site le reçoit entier.

1. **Test** : DNS, TCP et TLS sont vérifiés pour votre liste de sites ; les techniques sont répétées et seule celle qui charge une vraie page est conservée, séparément en Wi-Fi et en données mobiles
2. **Démarrez** sans serveur, ou activez le **mode hybride** par-dessus votre serveur VPN
3. **Réglez** à la main dans l'éditeur et testez vos réglages sur vos sites

### Ce qu'il ne fait pas

- **Pas de confidentialité** : sans serveur VPN, votre fournisseur voit toujours les adresses contactées et votre IP ne change pas
- **Pas de garantie** : les méthodes de blocage varient et évoluent ; sous une forte censure cela peut ne pas fonctionner
- Un blocage par IP ou un hébergement étranger bridé exigent un serveur. Les connexions REALITY ne sont pas fragmentées : REALITY masque lui-même sa poignée de main

---

## Fonctionnalités

- **Kill Switch** (dans l'application, avec guide pour « VPN permanent ») et protection contre les fuites IPv6
- **Tunnel fractionné** : seules les applications choisies passent par le VPN, ou toutes sauf elles
- **Connexion automatique** et reconnexion au changement de réseau
- **Double tunnel** (multi-sauts)
- Import de serveurs par URI ou QR, abonnements mis à jour automatiquement, sauvegarde chiffrée
- Statistiques, graphique et carte du trafic ; journaux des noyaux
- **Outils** : audit DNS, test de fuites, inspecteur de paquets, traçage de route, inspecteur TLS, empreinte, scanner de ports, terminal
- **Rapport de problème** masquant clés, UUID, mots de passe, IP et domaines ; **vérification de connexion** qui repère les coupures vers 16 Ko
- Partage de l'APK installé depuis les réglages
- Bouton **panique**, icône déguisée (calculatrice / notes), falsification GPS
- Interface Material 3 : thèmes clair, sombre et AMOLED, Material You sur Android 12+
- **6 langues** : English, Русский, Español, 中文, العربية, Français

---

## Protocoles

VLESS (REALITY / TLS / WS / gRPC), VMess, Trojan, Shadowsocks, WireGuard, AmneziaWG, Hysteria2, TUIC, Cloudflare WARP.

Import depuis des liens `vless://` `vmess://` `ss://` `trojan://` `wireguard://` `hysteria2://` `tuic://`, des configurations WireGuard/AmneziaWG INI et Amnezia JSON, des QR codes et des abonnements.

---

## Noyaux

| Noyau | Bibliothèque native | Rôle |
|---|---|---|
| **Xray-core** 26.3.27 | `libxray_core.so` | VLESS / VMess / Trojan / Shadowsocks / WireGuard |
| **sing-box** 1.13.12 | `libsingbox.so` | Hysteria2 / TUIC / transports modernes |
| **AmneziaWG** 0.2.18 | `libamneziawg.so` | obfuscation AmneziaWG (Jc / S1-S4 / H1-H4 / I1-I5) |
| **Hysteria2** | `libhysteria2.so` | le protocole QUIC Hysteria2 |
| **hev-socks5-tunnel** 2.20.0 | `libhev-socks5-tunnel.so` | pont entre le tunnel Android et les noyaux, compilé depuis les sources |
| **Cloudflare WARP** | (WireGuard) | inscription et connexion WARP |

---

## Télécharger et installer

Récupérez `ChimeraWire-<version>-arm64-v8a.apk` sur [**Releases**](https://github.com/voksed/ChimeraWire/releases/latest). Android 8 ou plus récent sur un appareil **ARM 64 bits** ; pas de version x86 ni 32 bits. L'application cherche les mises à jour au démarrage et peut les installer.

---

## Compiler depuis les sources

Prérequis : JDK 17 et Android SDK (API 34). Les secrets de signature viennent de `keystore.properties` (ignoré par git) ou de variables d'environnement, jamais du dépôt.

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleRelease
```

L'APK se trouve dans `android/app/build/outputs/apk/release/app-arm64-v8a-release.apk`. Chaque push lance les tests, compile l'APK et vérifie les noyaux (l'APK de CI est signé avec une clé jetable). Versions, SHA-256 et recette des bibliothèques natives dans [THIRD_PARTY.md](THIRD_PARTY.md).

---

## Licence

GPLv3, voir [LICENSE](LICENSE). Noyaux intégrés et leurs licences : [THIRD_PARTY.md](THIRD_PARTY.md).

---

## Confidentialité

Ni analyse d'audience, ni comptes, ni serveurs à nous. Ce que l'application contacte d'elle-même est listé dans la [politique de confidentialité](PRIVACY.fr.md) ; voir aussi la [politique de sécurité](SECURITY.md).
