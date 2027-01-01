package com.aoooa.adb

import com.aoooa.adb.adb.protocol.TerminalCellWidth
import org.junit.Assert.assertEquals
import org.junit.Test

/** 终端字符显示宽度计算。 */
class TerminalCellWidthTest {
    @Test fun asciiCharactersOccupyOneColumn() {
        assertEquals(1, TerminalCellWidth.of('a'.code))
        assertEquals(1, TerminalCellWidth.of('0'.code))
        assertEquals(1, TerminalCellWidth.of(' '.code))
    }

    @Test fun fullWidthCharactersOccupyTwoColumns() {
        assertEquals(2, TerminalCellWidth.of('中'.code))
        assertEquals(2, TerminalCellWidth.of('：'.code))
        assertEquals(2, TerminalCellWidth.of('あ'.code))
        assertEquals(2, TerminalCellWidth.of(0x1F600))
        assertEquals(2, TerminalCellWidth.of(0x20000))
    }

    @Test fun combiningAndControlCodePointsOccupyNoColumn() {
        assertEquals(0, TerminalCellWidth.of(0x0301))
        assertEquals(0, TerminalCellWidth.of(0xFE0F))
        assertEquals(0, TerminalCellWidth.of(0x200B))
        assertEquals(0, TerminalCellWidth.of('\t'.code))
        assertEquals(0, TerminalCellWidth.of(0x7F))
        assertEquals(0, TerminalCellWidth.of(0))
    }
}
