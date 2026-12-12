package com.aoooa.adb.util

/** 数字段按长度和字典序比较，避免整数溢出；构建元数据不参与优先级。 */
internal class SemanticVersion private constructor(
    val name: String, private val core: List<String>, private val pre: List<String>
) : Comparable<SemanticVersion> {
    companion object {
        private val number = Regex("0|[1-9][0-9]*")
        private val identifier = Regex("[A-Za-z0-9-]+")
        private fun numeric(s: String) = s.all { it in '0'..'9' }
        private fun compareNumber(a: String, b: String) =
            a.length.compareTo(b.length).takeIf { it != 0 } ?: a.compareTo(b)

        fun parse(raw: String): SemanticVersion? {
            val text = raw.trim().let { if (it.startsWith("v", true)) it.drop(1) else it }
            val version = text.substringBefore('+')
            if ('+' in text && text.substringAfter('+').split('.').any { !identifier.matches(it) }) return null
            val parts = version.substringBefore('-').split('.')
            if (parts.size !in 1..3 || parts.any { !number.matches(it) }) return null
            // 旧客户端允许纯数字短版本，如 2.8。
            if (parts.size < 3 && ('-' in version || '+' in text)) return null
            val pre = if ('-' in version) version.substringAfter('-').split('.') else emptyList()
            if (pre.any { !identifier.matches(it) || (numeric(it) && !number.matches(it)) }) return null
            return SemanticVersion(text, List(3) { parts.getOrNull(it) ?: "0" }, pre)
        }
    }

    override fun compareTo(other: SemanticVersion): Int {
        for (i in core.indices) {
            val result = compareNumber(core[i], other.core[i])
            if (result != 0) return result
        }
        if (pre.isEmpty() || other.pre.isEmpty()) return other.pre.size.compareTo(pre.size)
        for (i in 0 until minOf(pre.size, other.pre.size)) {
            val a = pre[i]; val b = other.pre[i]
            if (a == b) continue
            return when {
                numeric(a) && numeric(b) -> compareNumber(a, b)
                numeric(a) -> -1
                numeric(b) -> 1
                else -> a.compareTo(b)
            }
        }
        return pre.size.compareTo(other.pre.size)
    }
}
