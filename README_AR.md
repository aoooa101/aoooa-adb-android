<div align="center">

# aoooa-adb

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![Release](https://img.shields.io/github/v/release/aoooa101/aoooa-adb-android?color=10b981)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![Downloads](https://img.shields.io/github/downloads/aoooa101/aoooa-adb-android/total?color=blueviolet)](https://github.com/aoooa101/aoooa-adb-android/releases)
[![GitHub Stars](https://img.shields.io/github/stars/aoooa101/aoooa-adb-android?color=gold)](https://github.com/aoooa101/aoooa-adb-android/stargazers)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7f52ff)](https://kotlinlang.org/)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-0284c7)](https://developer.android.com)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg)](https://github.com/aoooa101/aoooa-adb-android/pulls)

[简体中文](README.md) | [English](README_EN.md) | [Русский](README_RU.md) | **العربية** | [Español](README_ES.md) | [Français](README_FR.md)

أداة تصحيح وتشغيل طرفية ADB / Fastboot مبنية على بنية Android الأصلية. تتيح تصحيح الأجهزة والتفاعل عبر الطرفية وإدارة الأجهزة مباشرةً من جهاز Android دون الحاجة إلى حاسوب.

</div>

---

## الميزات

- **التصحيح السلكي عبر USB OTG**: اتصال مباشر بالجهاز الهدف من خلال USB Host، مع دعم التوصيل الفوري وتفويض الاتصال.
- **الاقتران والتصحيح اللاسلكي**: دعم كامل لعملية اقتران Android 11+ اللاسلكية (SPAKE2 / TLS 1.3) والاتصال البعيد عبر `IP:المنفذ`؛ يدعم اقتران الجهاز الحالي (إدخال سريع لرمز الاقتران من شريط الإشعارات) واقتران الأجهزة الأخرى (اقتران ذكي / رمز QR / يدوي).
- **طرفية Shell تفاعلية**: طرفية PTY تفاعلية مبنية على AOSP ShellProtocol v2 مع مفاتيح تحكم سريعة شائعة.
- **وضع التحكم عن بُعد (Scrcpy)**: استقبال شاشة الجهاز بزمن استجابة منخفض، وحقن اللمس والتنقل بشكل عكسي، مع مزامنة صوت AAC.
- **نظام سجلات فوري**: التقاط بث Logcat، وتصفية التطبيقات بالقائمة البيضاء/السوداء، والبحث بالكلمات المفتاحية، وتصدير السجلات.
- **التصحيح والتفليش عبر Fastboot**: اتصال مباشر بالجهاز في وضع Fastboot، واستعلام المتغيرات، وإعادة تشغيل الأقسام، وكتابة الصور.
- **منح صلاحيات التطبيقات على دفعات**: فحص ومنح صلاحيات ADB دفعةً واحدة لتطبيقات الامتيازات وأطر العمل الشائعة (Shizuku / Dhizuku / Scene / PermissionDog وغيرها).
- **إدارة الملفات والتطبيقات**: دعم إرسال الملفات عبر ADB Push، وتثبيت APK بالبث، وتعديل صلاحيات الملفات (مع رفع الصلاحيات عبر SU).
- **أوامر سريعة ونسخ احتياطي للإعدادات**: إعدادات أوامر تصحيح مدمجة، وتصنيفات مخصصة، وإدارة جماعية، واستيراد/تصدير الإعدادات بصيغة JSON.
- **وكيل ADB**: خدمة وكيل ADB خفيفة مدمجة (المنفذ الافتراضي 5037 وقابل للتخصيص) تعرض جهاز ADB المتصل بواجهة بأسلوب ADB Server لتطبيقات الجهاز الأخرى أو الأجهزة على الشبكة المحلية؛ تتضمن مفتاح وصول للشبكة المحلية وتنبيهًا بالمخاطر (تغطي جزءًا فقط من خدمات ADB وليست ADB Server رسميًا كاملًا).
- **خدمة ADB MCP (Model Context Protocol)**: خادم أصلي مدمج بوضعي HTTP / SSE يتيح لنماذج الذكاء الاصطناعي الشائعة (Claude Desktop / Cursor وغيرها) التحكم في أجهزة Android وتصحيحها مباشرةً عبر بروتوكول MCP القياسي؛ مع التفاوض على إصدار البروتوكول وعزل جلسات العملاء المتعددين، ومصادقة Bearer Token، ومحرك قواعد لحظر الأوامر الخطرة، وذاكرة مؤقتة مقسّمة للمخرجات الطويلة.

## النسخة الويب

متاحة مباشرةً من المتصفح:

- **الاستخدام عبر الإنترنت**: [webadb.586251.xyz](https://webadb.586251.xyz) (موصى به)
- **مدخل احتياطي**: [https://aoooa101.github.io/aoooa-webadb/](https://aoooa101.github.io/aoooa-webadb/)
- **مستودع النسخة الويب**: [aoooa101/aoooa-webadb](https://github.com/aoooa101/aoooa-webadb)

## التنزيل والتثبيت

احصل على أحدث حزم APK المُجمّعة مسبقًا من [GitHub Releases](https://github.com/aoooa101/aoooa-adb-android/releases).

## دليل الاستخدام

راجع [دليل الاستخدام](docs/help_ar.md) للتعرّف على التصحيح السلكي عبر USB، والتصحيح والاقتران اللاسلكي، وإعداد خدمة MCP، وطريقة الإبلاغ عن المشكلات.

## بنية المشروع

```text
app/src/main/
├── java/com/aoooa/adb/
│   ├── MainActivity.kt     # نقطة دخول التطبيق ودورة حياته
│   ├── AdbManager.kt       # الاتصال العام وحالة الطرفية
│   ├── Prefs.kt            # حفظ الإعدادات وإدارة الأوامر
│   ├── adb/                # نواة بروتوكول ADB (AdbConnection, AdbCrypto)
│   ├── bridge/             # تجريد قناة النقل (TcpChannel, UsbChannel)
│   ├── fastboot/           # عميل بروتوكول Fastboot
│   ├── log/                # محرك السجلات الفورية وتصفية التطبيقات
│   ├── shizuku/            # دعم واجهة Shizuku API
│   ├── pairing/            # محرك الاقتران اللاسلكي Android 11+ (AdbPairing, Spake2)
│   ├── control/            # التحكم عن بُعد وفك ترميز بث الشاشة (بروتوكول Scrcpy)
│   ├── files/              # عميل تصفح وإدارة الملفات البعيدة
│   ├── mcp/                # خادم ADB MCP ومحرك قواعد الأمان وذاكرة المخرجات
│   ├── native/             # غلاف واجهة JNI الأصلية (AdbNative)
│   ├── model/              # نماذج البيانات (CommandItem, TerminalLine)
│   ├── app/                # مكونات على مستوى التطبيق (ApkExporter)
│   ├── util/               # أدوات مساعدة (فحص التحديثات، تدوير السجلات، تنسيق الذاكرة والأحجام)
│   └── ui/                 # واجهة Jetpack Compose
├── cpp/                    # وحدة أصلية بلغة C (aoooa_adb_native.c)
└── res/                    # ملفات الموارد
    ├── drawable/           # رسومات متجهة وطبقات الأيقونات التكيفية
    ├── mipmap/             # أيقونات احتياطية لـ Android 7.0/7.1 (API 24-25)
    ├── mipmap-anydpi-v26/  # الأيقونات التكيفية الرسمية (Android 8.0+)
    ├── values/             # الألوان والسمات وموارد النصوص
    └── xml/                # مرشحات أجهزة USB ومسارات FileProvider
```

## الأذونات

| الإذن | الوصف |
|---|---|
| `INTERNET` | اتصال الشبكة للتصحيح اللاسلكي ونقل TLS المشفّر واستماع خادم MCP المحلي/الشبكة المحلية |
| `ACCESS_NETWORK_STATE` | التحقق من حالة الشبكة وتوفر التصحيح اللاسلكي |
| `NEARBY_WIFI_DEVICES` | الاتصال بأجهزة الشبكة المحلية واكتشاف mDNS (Android 13+) |
| `POST_NOTIFICATIONS` | إشعارات Android 13+: الإدخال السريع لرمز الاقتران وحالة خدمة MCP الدائمة |
| `FOREGROUND_SERVICE` | استمرار عمل الاقتران اللاسلكي والاتصال بالجهاز وخدمة MCP في الخلفية |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | تعريف نوع خدمة الأجهزة المتصلة (Android 14+) |
| `CHANGE_WIFI_MULTICAST_STATE` | استقبال حزم البث المتعدد Wi-Fi لاكتشاف اقتران mDNS |
| `READ_EXTERNAL_STORAGE` | قراءة الملفات المحلية للإرسال وتثبيت APK (Android 12 وما دونه) |
| `QUERY_ALL_PACKAGES` | السماح بقراءة قائمة التطبيقات المثبتة على الجهاز لتثبيتها على الجهاز الهدف بلمسة واحدة (إذن عادي بلا نوافذ) |
| `REQUEST_INSTALL_PACKAGES` | تشغيل مثبّت النظام لتثبيت تحديث APK من داخل التطبيق |
| `moe.shizuku.manager.permission.API_V23` | تفويض واجهة Shizuku ذات الامتيازات (اختياري) |

## دعم المشروع

إذا كان هذا المشروع مفيدًا لك، فضلًا امنحه Star على [مستودع GitHub](https://github.com/aoooa101/aoooa-adb-android).

## سجل النجوم

<a href="https://star-history.com/#aoooa101/aoooa-adb-android&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=aoooa101/aoooa-adb-android&type=Date" />
  </picture>
</a>

## المساهمة

راجع [دليل المساهمة (Contributing Guide)](CONTRIBUTING.md) للتعرف على إعداد بيئة التطوير والبناء المحلي وقواعد Pull Request.

## الترخيص

يُوزَّع هذا المشروع بموجب ترخيص [GPL-3.0](LICENSE).
