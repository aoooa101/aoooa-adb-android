package com.aoooa.adb.mcp

/** 保留初始化握手的工具服务；未实现的现代协议不在声明范围内。 */
internal object McpProtocol {
    const val PREFERRED = "2025-11-25"
    private val supported = setOf(PREFERRED, "2025-06-18", "2024-11-05")
    private val revision = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

    fun negotiate(requested: String?): String? = when {
        requested == null || !revision.matches(requested) -> null
        requested in supported -> requested
        else -> PREFERRED
    }

    // 缺少版本头时沿用 2025-03-26 的 HTTP 兼容入口，不声明完整批处理支持。
    fun acceptsHeader(version: String?) = version == null || version in supported

    fun postOnly(path: String, version: String?) =
        (path == "/mcp" || path == "/") && version != null && version != "2024-11-05"

    fun acceptsOrigin(value: String?): Boolean {
        if (value == null) return true
        val uri = runCatching { java.net.URI(value) }.getOrNull() ?: return false
        return uri.host != null && uri.rawUserInfo == null && uri.rawPath.isNullOrEmpty() &&
            uri.rawQuery == null && uri.rawFragment == null && uri.port in -1..65535 &&
            McpOriginGuard.isTrustedLocalOrigin(value)
    }
}
