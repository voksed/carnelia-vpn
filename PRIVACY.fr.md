# Politique de confidentialité — ChimeraWire

[English](PRIVACY.md) · [Русский](PRIVACY.ru.md) · [Español](PRIVACY.es.md) · [中文](PRIVACY.zh.md) · [العربية](PRIVACY.ar.md) · **Français**

**Dernière mise à jour :** décembre 2026

---

## En bref

ChimeraWire ne collecte, ne stocke ni ne transmet aucune donnée personnelle.
Aucun serveur d'analytique. Aucune télémétrie. Aucune inscription. Aucun compte.

Tout ce que l'appli enregistre reste sur votre appareil. Nous n'avons pas de serveurs à nous, et donc aucun moyen de savoir qui vous êtes ni ce que vous faites.

---

## Ce que nous ne collectons PAS

Nous ne collectons pas et n'avons pas accès à :

- votre trafic internet, vos requêtes DNS ou les sites visités
- votre adresse IP, votre position ou les informations de l'appareil
- les journaux de connexion (horodatages, durée des sessions)
- tout identifiant utilisateur
- les rapports de plantage, événements ou métriques d'usage

L'appli ne contient aucun SDK d'analytique (ni Firebase, Amplitude, Mixpanel ou similaire).

---

## Ce qui est stocké localement sur votre appareil

L'appli enregistre les données **uniquement sur votre appareil** via Android SharedPreferences et le stockage interne :

| Données | Emplacement | Finalité |
|---|---|---|
| Configurations de serveur (nom, adresse, port, protocole, UUID) | SharedPreferences | Fonctionnement du VPN |
| URL d'abonnement | SharedPreferences | Mise à jour de la liste des serveurs |
| Paramètres (Kill Switch, fragmentation, bruit, etc.) | SharedPreferences | Préférences de l'appli |
| Journaux du cœur (facultatif) | Stockage interne | Débogage — supprimés à la désinstallation de l'appli |
| Sauvegarde chiffrée des serveurs (facultative) | Fichier que vous choisissez | AES-256, protégée par votre mot de passe |
| Journal du test de blocage et réglages appris | Stockage interne | Réappliquer ce qui fonctionne sur votre réseau ; le journal peut être effacé |

Ces données **ne quittent jamais votre appareil** et ne nous sont accessibles en aucune circonstance.

---

## Abonnements (Subscription URL)

Si vous ajoutez une URL d'abonnement, l'appli contacte régulièrement cette adresse pour récupérer une liste de serveurs à jour. Cette requête part **directement** de votre appareil vers le serveur d'abonnement — nous ne sommes pas un intermédiaire et ne voyons ni la requête ni la réponse. La manière dont ce serveur d'abonnement traite les données relève de la responsabilité de son fournisseur, pas de la nôtre.

---

## Requêtes que l'application fait d'elle-même

Ces services reçoivent votre adresse IP comme n'importe quel site. Nous ne recevons rien.

- **Au démarrage :** GitHub Releases (`api.github.com`) pour chercher une mise à jour.
- **Test de blocage**, quand vous le lancez : les sites de votre liste et DNS sur HTTPS vers `1.1.1.1`.
- **Contournement et DNS :** les serveurs DNS choisis (AdGuard si l'option est active) ; DNS sur HTTPS vers `1.1.1.1` et `8.8.8.8` si des réponses falsifiées sont détectées.
- **« Pourquoi ça ne se connecte pas ? »**, quand vous le lancez : `1.1.1.1`, `dns.google`, votre serveur et, une fois connecté, `speed.cloudflare.com`.
- **Mode bruit / Black Wall Wraith**, s'il est activé : requêtes périodiques vers des sites populaires (Bing, Cloudflare, statiques Google).
- **Outils et extras**, seulement à l'usage : test de fuites (`api.ipify.org`, `ipapi.co`), empreinte et écran de débogage (`ip-api.com`, en HTTP non chiffré), carte du trafic (`ipwho.is`), carte et recherche pour la falsification GPS (OpenStreetMap, Google), inscription WARP (Cloudflare), tests de connectivité (`connectivitycheck.gstatic.com`).

Le rapport de problème est créé sur l'appareil, clés, mots de passe, IP et domaines masqués, et n'en sort que si vous le copiez ou le partagez.

---

## Trafic VPN

ChimeraWire crée un tunnel chiffré avec le protocole que vous choisissez (VLESS, VMess, Trojan, Hysteria2, WireGuard, etc.). Votre trafic passe **par le serveur VPN que vous avez vous-même indiqué**. Nous n'exploitons pas ces serveurs et ne sommes pas responsables des politiques de leurs opérateurs. Choisissez des serveurs de confiance.

---

## Autorisations Android

L'appli demande les autorisations suivantes :

| Autorisation | Raison |
|---|---|
| `BIND_VPN_SERVICE` | Créer le tunnel VPN via l'API VpnService d'Android |
| `INTERNET` | Se connecter au serveur VPN et télécharger les abonnements |
| `CAMERA` *(facultatif)* | Scanner des QR codes de configuration |
| `QUERY_ALL_PACKAGES` | Lister les applications pour le tunnel fractionné et le pare-feu |
| `REQUEST_INSTALL_PACKAGES` | Installer les mises à jour que vous acceptez |
| `FOREGROUND_SERVICE` | Garder le VPN actif en arrière-plan, écran éteint |
| `RECEIVE_BOOT_COMPLETED` | Connexion auto au démarrage de l'appareil (si activée) |
| `ACCESS_FINE_LOCATION` *(facultative)* | Uniquement pour la falsification GPS (GeoSpoof) — demandée séparément |
| `MOCK_LOCATION` *(facultative)* | Uniquement pour la falsification GPS |

Aucune de ces autorisations n'est utilisée pour collecter des données à votre sujet.

---

## Falsification GPS (GeoSpoof)

La fonction de falsification GPS modifie les coordonnées qu'Android communique aux applis. Elle fonctionne entièrement en local — aucune coordonnée (réelle ou fausse) n'est envoyée à nous ni à un tiers. Elle nécessite d'activer « l'appli de position fictive » dans les options développeur d'Android.

---

## Enfants

L'appli n'est pas destinée aux personnes de moins de 13 ans. Nous ne collectons aucune donnée, y compris auprès des enfants.

---

## Modifications de cette politique

En cas de modification substantielle de la politique, nous mettrons à jour la date en haut de ce document. L'historique complet des modifications est disponible dans l'historique git du dépôt.

---

## Contact

Questions sur la confidentialité : ouvrez une issue sur [github.com/voksed/ChimeraWire/issues](https://github.com/voksed/ChimeraWire/issues).
