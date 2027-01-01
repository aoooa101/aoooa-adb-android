<div align="center">

# aoooa-adb

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![Release](https://img.shields.io/github/v/release/aoooa101/aoooa-adb-android?color=10b981)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![Downloads](https://img.shields.io/github/downloads/aoooa101/aoooa-adb-android/total?color=blueviolet)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![GitHub Stars](https://img.shields.io/github/stars/aoooa101/aoooa-adb-android?color=gold)](https://github.com/aoooa101/aoooa-adb-android/stargazers)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7f52ff)](https://kotlinlang.org/)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-0284c7)](https://developer.android.com)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg)](https://github.com/aoooa101/aoooa-adb-android/pulls)

[简体中文](README.md) | [English](README_EN.md) | [Русский](README_RU.md) | [العربية](README_AR.md) | **Español** | [Français](README_FR.md)

Herramienta de depuración y consola ADB / Fastboot desarrollada con arquitectura nativa de Android. Permite depurar dispositivos, interactuar con la terminal y gestionar dispositivos directamente desde un dispositivo Android sin necesidad de ordenador.

</div>

---

## Características

- **Depuración por cable USB OTG**: conexión directa al dispositivo objetivo mediante USB Host, con conexión en caliente y autorización de conexión.
- **Emparejamiento y depuración inalámbrica**: compatibilidad completa con el emparejamiento inalámbrico de Android 11+ (SPAKE2 / TLS 1.3) y conexión remota por `IP:puerto`; permite emparejar el propio dispositivo (entrada rápida del código desde la barra de notificaciones) y otros dispositivos (emparejamiento inteligente / código QR / manual).
- **Terminal interactiva de Shell**: terminal PTY interactiva basada en AOSP ShellProtocol v2, con teclas de acceso rápido habituales.
- **Modo de control remoto (Scrcpy)**: recepción de la pantalla con baja latencia, inyección inversa de toques y teclas de navegación, y sincronización de audio AAC.
- **Sistema de registros en tiempo real**: captura continua de Logcat, filtrado por listas blancas/negras de aplicaciones, búsqueda por palabras clave y exportación de registros.
- **Depuración y flasheo con Fastboot**: conexión directa a dispositivos en modo Fastboot, consulta de variables, reinicio de particiones y flasheo de imágenes.
- **Autorización masiva de privilegios de aplicaciones**: analiza y concede permisos ADB en lote a aplicaciones privilegiadas y de framework habituales (Shizuku / Dhizuku / Scene / PermissionDog, etc.).
- **Gestión de archivos y aplicaciones**: envío de archivos por ADB Push, instalación de APK en streaming y edición de permisos de archivos (con elevación SU).
- **Comandos rápidos y copia de configuración**: preajustes de comandos de depuración integrados, categorías personalizadas, gestión por lotes e importación/exportación de configuración en JSON.
- **Proxy ADB**: servicio ligero de proxy ADB integrado (puerto 5037 por defecto, personalizable) que expone el dispositivo ADB conectado con una interfaz al estilo de ADB Server a otras aplicaciones locales o dispositivos de la red local; incluye interruptor de acceso a la LAN y aviso de riesgos (solo cubre parte de los servicios ADB, no es un ADB Server oficial completo).
- **Servicio ADB MCP (Model Context Protocol)**: servidor nativo integrado de doble modo HTTP / SSE que permite a los principales modelos de IA (Claude Desktop / Cursor, etc.) controlar y depurar dispositivos Android directamente mediante el protocolo MCP estándar; incluye negociación de versiones de protocolo, aislamiento de sesiones de múltiples clientes, autenticación Bearer Token, motor de reglas para bloquear comandos peligrosos y caché paginada de salidas extensas.

## Versión web

Disponible directamente en el navegador:

- **Uso en línea**: [webadb.586251.xyz](https://webadb.586251.xyz) (recomendado)
- **Acceso alternativo**: [https://aoooa101.github.io/aoooa-webadb/](https://aoooa101.github.io/aoooa-webadb/)
- **Repositorio de la versión web**: [aoooa101/aoooa-webadb](https://github.com/aoooa101/aoooa-webadb)

## Descarga e instalación

Descarga los paquetes APK precompilados más recientes en [GitHub Releases](https://github.com/aoooa101/aoooa-adb-android/releases).

## Ayuda de uso

Consulta la [guía de uso](docs/help_es.md) para la depuración por cable USB, la depuración y el emparejamiento inalámbricos, la configuración del servicio MCP y la forma de informar de problemas.

## Estructura del proyecto

```text
app/src/main/
├── java/com/aoooa/adb/
│   ├── MainActivity.kt     # Punto de entrada y ciclo de vida de la aplicación
│   ├── AdbManager.kt       # Conexión global y máquina de estados de la terminal
│   ├── Prefs.kt            # Persistencia de configuración y gestión de comandos
│   ├── adb/                # Núcleo del protocolo ADB (AdbConnection, AdbCrypto)
│   ├── bridge/             # Abstracción del canal de transporte (TcpChannel, UsbChannel)
│   ├── fastboot/           # Cliente del protocolo Fastboot
│   ├── log/                # Motor de registros en tiempo real y filtrado de aplicaciones
│   ├── shizuku/            # Soporte de la API Shizuku
│   ├── pairing/            # Emparejamiento inalámbrico Android 11+ (AdbPairing, Spake2)
│   ├── control/            # Control remoto y decodificación de pantalla (protocolo Scrcpy)
│   ├── files/              # Cliente de exploración y gestión de archivos remotos
│   ├── mcp/                # Servidor ADB MCP, motor de reglas de seguridad y caché de salida
│   ├── native/             # Envoltorio de interfaz nativa JNI (AdbNative)
│   ├── model/              # Modelos de datos (CommandItem, TerminalLine)
│   ├── app/                # Componentes de nivel de aplicación (ApkExporter)
│   ├── util/               # Utilidades (comprobación de actualizaciones, rotación de registros, formato de memoria y tamaños)
│   └── ui/                 # Interfaz Jetpack Compose
├── cpp/                    # Módulo nativo en C (aoooa_adb_native.c)
└── res/                    # Archivos de recursos
    ├── drawable/           # Gráficos vectoriales y capas de iconos adaptativos
    ├── mipmap/             # Iconos de respaldo para Android 7.0/7.1 (API 24-25)
    ├── mipmap-anydpi-v26/  # Iconos adaptativos oficiales (Android 8.0+)
    ├── values/             # Colores, temas y recursos de cadenas
    └── xml/                # Filtros de dispositivos USB y rutas de FileProvider
```

## Permisos

| Permiso | Descripción |
|---|---|
| `INTERNET` | Comunicación de red para depuración inalámbrica, transmisión cifrada TLS y servidor MCP local/LAN |
| `ACCESS_NETWORK_STATE` | Detecta el estado de la red y la disponibilidad de la depuración inalámbrica |
| `NEARBY_WIFI_DEVICES` | Comunicación con dispositivos de la red local y descubrimiento mDNS (Android 13+) |
| `POST_NOTIFICATIONS` | Notificaciones en Android 13+: entrada rápida del código de emparejamiento y estado permanente del servicio MCP |
| `FOREGROUND_SERVICE` | Mantiene en segundo plano el emparejamiento inalámbrico, la comunicación con el dispositivo y el servicio MCP |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Declaración del tipo de servicio de dispositivos conectados (Android 14+) |
| `CHANGE_WIFI_MULTICAST_STATE` | Recepción de paquetes multicast Wi-Fi para el descubrimiento del emparejamiento mDNS |
| `READ_EXTERNAL_STORAGE` | Lectura de archivos locales para envío e instalación de APK (Android 12 y anteriores) |
| `QUERY_ALL_PACKAGES` | Permite leer las aplicaciones instaladas en el dispositivo para instalarlas en el dispositivo objetivo con un toque (permiso normal, sin diálogos) |
| `REQUEST_INSTALL_PACKAGES` | Abre el instalador del sistema para actualizar la APK desde la aplicación |
| `moe.shizuku.manager.permission.API_V23` | Autorización de la API privilegiada de Shizuku (opcional) |

## Apoya el proyecto

Si este proyecto te resulta útil, dale una Star en el [repositorio de GitHub](https://github.com/aoooa101/aoooa-adb-android).

## Historial de estrellas

<a href="https://star-history.com/#aoooa101/aoooa-adb-android&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
  </picture>
</a>

## Contribuir

Consulta la [guía de contribución (Contributing Guide)](CONTRIBUTING.md) para la configuración del entorno de desarrollo, la compilación local y las normas de Pull Request.

## Licencia

Este proyecto se distribuye bajo la licencia [GPL-3.0](LICENSE).
