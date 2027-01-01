package com.aoooa.adb.adb.protocol

/**
 * 终端显示列宽计算。
 *
 * 全角/宽字符占两列，普通字符占一列；
 * 组合记号、零宽字符等不可见码点返回 0，由调用方忽略。
 */
internal object TerminalCellWidth {

    fun of(codePoint: Int): Int {
        if (codePoint <= 0) return 0
        if (codePoint < 0x20 || codePoint in 0x7F..0x9F) return 0
        if (codePoint < 0x300) return 1
        if (isZeroWidth(codePoint)) return 0
        return if (isWide(codePoint)) 2 else 1
    }

    /** 组合记号与不可见格式字符，不占用显示列。 */
    private fun isZeroWidth(cp: Int): Boolean =
        cp in 0x0300..0x036F ||
            cp in 0x1AB0..0x1AFF ||
            cp in 0x1DC0..0x1DFF ||
            cp in 0x200B..0x200F ||
            cp in 0x202A..0x202E ||
            cp in 0x2060..0x2064 ||
            cp in 0x20D0..0x20FF ||
            cp in 0xFE00..0xFE0F ||
            cp in 0xFE20..0xFE2F ||
            cp == 0xFEFF ||
            cp in 0xE0100..0xE01EF

    /** East Asian Wide / Fullwidth 及常见 Emoji 区间，按两列处理。 */
    private fun isWide(cp: Int): Boolean =
        cp in 0x1100..0x115F ||
            cp in 0x2E80..0x303E ||
            cp in 0x3041..0x33FF ||
            cp in 0x3400..0x4DBF ||
            cp in 0x4E00..0x9FFF ||
            cp in 0xA000..0xA4CF ||
            cp in 0xA960..0xA97F ||
            cp in 0xAC00..0xD7A3 ||
            cp in 0xF900..0xFAFF ||
            cp in 0xFE10..0xFE19 ||
            cp in 0xFE30..0xFE6F ||
            cp in 0xFF00..0xFF60 ||
            cp in 0xFFE0..0xFFE6 ||
            cp in 0x1F300..0x1F64F ||
            cp in 0x1F680..0x1F6FF ||
            cp in 0x1F900..0x1F9FF ||
            cp in 0x20000..0x3FFFD
}
