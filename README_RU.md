<div align="center">

# aoooa-adb

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![Release](https://img.shields.io/github/v/release/aoooa101/aoooa-adb-android?color=10b981)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![Downloads](https://img.shields.io/github/downloads/aoooa101/aoooa-adb-android/total?color=blueviolet)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![GitHub Stars](https://img.shields.io/github/stars/aoooa101/aoooa-adb-android?color=gold)](https://github.com/aoooa101/aoooa-adb-android/stargazers)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7f52ff)](https://kotlinlang.org/)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-0284c7)](https://developer.android.com)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg)](https://github.com/aoooa101/aoooa-adb-android/pulls)

[简体中文](README.md) | [English](README_EN.md) | **Русский** | [العربية](README_AR.md) | [Español](README_ES.md) | [Français](README_FR.md)

Инструмент отладки и консоли ADB / Fastboot, разработанный на нативной архитектуре Android. Отладка устройств, работа с терминалом и управление устройствами выполняются прямо на Android-устройстве без компьютера.

</div>

---

## Возможности

- **Проводная отладка через USB OTG**: прямое подключение к управляемому устройству через USB Host, поддержка горячего подключения и авторизации соединения.
- **Беспроводное сопряжение и отладка**: полная поддержка беспроводного сопряжения Android 11+ (SPAKE2 / TLS 1.3) и удалённого подключения по `IP:порт`; сопряжение с этим же устройством (быстрый ввод кода из строки уведомлений) и с другими устройствами (умное сопряжение / QR-код / вручную).
- **Интерактивный терминал Shell**: интерактивный PTY-псевдотерминал на основе AOSP ShellProtocol v2 с набором быстрых управляющих клавиш.
- **Режим удалённого управления (Scrcpy)**: приём экрана с низкой задержкой, обратная инъекция касаний и навигационных клавиш, синхронизация аудиопотока AAC.
- **Журнал в реальном времени**: потоковый захват Logcat, фильтрация по белому/чёрному списку приложений, поиск по ключевым словам и экспорт журнала.
- **Отладка и прошивка через Fastboot**: прямое подключение устройства в режиме Fastboot, запрос переменных, перезагрузка разделов и запись образов.
- **Массовая выдача привилегий приложениям**: поиск и массовая выдача ADB-прав распространённым привилегированным и фреймворковым приложениям (Shizuku / Dhizuku / Scene / PermissionDog и др.).
- **Управление файлами и приложениями**: отправка файлов через ADB Push, потоковая установка APK и редактирование прав файлов (с повышением прав через SU).
- **Быстрые команды и резервное копирование**: встроенные пресеты отладочных команд, пользовательские категории, массовое управление и импорт/экспорт конфигурации в JSON.
- **ADB-прокси**: встроенная лёгкая служба ADB-прокси (по умолчанию порт 5037, можно изменить), которая предоставляет подключённое ADB-устройство через интерфейс в стиле ADB Server другим локальным приложениям или устройствам в локальной сети; есть переключатель доступа из LAN и предупреждение о рисках (охватывает лишь часть служб ADB и не является полноценным официальным ADB Server).
- **Служба ADB MCP (Model Context Protocol)**: встроенный нативный сервер с двумя режимами HTTP / SSE, позволяющий популярным ИИ-моделям (Claude Desktop / Cursor и др.) напрямую управлять и отлаживать Android-устройства по стандартному протоколу MCP; поддерживает согласование версий протокола и изоляцию сессий нескольких клиентов, аутентификацию по Bearer Token, движок правил блокировки опасных команд и постраничный кэш длинного вывода.

## Веб-версия

Доступно прямо в браузере:

- **Онлайн**: [webadb.586251.xyz](https://webadb.586251.xyz) (рекомендуется)
- **Запасной вход**: [https://aoooa101.github.io/aoooa-webadb/](https://aoooa101.github.io/aoooa-webadb/)
- **Репозиторий веб-версии**: [aoooa101/aoooa-webadb](https://github.com/aoooa101/aoooa-webadb)

## Загрузка и установка

Готовые APK-пакеты доступны на [GitHub Releases](https://github.com/aoooa101/aoooa-adb-android/releases).

## Справка

Подробное руководство — [Руководство пользователя](docs/help_ru.md): проводная отладка по USB, беспроводная отладка и сопряжение, настройка службы MCP и порядок сообщения о проблемах.

## Структура проекта

```text
app/src/main/
├── java/com/aoooa/adb/
│   ├── MainActivity.kt     # Точка входа и жизненный цикл приложения
│   ├── AdbManager.kt       # Глобальное подключение и состояние терминала
│   ├── Prefs.kt            # Хранение настроек и управление командами
│   ├── adb/                # Ядро протокола ADB (AdbConnection, AdbCrypto)
│   ├── bridge/             # Абстракция транспорта (TcpChannel, UsbChannel)
│   ├── fastboot/           # Клиент протокола Fastboot
│   ├── log/                # Движок журналов в реальном времени и фильтрация приложений
│   ├── shizuku/            # Поддержка API Shizuku
│   ├── pairing/            # Беспроводное сопряжение Android 11+ (AdbPairing, Spake2)
│   ├── control/            # Удалённое управление и декодирование трансляции экрана (протокол Scrcpy)
│   ├── files/              # Клиент просмотра и управления удалёнными файлами
│   ├── mcp/                # Сервер ADB MCP, движок правил безопасности и кэш вывода
│   ├── native/             # Обёртка нативного интерфейса JNI (AdbNative)
│   ├── model/              # Модели данных (CommandItem, TerminalLine)
│   ├── app/                # Компоненты уровня приложения (ApkExporter)
│   ├── util/               # Утилиты (проверка обновлений, ротация журналов, форматирование памяти и размеров)
│   └── ui/                 # Интерфейс Jetpack Compose
├── cpp/                    # Нативный модуль на C (aoooa_adb_native.c)
└── res/                    # Ресурсы
    ├── drawable/           # Векторная графика и слои адаптивных иконок
    ├── mipmap/             # Запасные иконки для Android 7.0/7.1 (API 24-25)
    ├── mipmap-anydpi-v26/  # Официальные адаптивные иконки (Android 8.0+)
    ├── values/             # Цвета, темы и строковые ресурсы
    └── xml/                # Фильтры USB-устройств и пути FileProvider
```

## Разрешения

| Разрешение | Назначение |
|---|---|
| `INTERNET` | Сетевая связь для беспроводной отладки, TLS-шифрование и прослушивание локального/LAN сервера MCP |
| `ACCESS_NETWORK_STATE` | Проверка состояния сети и доступности беспроводной отладки |
| `NEARBY_WIFI_DEVICES` | Связь с устройствами в локальной сети и обнаружение mDNS (Android 13+) |
| `POST_NOTIFICATIONS` | Уведомления Android 13+: быстрый ввод кода сопряжения и постоянный статус службы MCP |
| `FOREGROUND_SERVICE` | Фоновая работа беспроводного сопряжения, связи с устройством и службы MCP |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Объявление типа службы подключённых устройств (Android 14+) |
| `CHANGE_WIFI_MULTICAST_STATE` | Приём широковещательных пакетов Wi-Fi для обнаружения сопряжения mDNS |
| `READ_EXTERNAL_STORAGE` | Чтение локальных файлов для отправки и установки APK (Android 12 и ниже) |
| `QUERY_ALL_PACKAGES` | Позволяет читать список установленных приложений на устройстве для установки на управляемое устройство в один клик (обычное разрешение, без запросов) |
| `REQUEST_INSTALL_PACKAGES` | Запуск системного установщика для обновления APK из приложения |
| `moe.shizuku.manager.permission.API_V23` | Авторизация привилегированного API Shizuku (необязательно) |

## Поддержать проект

Если проект оказался полезен, поставьте Star в [репозитории GitHub](https://github.com/aoooa101/aoooa-adb-android).

## История звёзд

<a href="https://star-history.com/#aoooa101/aoooa-adb-android&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
  </picture>
</a>

## Участие в разработке

Порядок настройки окружения, локальной сборки и правила Pull Request описаны в [руководстве для контрибьюторов (Contributing Guide)](CONTRIBUTING.md).

## Лицензия

Проект распространяется под лицензией [GPL-3.0](LICENSE).
