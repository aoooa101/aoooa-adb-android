package com.aoooa.adb

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * 设置持久化（主题 / 语言 / 免责声明）。
 */
object Prefs {

    private const val NAME = "aoooa_adb_prefs"
    private const val OLD_NAME = "webadb_prefs"
    private lateinit var sp: SharedPreferences
    private lateinit var appContext: Context
    private val resourcesByLanguage = ConcurrentHashMap<String, Resources>()

    /** MCP 鉴权 Token 的内存缓存，避免每次请求都访问 SharedPreferences。 */
    @Volatile
    private var cachedMcpAuthToken: String? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        resourcesByLanguage.clear()
        sp = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        migrateFromOldPrefs(context)
        // Android recreates the activity when the system locale changes.
        cachedLang = null
    }

    /** 兼容迁移旧版本 SharedPreferences 配置并在完成后清理旧文件 */
    private fun migrateFromOldPrefs(context: Context) {
        try {
            val prefsDir = File(context.filesDir.parentFile, "shared_prefs")
            val oldPrefsFile = File(prefsDir, "$OLD_NAME.xml")
            if (!oldPrefsFile.exists() || oldPrefsFile.length() <= 0) return

            val oldSp = context.getSharedPreferences(OLD_NAME, Context.MODE_PRIVATE)
            val allOld = oldSp.all
            if (allOld.isNotEmpty() && sp.all.isEmpty()) {
                val editor = sp.edit()
                for ((k, v) in allOld) {
                    when (v) {
                        is Boolean -> editor.putBoolean(k, v)
                        is Float -> editor.putFloat(k, v)
                        is Int -> editor.putInt(k, v)
                        is Long -> editor.putLong(k, v)
                        is String -> editor.putString(k, v)
                        is Set<*> -> @Suppress("UNCHECKED_CAST") editor.putStringSet(k, v as Set<String>)
                    }
                }
                editor.commit()
            }

            oldSp.edit().clear().commit()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.deleteSharedPreferences(OLD_NAME)
            } else {
                oldPrefsFile.delete()
            }
        } catch (_: Throwable) {}
    }

    /** 主题模式：0=跟随系统 1=暗色 2=亮色 */
    var themeMode: Int
        get() = sp.getInt("theme_mode", 0)
        set(value) { sp.edit().putInt("theme_mode", value).apply() }

    /** 主题强调色（ARGB Long） */
    var themePrimaryColor: Long
        get() = sp.getLong("theme_primary_color", 0xFF2563EBL)
        set(value) { sp.edit().putLong("theme_primary_color", value).apply() }

    /** 是否已完成旧版本 Download 目录清理迁移（仅首次启动执行一次） */
    var isLegacyDownloadCleaned: Boolean
        get() = sp.getBoolean("is_legacy_download_cleaned", false)
        set(value) { sp.edit().putBoolean("is_legacy_download_cleaned", value).apply() }

    /** 语言代码内存缓存：避免每次 I18n.current 都读取 SharedPreferences 与系统 Locale。 */
    @Volatile
    private var cachedLang: String? = null

    internal fun resolveLanguage(saved: String?, system: Locale): String =
        when (val code = saved ?: system.language) {
            "zh", "ru" -> code
            else -> "en"
        }

    /** 手动选择优先；未设置时跟随系统，不支持的语言回退到英文。 */
    var lang: String
        get() {
            cachedLang?.let { return it }
            val resolved = resolveLanguage(sp.getString("lang", null), Locale.getDefault())
            cachedLang = resolved
            return resolved
        }
        set(value) {
            val resolved = resolveLanguage(value, Locale.getDefault())
            cachedLang = resolved
            sp.edit().putString("lang", resolved).apply()
        }

    /** 是否跟随系统语言（用户未手动保存过语言选择）。 */
    val isLanguageFollowSystem: Boolean
        get() = !sp.contains("lang")

    /** 清除手动语言选择并恢复跟随系统，返回解析后的语言代码。 */
    fun useSystemLanguage(): String {
        sp.edit().remove("lang").apply()
        cachedLang = null
        return lang
    }

    /** Follow the in-app language even if the device uses a different locale. */
    internal val localizedResources: Resources
        get() = resourcesByLanguage.computeIfAbsent(lang) { code ->
            val config = Configuration().apply { setLocale(Locale.forLanguageTag(code)) }
            appContext.createConfigurationContext(config).resources
        }

    /** 是否已同意免责声明（首次进入应用必须同意才能使用） */
    var hasAgreedDisclaimer: Boolean
        get() = sp.getBoolean("has_agreed_disclaimer", false)
        set(value) { sp.edit().putBoolean("has_agreed_disclaimer", value).apply() }

    /** 用户选择跳过/不再提示的更新版本号（如 "v2.6.0"） */
    var ignoredUpdateVersion: String
        get() = sp.getString("ignored_update_version", "") ?: ""
        set(value) { sp.edit().putString("ignored_update_version", value).apply() }

    /** 应用管理 · APK 导出目录 SAF Tree URI */
    var appDownloadDirUri: String
        get() = sp.getString("app_download_dir_uri", "") ?: ""
        set(value) { sp.edit().putString("app_download_dir_uri", value).apply() }

    /** 应用管理 · APK 导出目录友好显示路径 */
    var appDownloadDirDisplay: String
        get() = sp.getString("app_download_dir_display", "") ?: ""
        set(value) { sp.edit().putString("app_download_dir_display", value).apply() }

    /** 暂停更新提醒截止时间戳（毫秒）：0=正常提醒，-1=永久停止，>0=指定截止时间戳 */
    var pauseUpdateUntil: Long
        get() = sp.getLong("pause_update_until", 0L)
        set(value) { sp.edit().putLong("pause_update_until", value).apply() }

    /** 判断当前是否处于暂停更新提醒期 */
    fun isUpdatePaused(): Boolean {
        val until = pauseUpdateUntil
        if (until == -1L) return true
        if (until == 0L) return false
        return System.currentTimeMillis() < until
    }

    /** 待安装更新任务的 DownloadManager 任务 ID；0 表示无待处理任务 */
    var pendingUpdateDownloadId: Long
        get() = sp.getLong("pending_update_download_id", 0L)
        set(value) { sp.edit().putLong("pending_update_download_id", value).apply() }

    /** 待安装更新包的本地绝对路径 */
    var pendingUpdatePath: String
        get() = sp.getString("pending_update_path", "") ?: ""
        set(value) { sp.edit().putString("pending_update_path", value).apply() }

    /** 待安装更新包的期望 SHA-256（远端提供时记录，用于安装前完整性校验） */
    var pendingUpdateHash: String
        get() = sp.getString("pending_update_hash", "") ?: ""
        set(value) { sp.edit().putString("pending_update_hash", value).apply() }

    /** 待安装更新包的版本标签，用于界面展示 */
    var pendingUpdateTag: String
        get() = sp.getString("pending_update_tag", "") ?: ""
        set(value) { sp.edit().putString("pending_update_tag", value).apply() }

    /** 加载快捷指令列表（若本地为空则初始化官方默认预设） */
    fun loadCommands(): List<com.aoooa.adb.model.CommandItem> {
        val jsonStr = sp.getString("custom_commands_json", null)
        if (jsonStr.isNullOrBlank()) {
            return getDefaultCommands()
        }
        return try {
            val jsonArray = org.json.JSONArray(jsonStr)
            val list = mutableListOf<com.aoooa.adb.model.CommandItem>()
            val defaults by lazy { getDefaultCommands().associateBy { it.id } }
            var needUpgrade = false
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                var cmd = obj.optString("command", "")
                val id = obj.optString("id", "")

                // 自动同步迁移：如果为旧版单路径命令，自动升级为 ADB 授权列表对齐的多路径命令
                if (id == "cmd_shizuku" && cmd == "sh /sdcard/Android/data/moe.shizuku.privileged.api/starter.sh") {
                    cmd = "sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh || sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh || sh /sdcard/Android/data/moe.shizuku.privileged.api/files/start.sh || sh /data/user/0/moe.shizuku.privileged.api/files/start.sh"
                    needUpgrade = true
                } else if (id == "cmd_brevent" && cmd == "sh /data/data/me.piebridge.brevent/brevent.sh") {
                    cmd = "sh /data/data/me.piebridge.brevent/brevent.sh || sh /sdcard/Android/data/me.piebridge.brevent/brevent.sh"
                    needUpgrade = true
                } else if (id == "cmd_thanox" && cmd == "sh /data/system/thanos/start.sh") {
                    cmd = "sh /data/system/thanos/start.sh || sh /sdcard/Android/data/github.tornaco.android.thanos/starter.sh"
                    needUpgrade = true
                }

                val preset = if (obj.optBoolean("isBuiltin")) defaults[id] else null
                val nameZh = obj.optString("nameZh", "")
                val nameEn = obj.optString("nameEn", "")
                val savedRu = obj.optString("nameRu", "")
                val nameRu = when {
                    preset == null -> savedRu
                    // Legacy editors changed only the active language. Never describe
                    // a different command using an untouched catalog translation.
                    preset.command != cmd -> when {
                        savedRu.isNotBlank() && savedRu != preset.nameRu -> savedRu
                        nameEn.isNotBlank() && nameEn != preset.nameEn -> nameEn
                        nameZh.isNotBlank() && nameZh != preset.nameZh -> nameZh
                        else -> cmd
                    }
                    savedRu.isNotBlank() -> savedRu
                    preset.nameEn == nameEn -> preset.nameRu
                    else -> ""
                }
                list.add(
                    com.aoooa.adb.model.CommandItem(
                        id = if (id.isNotBlank()) id else java.util.UUID.randomUUID().toString(),
                        nameZh = nameZh,
                        nameEn = nameEn,
                        nameRu = nameRu,
                        command = cmd,
                        category = obj.optString("category", "custom"),
                        isBuiltin = obj.optBoolean("isBuiltin", false)
                    )
                )
            }
            if (list.isEmpty()) {
                getDefaultCommands()
            } else {
                if (needUpgrade) saveCommands(list)
                list
            }
        } catch (e: Exception) {
            com.aoooa.adb.AdbManager.debugLog("[Prefs] 快捷指令解析失败，已回退默认列表: ${e.javaClass.simpleName}: ${e.message}")
            getDefaultCommands()
        }
    }

    /** 保存快捷指令列表 */
    fun saveCommands(list: List<com.aoooa.adb.model.CommandItem>) {
        try {
            val jsonArray = org.json.JSONArray()
            for (item in list) {
                val obj = org.json.JSONObject().apply {
                    put("id", item.id)
                    put("nameZh", item.nameZh)
                    put("nameEn", item.nameEn)
                    put("nameRu", item.nameRu)
                    put("command", item.command)
                    put("category", item.category)
                    put("isBuiltin", item.isBuiltin)
                }
                jsonArray.put(obj)
            }
            sp.edit().putString("custom_commands_json", jsonArray.toString()).apply()
        } catch (e: Exception) {
            com.aoooa.adb.AdbManager.debugLog("[Prefs] 快捷指令保存失败: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    /** 恢复默认预设指令 */
    fun resetDefaultCommands(): List<com.aoooa.adb.model.CommandItem> {
        val def = getDefaultCommands()
        saveCommands(def)
        return def
    }

    /** 读取用户自定义创建的分类标签 */
    fun loadCustomCategories(): List<String> {
        val jsonStr = sp.getString("user_custom_categories_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(jsonStr)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.getString(i).trim()
                if (s.isNotBlank() && !list.contains(s)) list.add(s)
            }
            list
        } catch (e: Exception) {
            com.aoooa.adb.AdbManager.debugLog("[Prefs] 自定义分类解析失败: ${e.javaClass.simpleName}: ${e.message}")
            emptyList()
        }
    }

    /** 保存用户自定义分类标签 */
    fun saveCustomCategories(list: List<String>) {
        try {
            val arr = org.json.JSONArray()
            for (c in list) if (c.isNotBlank()) arr.put(c)
            sp.edit().putString("user_custom_categories_json", arr.toString()).apply()
        } catch (e: Exception) {
            com.aoooa.adb.AdbManager.debugLog("[Prefs] 自定义分类保存失败: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    /** 添加一个自定义分类标签 */
    fun addCustomCategory(categoryName: String) {
        val clean = categoryName.trim()
        if (clean.isBlank()) return
        val current = loadCustomCategories().toMutableList()
        if (!current.contains(clean)) {
            current.add(clean)
            saveCustomCategories(current)
        }
    }

    /** 日志抓取来源持久化 (0=FULL_DEVICE, 1=TARGET_APPS) */
    var logSource: Int
        get() = sp.getInt("log_source", 0)
        set(value) { sp.edit().putInt("log_source", value).apply() }

    /** 日志过滤模式持久化 (0=NONE, 1=WHITELIST, 2=BLACKLIST) */
    var logFilterMode: Int
        get() = sp.getInt("log_filter_mode", 0)
        set(value) { sp.edit().putInt("log_filter_mode", value).apply() }

    /**
     * 日志缓冲选择：
     * 0=default(main,system,crash) 1=all 2=main 3=system 4=crash 5=events
     */
    var logBufferMode: Int
        get() = sp.getInt("log_buffer_mode", 0)
        set(value) { sp.edit().putInt("log_buffer_mode", value).apply() }

    /** 启动抓取时是否先带历史（logcat -T N） */
    var logIncludeHistory: Boolean
        get() = sp.getBoolean("log_include_history", true)
        set(value) { sp.edit().putBoolean("log_include_history", value).apply() }

    /** 启动时带回的历史行数（用于 -T） */
    var logHistoryLines: Int
        get() = sp.getInt("log_history_lines", 500).coerceIn(50, 5000)
        set(value) { sp.edit().putInt("log_history_lines", value.coerceIn(50, 5000)).apply() }

    /** 最小入库级别：0=V 1=D 2=I 3=W 4=E 5=F */
    var logMinLevel: Int
        get() = sp.getInt("log_min_level", 0).coerceIn(0, 5)
        set(value) { sp.edit().putInt("log_min_level", value.coerceIn(0, 5)).apply() }

    /** 界面环缓冲最大行数 */
    var logMaxBufferLines: Int
        get() = sp.getInt("log_max_buffer_lines", 8000).coerceIn(1000, 30000)
        set(value) { sp.edit().putInt("log_max_buffer_lines", value.coerceIn(1000, 30000)).apply() }

    /** 显示侧级别多选掩码：bit0=V … bit5=F，默认全开 */
    var logEnabledLevelsMask: Int
        get() = sp.getInt("log_enabled_levels_mask", 0b111111)
        set(value) { sp.edit().putInt("log_enabled_levels_mask", value and 0b111111).apply() }

    /** 日志类型快筛：0=ALL 1=ERRORS 2=CRASH_STACK 3=ANR 4=SYSTEM */
    var logTypeFilter: Int
        get() = sp.getInt("log_type_filter", 0)
        set(value) { sp.edit().putInt("log_type_filter", value.coerceIn(0, 4)).apply() }

    var logTagInclude: String
        get() = sp.getString("log_tag_include", "") ?: ""
        set(value) { sp.edit().putString("log_tag_include", value).apply() }

    var logTagExclude: String
        get() = sp.getString("log_tag_exclude", "") ?: ""
        set(value) { sp.edit().putString("log_tag_exclude", value).apply() }

    var logKeywordInclude: String
        get() = sp.getString("log_keyword_include", "") ?: ""
        set(value) { sp.edit().putString("log_keyword_include", value).apply() }

    var logKeywordExclude: String
        get() = sp.getString("log_keyword_exclude", "") ?: ""
        set(value) { sp.edit().putString("log_keyword_exclude", value).apply() }

    var logUseRegex: Boolean
        get() = sp.getBoolean("log_use_regex", false)
        set(value) { sp.edit().putBoolean("log_use_regex", value).apply() }

    var logHighlightSpecial: Boolean
        get() = sp.getBoolean("log_highlight_special", true)
        set(value) { sp.edit().putBoolean("log_highlight_special", value).apply() }

    /**
     * 控制模式清晰度档位（max_size）：480 / 720 / 1080。
     * 非法值回退为 720。
     */
    var controlMaxSize: Int
        get() {
            val v = sp.getInt("control_max_size", 720)
            return if (v == 480 || v == 720 || v == 1080) v else 720
        }
        set(value) {
            val v = if (value == 480 || value == 720 || value == 1080) value else 720
            sp.edit().putInt("control_max_size", v).apply()
        }

    /**
     * 控制模式「半屏显示」：
     * true = 半屏布局；false（默认）= 内部全屏兼容模式 FULL_COMPAT（不对用户展示“兼容模式”字样）。
     */
    var controlHalfScreen: Boolean
        get() = sp.getBoolean("control_half_screen", false)
        set(value) { sp.edit().putBoolean("control_half_screen", value).apply() }

    /**
     * 控制模式「允许控制」：
     * true（默认）= 可看可控；false = 只读观看（不注入触控/按键）。
     */
    var controlAllowControl: Boolean
        get() = sp.getBoolean("control_allow_control", true)
        set(value) { sp.edit().putBoolean("control_allow_control", value).apply() }

    /**
     * 控制模式「音频」：
     * false（默认）= 仅画面；true = 启用 scrcpy AAC 音频通道（失败时降级为无声）。
     */
    var controlAudioEnabled: Boolean
        get() = sp.getBoolean("control_audio_enabled", false)
        set(value) { sp.edit().putBoolean("control_audio_enabled", value).apply() }

    /**
     * 局域网 ADB 设备扫描点击行为：
     * 0 = 填入输入框（默认）；1 = 直接发起连接
     */
    var lanScanAction: Int
        get() = sp.getInt("lan_scan_action", 0)
        set(value) { sp.edit().putInt("lan_scan_action", value).apply() }

    /**
     * Fastboot 实验性功能提示：
     * true = 不再弹出实验性确认框；false（默认）= 每次切入 Fastboot 模式都提示。
     */
    var hideFastbootExperimentalWarning: Boolean
        get() = sp.getBoolean("hide_fastboot_experimental_warning", false)
        set(value) { sp.edit().putBoolean("hide_fastboot_experimental_warning", value).apply() }

    /** 读取白名单应用列表 */
    fun loadLogWhitelist(): List<String> {
        val jsonStr = sp.getString("log_whitelist_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(jsonStr)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.getString(i).trim()
                if (s.isNotBlank() && !list.contains(s)) list.add(s)
            }
            list
        } catch (e: Exception) {
            com.aoooa.adb.AdbManager.debugLog("[Prefs] 日志白名单解析失败: ${e.javaClass.simpleName}: ${e.message}")
            emptyList()
        }
    }

    /** 保存白名单应用列表 */
    fun saveLogWhitelist(list: List<String>) {
        try {
            val arr = org.json.JSONArray()
            for (pkg in list) if (pkg.isNotBlank()) arr.put(pkg)
            sp.edit().putString("log_whitelist_json", arr.toString()).apply()
        } catch (e: Exception) {
            com.aoooa.adb.AdbManager.debugLog("[Prefs] 日志白名单保存失败: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    /** 读取黑名单应用列表 */
    fun loadLogBlacklist(): List<String> {
        val jsonStr = sp.getString("log_blacklist_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(jsonStr)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.getString(i).trim()
                if (s.isNotBlank() && !list.contains(s)) list.add(s)
            }
            list
        } catch (e: Exception) {
            com.aoooa.adb.AdbManager.debugLog("[Prefs] 日志黑名单解析失败: ${e.javaClass.simpleName}: ${e.message}")
            emptyList()
        }
    }

    /** 保存黑名单应用列表 */
    fun saveLogBlacklist(list: List<String>) {
        try {
            val arr = org.json.JSONArray()
            for (pkg in list) if (pkg.isNotBlank()) arr.put(pkg)
            sp.edit().putString("log_blacklist_json", arr.toString()).apply()
        } catch (e: Exception) {
            com.aoooa.adb.AdbManager.debugLog("[Prefs] 日志黑名单保存失败: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    /** MCP 服务是否已启用 */
    var mcpEnabled: Boolean
        get() = sp.getBoolean("mcp_enabled", false)
        set(value) { sp.edit().putBoolean("mcp_enabled", value).apply() }

    /** MCP 服务是否允许局域网外部访问（true: 0.0.0.0, false: 127.0.0.1） */
    var mcpAllowLan: Boolean
        get() = sp.getBoolean("mcp_allow_lan", false)
        set(value) { sp.edit().putBoolean("mcp_allow_lan", value).apply() }

    /** MCP 服务监听端口号（默认 8080） */
    var mcpPort: Int
        get() = sp.getInt("mcp_port", 8080).coerceIn(1024, 65535)
        set(value) { sp.edit().putInt("mcp_port", value.coerceIn(1024, 65535)).apply() }

    /** MCP 安全拦截规则 JSON 串（存储精准拦截与命令拦截规则列表） */
    var mcpRulesJson: String
        get() = sp.getString("mcp_rules_json", "") ?: ""
        set(value) { sp.edit().putString("mcp_rules_json", value).apply() }

    /** MCP 服务是否开启鉴权验证 (标准 Bearer Token) */
    var mcpAuthEnabled: Boolean
        get() = sp.getBoolean("mcp_auth_enabled", false)
        set(value) { sp.edit().putBoolean("mcp_auth_enabled", value).apply() }

    /** MCP 服务访问密钥 Token（内存缓存，避免每次鉴权读取 SharedPreferences 或重复写盘） */
    var mcpAuthToken: String
        get() {
            val cached = cachedMcpAuthToken
            if (!cached.isNullOrBlank()) return cached
            var token = sp.getString("mcp_auth_token", "") ?: ""
            if (token.isBlank()) {
                token = java.util.UUID.randomUUID().toString().replace("-", "")
                sp.edit().putString("mcp_auth_token", token).apply()
            }
            cachedMcpAuthToken = token
            return token
        }
        set(value) {
            cachedMcpAuthToken = value
            sp.edit().putString("mcp_auth_token", value).apply()
        }

    /** 是否开启标准 HTTP 模式 (SHTTP) */
    var mcpEnableHttp: Boolean
        get() = sp.getBoolean("mcp_enable_http", true)
        set(value) { sp.edit().putBoolean("mcp_enable_http", value).apply() }

    /** 是否开启 SSE 长连接模式 */
    var mcpEnableSse: Boolean
        get() = sp.getBoolean("mcp_enable_sse", true)
        set(value) { sp.edit().putBoolean("mcp_enable_sse", value).apply() }

    /** SSE 最大并发客户端连接数量限制 (默认 2 台) */
    var mcpMaxSseClients: Int
        get() = sp.getInt("mcp_max_sse_clients", 2)
        set(value) { sp.edit().putInt("mcp_max_sse_clients", value).apply() }

    /** 默认预设指令列表 */
    fun getDefaultCommands(): List<com.aoooa.adb.model.CommandItem> {
        return listOf(
            com.aoooa.adb.model.CommandItem(
                id = "cmd_shizuku",
                nameZh = "启动 Shizuku 服务",
                nameEn = "Start Shizuku Service",
                nameRu = "Запустить службу Shizuku",
                command = "sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh || sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh || sh /sdcard/Android/data/moe.shizuku.privileged.api/files/start.sh || sh /data/user/0/moe.shizuku.privileged.api/files/start.sh",
                category = "framework",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_dhizuku",
                nameZh = "激活 Dhizuku (Device Owner)",
                nameEn = "Activate Dhizuku (Device Owner)",
                nameRu = "Назначить Dhizuku владельцем устройства",
                command = "dpm set-device-owner com.rosan.dhizuku/.server.DhizukuDAReceiver",
                category = "framework",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_hail",
                nameZh = "激活 雹 Hail (Device Owner)",
                nameEn = "Activate Hail (Device Owner)",
                nameRu = "Назначить Hail владельцем устройства",
                command = "dpm set-device-owner com.aistra.hail/.receiver.DeviceAdminReceiver",
                category = "framework",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_stopapp",
                nameZh = "激活 小黑屋 (Device Owner)",
                nameEn = "Activate StopApp (Device Owner)",
                nameRu = "Назначить StopApp владельцем устройства",
                command = "dpm set-device-owner web1n.stopapp/.receiver.AdminReceiver",
                category = "framework",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_icebox",
                nameZh = "激活 冰箱 IceBox (Device Owner)",
                nameEn = "Activate IceBox (Device Owner)",
                nameRu = "Назначить IceBox владельцем устройства",
                command = "dpm set-device-owner com.catchingnow.icebox/.receiver.DPMReceiver",
                category = "framework",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_brevent",
                nameZh = "激活 黑阈 Brevent",
                nameEn = "Activate Brevent",
                nameRu = "Активировать Brevent",
                command = "sh /data/data/me.piebridge.brevent/brevent.sh || sh /sdcard/Android/data/me.piebridge.brevent/brevent.sh",
                category = "framework",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_thanox",
                nameZh = "激活 Thanox",
                nameEn = "Activate Thanox",
                nameRu = "Активировать Thanox",
                command = "sh /data/system/thanos/start.sh || sh /sdcard/Android/data/github.tornaco.android.thanos/starter.sh",
                category = "framework",
                isBuiltin = true
            ),

            // 系统诊断 (system)
            com.aoooa.adb.model.CommandItem(
                id = "cmd_pkgs",
                nameZh = "查看第三方应用包名",
                nameEn = "List 3rd-party installed packages",
                nameRu = "Показать пакеты сторонних приложений",
                command = "pm list packages -3",
                category = "system",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_battery",
                nameZh = "查看电池健康与温度",
                nameEn = "Dump battery health & status",
                nameRu = "Состояние и температура батареи",
                command = "dumpsys battery",
                category = "system",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_wmsize",
                nameZh = "查看屏幕物理分辨率",
                nameEn = "Display physical resolution",
                nameRu = "Физическое разрешение экрана",
                command = "wm size",
                category = "system",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_wmdensity",
                nameZh = "查看屏幕物理密度 (DPI)",
                nameEn = "Display physical density (DPI)",
                nameRu = "Физическая плотность экрана (DPI)",
                command = "wm density",
                category = "system",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_focus",
                nameZh = "查看当前焦点窗口应用",
                nameEn = "Dump current focused window",
                nameRu = "Показать активное окно",
                command = "dumpsys window | grep -E 'mCurrentFocus'",
                category = "system",
                isBuiltin = true
            ),

            // 电源管理 (power)
            com.aoooa.adb.model.CommandItem(
                id = "cmd_reboot",
                nameZh = "重启设备",
                nameEn = "Reboot Device",
                nameRu = "Перезагрузить устройство",
                command = "reboot",
                category = "power",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_reboot_rec",
                nameZh = "重启至 Recovery 模式",
                nameEn = "Reboot to Recovery",
                nameRu = "Перезагрузить в Recovery",
                command = "reboot recovery",
                category = "power",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_reboot_bootloader",
                nameZh = "重启至 Bootloader / Fastboot",
                nameEn = "Reboot to Bootloader / Fastboot",
                nameRu = "Перезагрузить в загрузчик / Fastboot",
                command = "reboot bootloader",
                category = "power",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_poweroff",
                nameZh = "安全关机",
                nameEn = "Power Off",
                nameRu = "Выключить устройство",
                command = "reboot -p",
                category = "power",
                isBuiltin = true
            ),

            // Fastboot 刷机与诊断 (fastboot)
            com.aoooa.adb.model.CommandItem(
                id = "cmd_fb_getvar_all",
                nameZh = "查看所有变量参数",
                nameEn = "Get all device variables",
                nameRu = "Показать все переменные устройства",
                command = "getvar:all",
                category = "fastboot",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_fb_unlocked",
                nameZh = "查看 Bootloader 解锁状态",
                nameEn = "Check Bootloader unlock status",
                nameRu = "Проверить состояние блокировки загрузчика",
                command = "getvar:unlocked",
                category = "fastboot",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_fb_slot",
                nameZh = "查看当前活动槽位",
                nameEn = "Check current active slot",
                nameRu = "Показать активный слот",
                command = "getvar:current-slot",
                category = "fastboot",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_fb_reboot",
                nameZh = "Fastboot 重启至系统",
                nameEn = "Fastboot Reboot to System",
                nameRu = "Fastboot: перезагрузить в систему",
                command = "reboot",
                category = "fastboot",
                isBuiltin = true
            ),
            com.aoooa.adb.model.CommandItem(
                id = "cmd_fb_reboot_rec",
                nameZh = "Fastboot 重启至 Recovery",
                nameEn = "Fastboot Reboot to Recovery",
                nameRu = "Fastboot: перезагрузить в Recovery",
                command = "reboot-recovery",
                category = "fastboot",
                isBuiltin = true
            )
        )
    }
}

