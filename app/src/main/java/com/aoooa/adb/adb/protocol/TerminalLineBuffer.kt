package com.aoooa.adb.adb.protocol

/**
 * 单行文本缓冲：按显示列维护单元格，处理宽字符占两列、制表符停靠、
 * 光标移动、覆盖、擦除与插入/删除操作；不模拟多行全屏终端。
 */
internal class TerminalLineBuffer {
    // Limit expansion by control sequences without truncating ordinary text.
    private companion object { const val MAX_COLUMNS = 65536 }
    /**
     * 单个显示列上的内容。
     * [width] 为 0 表示宽字符的后半占位格，渲染时跳过。
     */
    private data class Cell(val character: Int, val style: String, val width: Int) {
        val isContinuation: Boolean get() = width == 0
    }

    private val cells = ArrayList<Cell>()
    private var cursor = 0
    private var savedCursor = 0
    private var colors = TerminalSgr()
    private var style = ""

    fun append(character: Char) = appendCodePoint(character.code)

    fun appendCodePoint(character: Int) {
        val width = TerminalCellWidth.of(character)
        if (width <= 0) return
        cursor = cursor.coerceAtLeast(0)
        // 光标落在宽字符后半格时先清掉整个宽字符并回到前半格写入
        if (cursor < cells.size && cells[cursor].isContinuation) {
            clearCell(cursor)
            cursor = (cursor - 1).coerceAtLeast(0)
        }
        padToCursor()
        if (cursor < cells.size && cells[cursor].width > 1) clearCell(cursor)
        if (width == 2) {
            if (cursor + 1 < cells.size) clearCell(cursor + 1)
            put(cursor, Cell(character, style, 2))
            put(cursor + 1, Cell(character, style, 0))
        } else {
            put(cursor, Cell(character, style, 1))
        }
        cursor += width
    }

    fun sgr(sequence: String) {
        val parameters = sequence.removePrefix("\u001b[").removeSuffix("m")
        val next = colors.applyParameters(parameters)
        if (next == colors) return
        colors = next
        style = when {
            next == TerminalSgr() -> ""
            parameters.length <= 32 && TerminalSgr().applyParameters(parameters) == next -> sequence
            else -> buildString {
                fun emit(prefix: Int, argb: Int) {
                    append("\u001b[${prefix};2;${argb ushr 16 and 255};${argb ushr 8 and 255};${argb and 255}m")
                }
                next.foreground?.let { emit(38, it) }
                next.background?.let { emit(48, it) }
                if (next.reverse) append("\u001b[7m")
            }
        }
    }

    fun carriageReturn() { cursor = 0 }

    fun backspace() { cursor = snap((cursor - 1).coerceAtLeast(0)) }

    fun move(delta: Int) { cursor = snap((cursor.toLong() + delta).coerceIn(0L, MAX_COLUMNS.toLong()).toInt()) }

    fun column(value: Int) { cursor = snap(value.coerceIn(0, MAX_COLUMNS)) }

    /** 制表符移动到下一个 8 列制表位，空缺处补空格。 */
    fun tab() {
        if (cursor >= MAX_COLUMNS) return
        cursor = (cursor / 8 + 1) * 8
        if (cursor < cells.size && cells[cursor].isContinuation) cursor++
        padToCursor()
    }

    /** 擦除：0 从光标到行尾，1 从行首到光标，2 整行。 */
    fun erase(mode: Int) {
        when (mode) {
            0 -> {
                if (cursor < cells.size && cells[cursor].isContinuation) {
                    clearCell(cursor)
                    cursor = (cursor - 1).coerceAtLeast(0)
                }
                if (cursor < cells.size) cells.subList(cursor, cells.size).clear()
            }
            1 -> {
                val end = minOf(cursor, cells.lastIndex)
                for (i in 0..end) {
                    if (i in cells.indices) clearCell(i)
                }
            }
            2 -> cells.clear()
        }
    }

    /** 擦除指定列数内容，光标位置不变。 */
    fun eraseChars(count: Int) {
        if (count <= 0) return
        val end = cursor + minOf(cells.size - cursor, count) - 1
        var i = cursor
        while (i <= end) {
            if (i in cells.indices) clearCell(i)
            i++
        }
    }

    /** 删除光标处的若干列并把后续内容左移。 */
    fun deleteChars(count: Int) {
        if (count <= 0) return
        if (cursor < cells.size && cells[cursor].isContinuation) {
            clearCell(cursor)
            cursor = (cursor - 1).coerceAtLeast(0)
        }
        if (cursor >= cells.size) return
        val to = cursor + minOf(cells.size - cursor, count)
        if (to <= cursor) return
        cells.subList(cursor, to).clear()
        if (cursor < cells.size && cells[cursor].isContinuation) blank(cursor)
    }

    /** 在光标处插入若干空格列并把后续内容右移，光标不动。 */
    fun insertBlanks(count: Int) {
        if (count <= 0) return
        if (cursor < cells.size && cells[cursor].isContinuation) {
            clearCell(cursor)
            cursor = (cursor - 1).coerceAtLeast(0)
        }
        padToCursor()
        val amount = minOf(count, MAX_COLUMNS - cells.size)
        if (amount > 0) cells.addAll(cursor, java.util.Collections.nCopies(amount, Cell(' '.code, "", 1)))
    }

    fun saveCursor() { savedCursor = cursor }

    fun restoreCursor() { cursor = snap(savedCursor.coerceIn(0, MAX_COLUMNS)) }

    fun clear() {
        cells.clear()
        cursor = 0
    }

    fun reset() {
        clear()
        colors = TerminalSgr()
        style = ""
    }

    private fun snap(index: Int): Int =
        if (index in cells.indices && cells[index].isContinuation) (index - 1).coerceAtLeast(0) else index

    private fun padToCursor() {
        while (cells.size < cursor) cells.add(Cell(' '.code, "", 1))
    }

    private fun put(index: Int, cell: Cell) {
        while (cells.size <= index) cells.add(Cell(' '.code, "", 1))
        cells[index] = cell
    }

    /** 清除某个显示列所属的整个字符（宽字符连同另一半），替换为单列空格。 */
    private fun clearCell(index: Int) {
        if (index !in cells.indices) return
        val cell = cells[index]
        when {
            cell.isContinuation -> {
                val lead = if (index > 0 && cells[index - 1].width == 2) index - 1 else index
                blank(lead)
                blank(index)
            }
            cell.width == 2 -> {
                blank(index)
                if (index + 1 < cells.size) blank(index + 1)
            }
            else -> blank(index)
        }
    }

    private fun blank(index: Int) {
        if (index in cells.indices) cells[index] = Cell(' '.code, "", 1)
    }

    override fun toString(): String = buildString {
        var current = ""
        for (cell in cells) {
            if (cell.isContinuation) continue
            if (cell.style != current) {
                if (current.isNotEmpty()) append("\u001b[0m")
                append(cell.style)
                current = cell.style
            }
            appendCodePoint(cell.character)
        }
        if (current.isNotEmpty()) append("\u001b[0m")
    }
}
