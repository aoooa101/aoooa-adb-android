# aoooa-adb Usage Guide

[简体中文](help.md) | **English** | [Русский](help_ru.md) | [العربية](help_ar.md) | [Español](help_es.md) | [Français](help_fr.md)

Last updated: January 1, 2027.

## Preface

If you are new to aoooa-adb, start with Getting Started to connect a device. Then jump to screen mirroring, file management, or logs as needed. You do not need to read the entire guide before getting started.

- **Controller**: The device running aoooa-adb and initiating connections and actions.
- **Target**: The device that accepts the ADB connection and carries out those actions. When you pair and connect to the same device, it acts as both controller and target.

This guide focuses on the controls and features of aoooa-adb. Android settings vary by version and manufacturer; follow the prompts on your device. The upstream references at the end cover system settings or third-party tools, not the app's controls.

### Permissions and Privacy

**To use all features, grant all permissions and system authorizations requested by the app. Missing permissions may prevent the related features from working. Available permission settings vary by Android version; follow the prompts shown on your device.**

Permissions and authorizations are used for the following purposes:

- **Notifications**: Enter pairing codes from the notification shade and view service status and download progress. Enable app notifications before pairing this device.
- **Network and nearby devices**: Connect through wireless debugging and discover devices on the local network. Network access is also used to check for updates and download APKs. Some permissions are granted automatically by Android without a separate prompt.
- **File access**: Read files and APKs you select for transfer or installation. Depending on your system, access may be granted through a storage permission or the system file picker.
- **Installed app list**: Let you select apps installed on this device and install them on the target device.
- **USB access**: Allow the app to access a connected USB device. You must also approve USB debugging on the target device.
- **Install unknown apps**: Install app updates through the system package installer.
- **Shizuku authorization**: Use features that rely on Shizuku, such as capturing logs through Shizuku. Start Shizuku and grant access before using these features. This authorization is not required if you do not use them.

**This app does not steal your private data. Permissions are used only to provide features such as device connections, debugging, file transfers, app management, and logging—not to collect private data without your authorization.**

Update checks and APK downloads contact update servers or download services; not every feature works entirely offline. Logs and command output may contain sensitive information. Review them before sharing and redact sensitive details before submitting feedback. Be careful when authorizing MCP clients: allowing a client to execute commands may give it access to data on the target device.

## Contents

- [1. Getting Started](#1-getting-started)
- [2. MCP Setup](#2-mcp-setup)
- [3. Feedback](#3-feedback)
- [4. Control Mode and Screen Mirroring](#4-control-mode-and-screen-mirroring)
- [5. File and App Management](#5-file-and-app-management)
- [6. Live Logs](#6-live-logs)
- [7. Backup, Restore, and Updates](#7-backup-restore-and-updates)
- [8. Feature Notes](#8-feature-notes)
- [References](#references)
- [Afterword](#afterword)

## 1 Getting Started

### 1.1 USB Debugging (Wired Connection)

On the phone running this app, enable OTG connection if your system provides that switch. On the target device, enable "USB debugging" in Developer options. Setting names and locations vary by phone; please look up the steps for your model if needed. Device-specific instructions are not covered here.

On the aoooa-adb home screen, tap the three-line menu in the top-left and select wired debugging. Connect the devices using a USB data cable and an OTG adapter if needed. Allow the app to access the USB device, then unlock the target device and approve its USB debugging prompt. If the connection does not start automatically, tap the connection button on the wired debugging page. When the status in the top-right changes from "Disconnected" to "Connected", the connection is ready.

### 1.2 Wireless Debugging

#### Enable Wireless Debugging (Android 11 and Later)

Follow these steps on the target device. If you are pairing this phone with itself, use this phone's settings.

1. Open "Settings > About phone" and find "Build number". On some phones, it is under "Software information" or "Version information". Tap it seven times and enter your screen lock PIN or password if prompted, until developer mode is enabled. Skip this step if it is already enabled.
2. Return to Settings and find "Developer options", usually under "System" or "Additional settings". You can also search for it in Settings.
3. Connect the phone to Wi-Fi, open "Developer options > Wireless debugging", and enable it. If asked to allow debugging on the current network, approve only if you trust the network.
4. Open the Wireless debugging details page to find the connection IP address and port. Select "Pair device with pairing code" to see the pairing IP address, pairing port, and pairing code.

Setting names and locations vary by phone. These steps are for reference only; follow what your device actually shows. If an option is missing or the steps do not work, please search for instructions for your phone brand, model, and system version. Device-specific methods are not covered here. This pairing method does not apply to Android 10 or earlier.

#### Connect to a Device

Open the app. The wireless debugging page is shown by default; switch to it if needed.

- **Android 10 and earlier**: Enabling USB debugging alone does not enable wireless connections. This app can enable port `5555` on the target through an existing ADB connection. If you are not connected yet, follow [USB Debugging](#11-usb-debugging-wired-connection) to connect by USB and approve debugging on the target. On the controller, open "Tools", find "Wireless Debugging Status(5555)" in "Connected Device Info", and tap "On". The current ADB connection will close when switching modes. Return to Wireless Debugging on Home and enter the target's `IP:5555` in the general connection field. If the target already listens on another port, use that port instead. This is a TCP/IP connection, not the Android 11+ pairing procedure below.
- **Android 11 and later**: Pair the device before connecting for the first time, as described below. For a previously paired device, enter the connection IP address and port from its Wireless debugging details page into the app's general connection field, in `IP:port` format, then tap Connect.

**The pairing port and connection port are different. Use the port in the pairing-code dialog for pairing, and the port on the Wireless debugging details page for connecting. The IP address or port may change after restarting wireless debugging or switching networks. Check the current values rather than reusing an old address.**

### 1.3 Wireless Pairing

Android 11 and later devices that support system wireless debugging can pair and connect without a computer or cable. Enable wireless debugging first using the steps above.

Under "Android 11+ Pairing", choose whether to pair this device or another device, then follow the prompts.

#### Pair This Device

Enable notifications for the app, select "Pair This Device", and follow the app's prompts. Open "Wireless debugging > Pair device with pairing code" in your phone's settings. Keep the pairing dialog open, pull down the notification shade, and enter and send the current code through the app's pairing notification.

Notification-based code entry requires app notifications to be enabled. Use the code shown in the current dialog; if it expires, get a new one.

#### Pair Another Device

Connect the controller and the target to the same local network. Three pairing modes are available; the first two are recommended:

- **Smart Pairing**: On the target device, open "Wireless debugging > Pair device with pairing code" and keep the dialog open. The app discovers the pairing address and port automatically. Select the target device and enter its pairing code.
- **QR pairing**: On the target device, select "Pair device with QR code". Use that device to scan the QR code displayed by this app, then follow the prompts.
- **Manual Pairing**: Open the pairing-code dialog on the target device, then enter the IP address, pairing port, and pairing code from that dialog into this app.

If "Smart Pairing" or "QR Code Pairing" stops finding new devices, see [Discovery Stops After 60 Seconds](#81-pair-another-device-discovery-stops-after-60-seconds).

Pairing does not necessarily mean the device is connected. If the status in the top-right still says "Disconnected", return to the target device's Wireless debugging details page and enter its connection IP address and port in the app's general connection field.

### Important Notes

All wireless debugging operations above, on both Android 11 and later and Android 10 and earlier, require the devices to be on the same local network. Even on the same Wi-Fi network, a guest network or router isolation setting may prevent devices from reaching each other. If discovery fails, try manual pairing and check your network settings.

Enable debugging only on trusted networks. Do not share pairing codes with strangers or authorize devices you do not recognize. Turn off wireless debugging when it is no longer needed.

## 2 MCP Setup

Open "Settings > MCP Settings" in the app to configure MCP. The MCP (Model Context Protocol) service lets AI clients such as Claude Desktop and Cursor call the app's built-in tools over a standard protocol to dispatch and debug the connected device. The server prefers MCP protocol version 2025-11-25 and is compatible with clients using 2025-06-18 and 2024-11-05; the server and its tools declare embedded icons, which supporting clients display as the app icon.

### 2.1 Service Switch & Communication Modes

- **Enable MCP Server**: Master switch. While running, ongoing status is shown in the notification shade.
- **Allow LAN Access**: When enabled, devices on the same network can reach the local MCP service. A risk warning dialog appears before enabling, and token authentication is strongly recommended. If you still leave it off, only use it on a network you trust.
- **Communication Modes**: Standard HTTP Mode (SHTTP) and SSE Streaming Mode can be enabled in any combination, but at least one must remain on; the SSE mode has a configurable maximum number of clients (default 2). Changing the modes prompts a service restart to take effect.
- **Listening Address & Client Config**: Tap the listening address to copy it; the "Client Config (Official JSON)" can be pasted directly into clients such as Claude Desktop and Cursor.
- **Server Config**: Set the listening port (1024–65535) and the service access token (regenerable). With authentication verification enabled, clients must present the token.

### 2.2 Security Blocking Rules

The "Security Rules" section blocks high-risk commands requested by clients and supports adding, editing, and batch deletion:

- **Exact match**: Intercepts when the trimmed command string matches exactly.
- **Verb match**: Intercepts when the primary command verb matches after chained command expansion.
- Each rule may carry a description, returned to the AI as the explanation when an interception triggers.

### 2.3 Available Tools

- **Execute shell command (`execute_shell_command`)**: Runs non-interactive shell commands on the connected Android device for system management, status queries, and log filtering; overlong output is cached in pages and can be read further by passing a page number.
- **List security rules (`list_security_rules`)**: Returns the active security blocking rules (mode, pattern, and description) so the AI can proactively avoid prohibited high-risk commands.

### Important Notes

- Do not rely solely on the rules; they may be bypassed.
- Always enable token authentication when enabling LAN access.
- Authorize clients with caution: a client allowed to execute commands may access data on the target device.

## 3 Feedback

If something goes wrong, retry the feature first. If you see an error message you do not understand, try searching for it online. If that does not resolve the problem, save the logs, then restart the app and try again; if the problem persists, you can also restart your phone after saving the logs. Do not clear the logs or app data first, as this may remove information needed to investigate.

- **Home screen logs**: Tap "Copy Log" in the home screen's log panel, then paste the text into a file or note and save it. Do not rely on the clipboard alone to keep your logs.
- **App diagnostics**: On the controller, open "Settings > App diagnostics" and tap "Export all logs" to save a ZIP. To export a single log, tap "View all logs", open the log, and tap "Export". To export several, choose "Edit" from the menu in the top-right, select the logs, and export them as a ZIP. You can also open "Usage guide" and "Feedback" from App diagnostics.
- **Find the app log files manually**: They are usually stored in `/sdcard/Android/data/com.aoooa.adb/files/logs/`. Some systems restrict access to `Android/data`, and the app uses an internal directory if external storage is unavailable. Try exporting through "App diagnostics" first. These are the app's runtime logs, not live Logcat.

If restarting does not resolve the problem, open an issue on the [GitHub issues page](https://github.com/aoooa101/aoooa-adb-android/issues). Include the saved logs, the time of the problem, steps to reproduce it, your phone model, Android version, and app version. A GitHub account is required to submit an issue.

Logs may contain sensitive information. Redact it before submitting, and do not attach passwords, tokens, pairing codes, or ADB private keys.

## 4 Control Mode and Screen Mirroring

Establish an ADB connection on the controller's Home tab. Open "Console" in the bottom navigation, tap the three-line icon at the top-left, and choose "Control Mode". Fastboot connections do not support screen mirroring.

1. Choose a "Video quality" tier. Enable "Half-screen display" for a half-screen view, or leave it off for full screen.
2. Enable "Allow control" to send touch and key input to the target, or leave it off to view only. Turn on "Audio" separately if you want to hear the target. It works independently of "Allow control".
3. Tap "Connect" to begin mirroring. Tap "Disconnect" when finished.

**If the picture stutters, the phone heats up, or the wireless connection is unstable, try lowering the video quality. If you can see the picture but hear nothing, first check that "Audio" is enabled. If the app falls back to muted video, the audio stream could not start or is unsupported. You can still view the picture.**

## 5 File and App Management

### 5.1 File Manager

After connecting to the target, open "Console" on the controller, tap the three-line icon at the top-left, and choose "File Manager". The directories shown belong to the target.

- **Browse and organize files**: Use the "Device Path" field at the top to view or enter a path on the target, and the adjacent controls to search the current directory or refresh. Tap "Add" to create a folder. In a target file's action menu, choose "Rename", "Copy", "Move", "Properties", or "Delete" for the corresponding action. Pasting never overwrites a target with the same name.
- **Upload a file**: Open the destination directory on the target, tap "Upload File", and select the file from the controller.
- **Download a file**: Choose "Download" from the target file's action menu, then choose where to save it on the controller.
- **Install an app or run a script**: For an APK file, choose "Install APK" in the action menu. For a script file, choose "Run Script"; the script runs with ADB privileges, so make sure you trust its source.
- **Edit file permissions**: For a regular file, choose "Permissions" in the action menu to view the current permissions and change them with "Change owner", "Change group", or "Permissions". The "Elevate (SU)" checkbox applies only to the current dialog and must be checked again after reopening. When unchecked, commands run as the ADB shell user (usually the shell user). When checked, they run as root through the device's su binary, which is useful for files the shell user cannot access; your phone may ask you to grant root access the first time.

**Keep the connection open during transfers. Deleting a file or folder removes it from the target and cannot be undone. Check the path before proceeding. Folder permissions cannot be changed.**

### 5.2 App Manager

Choose "App Manager" from the same menu to see the apps on the target. You can install an APK from the controller or select an app already installed on the controller. Check the device shown next to "Install target" before proceeding.

- **ADB Streamed Install**: Sends the APK directly to the target's system installation session without staging a temporary APK file first.
- **ADB Push Install**: Stages the APK in `/data/local/tmp` on the target before installing it. You can enable "Automatically delete temporary APK upon installation".
- **App actions**: Tap an app on the target to open its action menu, where you can "Launch", "Force Stop", "Clear Cache", "Clear Data", "Disable", "Uninstall", "Extract APK", or view "App Details". System apps uninstalled for the current user can be restored from "Uninstalled System Apps".
- **Filter and search**: Search by app name or package name at the top, or filter by "All Apps", "System Apps", "User Apps", "Running Apps", "Disabled Apps", or "Uninstalled System Apps".

**Actions such as Clear Data, Uninstall, and Disable cannot be undone. Check the app before proceeding.**

## 6 Live Logs

Open "Console" on the controller, tap the three-line icon at the top-left, and choose "Logs". Tap the play button at the bottom-right to start capture, and tap pause to stop. You can filter by log level, search for keywords, or set an app whitelist or blacklist in the log settings.

- **Capture system logs from the target**: Establish an ADB connection first. The app tries to capture Logcat through the current ADB connection before using any other source.
- **Capture system logs from the controller**: Follow [Pair This Device](#pair-this-device), establish an ADB connection to the controller itself, then start capture in "Logs". **Shizuku is not required.** If you prefer to use Shizuku, disconnect the current ADB connection, start Shizuku on the controller, and authorize this app before capturing. The app tries the current ADB connection first and uses authorized Shizuku only if it cannot start capture through ADB. See the [official Shizuku user manual](https://shizuku.rikka.app/guide/setup/) for setup.
- **Troubleshoot aoooa-adb itself**: Save the home screen's "Terminal Log" or the detailed runtime logs described in [Feedback](#3-feedback). These are not the system logs captured in "Logs" mode.

## 7 Backup, Restore, and Updates

### 7.1 Backup and Restore

On the controller, open "Settings > Backup & Restore". App settings and ADB keys are exported separately.

- **Export Settings / Import Settings**: Use these to move preferences such as theme and language, custom categories, command presets, and some MCP settings. Importing may overwrite existing settings, so back up your current configuration first.
- **Export ADB Key / Import ADB Key**: Use these to move ADB credentials between controllers. Importing replaces the current credentials, so previously connected targets may require authorization or pairing again.

**Settings backups may include an MCP token, and ADB key files contain a private key. Keep both types of files secure and do not share them as logs.**

### 7.2 Check for Updates

On the controller, open "Settings > About" and tap "Check for Updates". If an update is available, follow the app's prompts to download it and install it using the system package installer. If Android blocks installation from this source, follow the system prompt to grant permission. This updates aoooa-adb on the controller; it does not install an APK on the target.

## 8 Feature Notes

### 8.1 Pair Another Device: Discovery Stops After 60 Seconds

**Pairing and connecting are separate steps.** Pairing establishes trust using the address, pairing port, and code from the target's pairing dialog, or by scanning a QR code. The ADB connection uses the address and connection port shown on the target's main Wireless debugging screen.

The "Pair Another Device" dialog looks for the **connection port** in the background so it can connect automatically after pairing. "Smart Pairing" and "QR Code Pairing" also listen for the **pairing port** separately. After 60 seconds, the dialog stops both background listeners. **This is a limit on port discovery, not on the lifetime of the pairing code. It does not close the dialog, turn off wireless debugging, or disconnect an active ADB session.**

After pairing succeeds, the app uses the connection port it already found or briefly looks for it again. If it still says "Disconnected", enter the `IP:connection-port` from the target's main Wireless debugging screen in the controller's general connection field. Do not use the port from the pairing dialog or pair again just because the automatic connection did not start.

- **The target has not appeared yet**: Close and reopen "Pair Another Device", then open the pairing-code dialog again on the target or scan the QR code again. "Refresh" in "QR Code Pairing" only generates a new QR code; it does not restart discovery.
- **The target has already appeared**: If the target still shows a valid pairing code, you can enter it and continue. You do not need to start over just because discovery has stopped.
- **The target still does not appear**: Switch to "Manual Pairing" and enter the IP address, pairing port, and pairing code currently shown on the target. Manual pairing does not rely on discovery.

### 8.2 Tools

Open "Tools" in the bottom navigation on the controller to run the following actions on the connected device. Tap the three-line icon at the top-left to switch between "Tools" and "Presets":

- **Connected Device Info**: Shows connection status, model, OS, battery, SELinux, and more. On Android 10 and earlier, tap "On" or "Off" in the "Wireless Debugging Status(5555)" row to toggle port 5555 listening on the target.
- **Cached Apps Freezer**: Turns the target's Cached Apps Freezer on or off; the current state is shown as "Enabled" or "Disabled".
- **Modify Screen DPI**: Shows the physical default density and the current density. Enter a "Target DPI Value" in the dialog and confirm to apply it, or tap "Reset Default".
- **Screenshot**: Captures the target's current screen for preview; you can "Save to Gallery", "Retake", or "Delete Remote File".
- **ADB Auth**: Scans privileged or framework apps installed on the target, lets you select them, and grants permissions or starts services in batch. Results appear in "ADB Authorization Result".
- **Push File to Device**: Select a local file and a "Target Directory", then tap "Start Transfer".
- **Flash Partition Image**: In Fastboot mode, select an .img file, enter the "Target Partition", and tap "Flash Now". Flashing partitions is risky; confirm the image matches the partition before proceeding.

**Most tools require an ADB connection, and Fastboot tools require a Fastboot connection. Buttons that do not apply are disabled when no device is connected or the device is in Fastboot mode.**

### 8.3 Presets

On the "Tools" page, tap the three-line icon at the top-left and choose "Presets". The app includes built-in commands under "Frameworks", "System", "Power", and "Fastboot". Tap a command to run it on the target and view the output.

- Use the top search to filter commands. The top-right menu lets you "Add Custom Command", "New Category", or enter "Manage" to select all, "Move to Category", and "Delete Selected".
- In "Settings > General", tap "Restore Default Presets" to restore the built-in commands; a confirmation prompt appears first.
- Tapping a command while no device is connected prompts you to connect first.

### 8.4 Console and Shell Terminal

Open "Console" in the bottom navigation on the controller. It shows the "Shell Terminal" view by default. Tap the three-line icon at the top-left to switch among "Shell Terminal", "Logs", "Control Mode", "File Manager", and "App Manager"; these are the same views you reach from the menu.

In Shell Terminal, enter a command and send it to run. Above the input are quick keys for Ctrl, Tab (command completion), Enter, and common symbols. The menu at the top-right lets you "Copy Output" or "Clear". The terminal cannot run commands while no device is connected.

The terminal supports common ANSI control sequences: text colors and reverse video, clearing the screen, moving the cursor left or right, deleting and inserting characters, wide characters (such as Chinese) aligned to two columns, and tab stops every 8 columns. Programs that redraw the whole screen (such as top and vi) are not supported yet; output is still appended line by line and may look garbled.

### 8.5 Settings Overview

Open "Settings" in the bottom navigation. The main pages are:

- **Preferences**: Change "Theme" ("Follow System", "Dark", or "Light"), "Theme Color", "Language", and "LAN Device Tap Action" (whether tapping a discovered LAN device will "Connect Directly" or "Fill Input Only"). "Language" is a dropdown with "Follow system", "中文", "English", and "Русский". The interface currently provides Chinese, English, and Russian only; when the system language is not one of them (including with Follow system), English is shown.
- **General**: "ADB Proxy" enable switch, listening port, and "Allow LAN Access" (a risk warning appears before enabling LAN access); "Notification Permission" status and "Grant"; "Ignore Battery Optimization" status and "Open settings" (some systems also require allowing background activity in the phone manager); "Update Notification Settings" with "Normal", "7 Days", "14 Days", or "Never"; and "Restore Default Presets".
- **MCP Settings**, **Backup & Restore**, **Storage Management** (app size statistics and cache cleanup), **App diagnostics**, and **About**.

**ADB Proxy supports only a subset of ADB services, is not a full official ADB server, and provides no additional authentication. Enable "Allow LAN Access" only on a trusted network and turn it off when done.**

### 8.6 Frequently Asked Questions

These tips cover common situations and may not apply to every cause. If the problem persists, save the logs and open an issue as described in [Feedback](#3-feedback).

- **The connection drops after a while**: This may be related to system sleep or background limits. First try "Settings > General" > "Ignore Battery Optimization" and allow it as prompted; some phones also require allowing the app to run in the background in the phone manager. If it still drops, check the network and the wireless debugging status.
- **top, vi, and similar programs look garbled in the terminal**: These programs redraw the whole screen, which the terminal does not support yet; output is still appended line by line and may look garbled.
- **Choosing "Follow system" shows English**: The interface currently offers Chinese, English, and Russian only; when the system language is not one of them, English is shown. You can choose a language manually in "Settings > Preferences".
- **"MCP Server failed to start: port may be in use"**: The port may be in use by another app. Choose another port between 1024 and 65535 in "Settings > MCP Settings", then restart the service.
- **"ADB authentication failed"**: Confirm the USB debugging authorization on the target again, then reconnect; for wireless connections, try pairing again. If it still fails, restart wireless debugging on the target and retry.
- **"Wrong pairing code or SPAKE2 negotiation failed"**: The pairing code may have expired. Reopen "Pair device with pairing code" on the target for a new code, keep the dialog open, and enter the new code.
- **Update check reports "Network or rate limit"**: This may be a network issue or a request limit. Try again later.
- **Mirroring turns black after switching to another app and back**: Try disconnecting and connecting again; if it is still black, re-enter Control Mode and try again.

## References

These official resources cover system settings and third-party tools, not the controls in this app. Desktop commands shown there do not represent buttons or features in aoooa-adb.

- [Android documentation: ADB, USB debugging, and wireless debugging](https://developer.android.com/tools/adb)
- [Android documentation: Enable developer options](https://developer.android.com/studio/debug/dev-options)
- [Shizuku documentation: User manual and setup](https://shizuku.rikka.app/guide/setup/)

## Afterword

Before connecting, transferring a file, or installing an app, check whether the action applies to the controller or the target. If the guide does not match what you see, follow the steps in [Feedback](#3-feedback) and include your app version and where the instructions differ.

If this project helps you, please consider giving it a Star on [GitHub](https://github.com/aoooa101/aoooa-adb-android).
