<div align="center">

# aoooa-adb

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![Release](https://img.shields.io/github/v/release/aoooa101/aoooa-adb-android?color=10b981)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![Downloads](https://img.shields.io/github/downloads/aoooa101/aoooa-adb-android/total?color=blueviolet)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![GitHub Stars](https://img.shields.io/github/stars/aoooa101/aoooa-adb-android?color=gold)](https://github.com/aoooa101/aoooa-adb-android/stargazers)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7f52ff)](https://kotlinlang.org/)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-0284c7)](https://developer.android.com)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg)](https://github.com/aoooa101/aoooa-adb-android/pulls)

[简体中文](README.md) | [English](README_EN.md) | [Русский](README_RU.md) | [العربية](README_AR.md) | [Español](README_ES.md) | **Français**

Outil de débogage et de console ADB / Fastboot développé sur l'architecture native Android. Il permet de déboguer des appareils, d'interagir en terminal et de gérer des appareils directement depuis un appareil Android, sans ordinateur.

</div>

---

## Fonctionnalités

- **Débogage filaire USB OTG** : connexion directe à l'appareil cible via USB Host, avec branchement à chaud et autorisation de connexion.
- **Appairage et débogage sans fil** : prise en charge complète de l'appairage sans fil d'Android 11+ (SPAKE2 / TLS 1.3) et des connexions distantes `IP:port` ; permet d'appairer cet appareil (saisie rapide du code depuis la barre de notifications) et d'autres appareils (appairage intelligent / code QR / manuel).
- **Terminal Shell interactif** : pseudo-terminal PTY interactif basé sur AOSP ShellProtocol v2, avec touches de contrôle rapides.
- **Mode de contrôle à distance (Scrcpy)** : réception de l'écran à faible latence, injection tactile inverse et injection des touches de navigation, synchronisation audio AAC.
- **Journalisation en temps réel** : capture continue de Logcat, filtrage par liste blanche/noire d'applications, recherche par mots-clés et export des journaux.
- **Débogage et flashage Fastboot** : connexion directe à un appareil en mode Fastboot, interrogation des variables, redémarrage des partitions et flashage d'images.
- **Attribution en masse de privilèges** : analyse et attribution groupée des autorisations ADB aux applications privilégiées et frameworks courants (Shizuku / Dhizuku / Scene / PermissionDog, etc.).
- **Gestion des fichiers et des applications** : envoi de fichiers par ADB Push, installation d'APK en streaming et édition des permissions de fichiers (avec élévation SU).
- **Commandes rapides et sauvegarde de configuration** : préréglages de commandes de débogage intégrés, catégories personnalisées, gestion par lots et import/export de configuration JSON.
- **Proxy ADB** : service proxy ADB léger intégré (port 5037 par défaut, personnalisable) qui expose l'appareil ADB connecté via une interface de type ADB Server aux autres applications locales ou aux appareils du réseau local ; comprend un commutateur d'accès LAN et un avertissement de risque (ne couvre qu'une partie des services ADB, et n'est pas un ADB Server officiel complet).
- **Service ADB MCP (Model Context Protocol)** : serveur natif intégré à double mode HTTP / SSE, permettant aux grands modèles d'IA (Claude Desktop / Cursor, etc.) de contrôler et déboguer des appareils Android directement via le protocole MCP standard ; négociation de version du protocole, isolation des sessions multi-clients, authentification Bearer Token, moteur de règles bloquant les commandes dangereuses et cache de sortie paginé.

## Version web

Utilisable directement dans le navigateur :

- **En ligne** : [webadb.586251.xyz](https://webadb.586251.xyz) (recommandé)
- **Accès de secours** : [https://aoooa101.github.io/aoooa-webadb/](https://aoooa101.github.io/aoooa-webadb/)
- **Dépôt de la version web** : [aoooa101/aoooa-webadb](https://github.com/aoooa101/aoooa-webadb)

## Téléchargement et installation

Téléchargez les derniers APK précompilés depuis [GitHub Releases](https://github.com/aoooa101/aoooa-adb-android/releases).

## Aide d'utilisation

Consultez le [guide d'utilisation](docs/help_fr.md) pour le débogage filaire USB, le débogage et l'appairage sans fil, la configuration du service MCP et la façon de signaler un problème.

## Structure du projet

```text
app/src/main/
├── java/com/aoooa/adb/
│   ├── MainActivity.kt     # Point d'entrée et cycle de vie de l'application
│   ├── AdbManager.kt       # Connexion globale et machine à états du terminal
│   ├── Prefs.kt            # Persistance des réglages et gestion des commandes
│   ├── adb/                # Cœur du protocole ADB (AdbConnection, AdbCrypto)
│   ├── bridge/             # Abstraction du transport (TcpChannel, UsbChannel)
│   ├── fastboot/           # Client du protocole Fastboot
│   ├── log/                # Moteur de journaux en temps réel et filtrage des applications
│   ├── shizuku/            # Prise en charge de l'API Shizuku
│   ├── pairing/            # Appairage sans fil Android 11+ (AdbPairing, Spake2)
│   ├── control/            # Contrôle à distance et décodage du miroir d'écran (protocole Scrcpy)
│   ├── files/              # Client de navigation et de gestion de fichiers distants
│   ├── mcp/                # Serveur ADB MCP, moteur de règles de sécurité et cache de sortie
│   ├── native/             # Enveloppe d'interface native JNI (AdbNative)
│   ├── model/              # Modèles de données (CommandItem, TerminalLine)
│   ├── app/                # Composants applicatifs (ApkExporter)
│   ├── util/               # Utilitaires (vérification des mises à jour, rotation des journaux, formatage mémoire et tailles)
│   └── ui/                 # Interface Jetpack Compose
├── cpp/                    # Module natif en C (aoooa_adb_native.c)
└── res/                    # Fichiers de ressources
    ├── drawable/           # Graphiques vectoriels et calques d'icônes adaptatives
    ├── mipmap/             # Icônes de secours Android 7.0/7.1 (API 24-25)
    ├── mipmap-anydpi-v26/  # Icônes adaptatives officielles (Android 8.0+)
    ├── values/             # Couleurs, thèmes et ressources de chaînes
    └── xml/                # Filtres de périphériques USB et chemins FileProvider
```

## Autorisations

| Autorisation | Description |
|---|---|
| `INTERNET` | Communication réseau pour le débogage sans fil, transport chiffré TLS et serveur MCP local/LAN |
| `ACCESS_NETWORK_STATE` | Détecte l'état du réseau et la disponibilité du débogage sans fil |
| `NEARBY_WIFI_DEVICES` | Communication avec les appareils du réseau local et découverte mDNS (Android 13+) |
| `POST_NOTIFICATIONS` | Notifications Android 13+ : saisie rapide du code d'appairage et état permanent du service MCP |
| `FOREGROUND_SERVICE` | Maintient en arrière-plan l'appairage sans fil, la communication avec l'appareil et le service MCP |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Déclaration du type de service pour appareils connectés (Android 14+) |
| `CHANGE_WIFI_MULTICAST_STATE` | Réception des paquets multicast Wi-Fi pour la découverte d'appairage mDNS |
| `READ_EXTERNAL_STORAGE` | Lecture des fichiers locaux à envoyer et des APK à installer (Android 12 et inférieur) |
| `QUERY_ALL_PACKAGES` | Permet de lire les applications installées sur l'appareil pour les installer en un appui sur l'appareil cible (autorisation normale, sans boîte de dialogue) |
| `REQUEST_INSTALL_PACKAGES` | Lance l'installateur système pour mettre à jour l'APK depuis l'application |
| `moe.shizuku.manager.permission.API_V23` | Autorisation de l'API privilégiée Shizuku (facultatif) |

## Soutenir le projet

Si ce projet vous est utile, n'hésitez pas à lui donner une Star sur le [dépôt GitHub](https://github.com/aoooa101/aoooa-adb-android).

## Historique des étoiles

<a href="https://star-history.com/#aoooa101/aoooa-adb-android&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
  </picture>
</a>

## Contribuer

Consultez le [guide de contribution (Contributing Guide)](CONTRIBUTING.md) pour la configuration de l'environnement de développement, la compilation locale et les règles de Pull Request.

## Licence

Ce projet est distribué sous la licence [GPL-3.0](LICENSE).
