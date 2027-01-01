<div align="center">

# aoooa-adb

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![Release](https://img.shields.io/github/v/release/aoooa101/aoooa-adb-android?color=10b981)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![Downloads](https://img.shields.io/github/downloads/aoooa101/aoooa-adb-android/total?color=blueviolet)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![GitHub Stars](https://img.shields.io/github/stars/aoooa101/aoooa-adb-android?color=gold)](https://github.com/aoooa101/aoooa-adb-android/stargazers)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7f52ff)](https://kotlinlang.org/)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-0284c7)](https://developer.android.com)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg)](https://github.com/aoooa101/aoooa-adb-android/pulls)

[简体中文](README.md) | **English** | [Русский](README_RU.md) | [العربية](README_AR.md) | [Español](README_ES.md) | [Français](README_FR.md)

A native Android-based ADB / Fastboot debugging and console tool. Debug devices, interact with terminals, and manage devices directly from your Android device without a computer.

</div>

---

## Features

- **USB OTG Wired Debugging**: Directly connect to target devices via USB Host mode, supporting plug-and-play and connection authorization.
- **Wireless Pairing & Debugging**: Fully supports Android 11+ wireless pairing workflows (SPAKE2 / TLS 1.3) and standard `IP:Port` remote connections; supports pairing this device (quick code entry from the notification shade) and pairing other devices (Smart Discovery / QR Code / Manual pairing).
- **Interactive Shell Terminal**: Implements an interactive PTY pseudo-terminal based on AOSP ShellProtocol v2, complete with convenient shortcut keys.
- **Remote Control Mode (Scrcpy)**: Low-latency screen streaming, reverse touch and navigation key injection, supporting AAC audio synchronization.
- **Real-time Logging System**: Supports streaming Logcat capture, package whitelist/blacklist filtering, keyword search, and log export.
- **Fastboot Flashing & Debugging**: Direct connection in Fastboot mode for querying device variables, rebooting partitions, and flashing images.
- **Batch App Privilege Authorization**: Scans and grants ADB privileges to common third-party tools (Shizuku, Dhizuku, Scene, PermissionDog, etc.).
- **File & App Management**: Supports ADB Push file transfers, streaming APK installations, and file permission editing (including SU elevation).
- **Shortcut Presets & Backup**: Built-in debugging presets with custom categories, batch management, and JSON configuration import/export.
- **ADB Proxy**: Built-in lightweight ADB proxy service (listening on port 5037 by default, customizable), exposing the connected ADB device through an ADB Server-style interface to other local apps or LAN devices, with a LAN access toggle and risk warning (covers a subset of ADB services, not a full official ADB Server).
- **ADB MCP Service (Model Context Protocol)**: Built-in native HTTP / SSE dual-mode server, allowing LLMs (Claude Desktop, Cursor, etc.) to control and debug Android devices over standard MCP, with protocol version negotiation and multi-client session isolation, featuring Bearer Token authentication, customizable command blocking rules, and paginated output caching.

## Web Version

Available directly in your browser:

- **Live Demo**: [webadb.586251.xyz](https://webadb.586251.xyz) (Recommended)
- **Alternative Entry**: [https://aoooa101.github.io/aoooa-webadb/](https://aoooa101.github.io/aoooa-webadb/)
- **Web Repository**: [aoooa101/aoooa-webadb](https://github.com/aoooa101/aoooa-webadb)

## Download & Installation

Visit [GitHub Releases](https://github.com/aoooa101/aoooa-adb-android/releases) to download the latest pre-built APK packages.

## Usage Help

See the [Usage Guide](docs/help_en.md) for USB wired debugging, wireless debugging and pairing, MCP service setup, and how to report issues.

## Project Structure

```text
app/src/main/
├── java/com/aoooa/adb/
│   ├── MainActivity.kt     # Application entry point and lifecycle
│   ├── AdbManager.kt       # Global connection & terminal state machine
│   ├── Prefs.kt            # Configuration persistence & shortcut management
│   ├── adb/                # ADB protocol core (AdbConnection, AdbCrypto)
│   ├── bridge/             # Transport channel abstraction (TcpChannel, UsbChannel)
│   ├── fastboot/           # Fastboot protocol client
│   ├── log/                # Real-time log engine & app filtering
│   ├── shizuku/            # Shizuku API extension support
│   ├── pairing/            # Android 11+ wireless pairing engine (AdbPairing, Spake2)
│   ├── control/            # Remote control & screen mirroring decoding (Scrcpy protocol)
│   ├── files/              # Remote file explorer & manager client
│   ├── mcp/                # ADB MCP server, security rules engine & output caching
│   ├── native/             # JNI native interface wrapper (AdbNative)
│   ├── model/              # Data models (CommandItem, TerminalLine)
│   ├── app/                # Application components (ApkExporter)
│   ├── util/               # Utilities (update checker, log rotation, memory and size formatting)
│   └── ui/                 # Jetpack Compose UI
├── cpp/                    # Native C module (aoooa_adb_native.c)
└── res/                    # Resource files
    ├── drawable/           # Vector graphics & adaptive icon layers
    ├── mipmap/             # Legacy fallback app icons (API 24-25)
    ├── mipmap-anydpi-v26/  # Android 8.0+ official Adaptive Icons
    ├── values/             # Colors, themes, and string resources
    └── xml/                # USB device filter and FileProvider paths
```

## Permissions

| Permission | Description |
|---|---|
| `INTERNET` | Network communication, TLS encrypted transmission for wireless debugging, and local/LAN MCP server listening |
| `ACCESS_NETWORK_STATE` | Detects network connectivity and wireless debugging availability |
| `NEARBY_WIFI_DEVICES` | Local network device communication and mDNS discovery (Android 13+) |
| `POST_NOTIFICATIONS` | Displays pairing status, quick inputs, and ongoing MCP service status in the notification bar (Android 13+) |
| `FOREGROUND_SERVICE` | Keeps background wireless pairing, device communication, and MCP services stable |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Declares connected device service type (Android 14+) |
| `CHANGE_WIFI_MULTICAST_STATE` | Receives local Wi-Fi multicast packets for mDNS pairing discovery |
| `READ_EXTERNAL_STORAGE` | Reads local files for push transfers and APK installs (Android 12 and below) |
| `QUERY_ALL_PACKAGES` | Allows querying installed apps on the host device for direct one-tap installation to target (Normal permission, zero popups) |
| `REQUEST_INSTALL_PACKAGES` | Launches package installer for in-app updates (Android 8.0+) |
| `moe.shizuku.manager.permission.API_V23` | Shizuku privileged API authorization (Optional) |

## Support the Project

If this project helps you, please consider giving it a Star on [GitHub](https://github.com/aoooa101/aoooa-adb-android).

## Star History

<a href="https://star-history.com/#aoooa101/aoooa-adb-android&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
  </picture>
</a>

## Contributing

Please refer to the [Contributing Guide](CONTRIBUTING.md) for development setup, local build instructions, and Pull Request guidelines.

## License

This project is licensed under the [GPL-3.0](LICENSE) License.
