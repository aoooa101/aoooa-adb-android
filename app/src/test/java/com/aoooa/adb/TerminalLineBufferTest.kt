package com.aoooa.adb

import com.aoooa.adb.adb.protocol.TerminalLineBuffer
import org.junit.Assert.*
import org.junit.Test

class TerminalLineBufferTest {
    @Test fun columnOperationsRespectBufferBounds() {
        val line = TerminalLineBuffer()
        "ab".forEach(line::append)
        line.column(1)
        line.insertBlanks(Int.MAX_VALUE)
        line.insertBlanks(2)
        assertEquals(65536, line.toString().length)
        assertTrue(line.toString().endsWith("b"))
        line.eraseChars(Int.MAX_VALUE)
        assertEquals(' ', line.toString().last())
        line.deleteChars(Int.MAX_VALUE)
        assertEquals("a", line.toString())
    }

    @Test fun carriageReturnOverwritesInsteadOfAppending() {
        val line = TerminalLineBuffer()
        "prompt $ ls old".forEach { line.append(it) }
        line.carriageReturn()
        "prompt $ ls new-file".forEach { line.append(it) }
        assertEquals("prompt $ ls new-file", line.toString())
    }

    @Test fun backspaceSpaceBackspaceErasesOneCharacter() {
        val line = TerminalLineBuffer()
        "abc".forEach { line.append(it) }
        line.backspace()
        line.append(' ')
        line.backspace()
        line.append('d')
        assertEquals("abd", line.toString())
    }

    @Test fun eraseToEndRemovesStaleSuffix() {
        val line = TerminalLineBuffer()
        "abcdef".forEach { line.append(it) }
        line.column(2)
        line.erase(0)
        line.append('X')
        assertEquals("abX", line.toString())
    }

    @Test fun redrawPreservesStylesAndClearResetsCursor() {
        val line = TerminalLineBuffer()
        line.sgr("\u001b[31m")
        line.append('a')
        assertEquals("\u001b[31ma\u001b[0m", line.toString())
        line.reset()
        line.append('b')
        assertEquals("b", line.toString())
    }

    private fun TerminalLineBuffer.appendText(text: String) {
        text.forEach { append(it) }
    }

    @Test fun wideCharactersOccupyTwoColumnsForCursorMovement() {
        val line = TerminalLineBuffer()
        line.appendText("中文A")
        line.move(-3)
        line.erase(0)
        assertEquals("中", line.toString())
    }

    @Test fun overwritingSecondHalfOfWideCharacterClearsWholeGlyph() {
        val line = TerminalLineBuffer()
        line.appendText("中文AB")
        line.column(3)
        line.appendText("X")
        assertEquals("中X AB", line.toString())
    }

    @Test fun tabAdvancesToNextEightColumnStop() {
        val line = TerminalLineBuffer()
        line.appendText("a")
        line.tab()
        line.appendText("b")
        assertEquals("a       b", line.toString())
    }

    @Test fun deleteCharsShiftsTailLeft() {
        val line = TerminalLineBuffer()
        line.appendText("abcd")
        line.column(1)
        line.deleteChars(2)
        assertEquals("ad", line.toString())
    }

    @Test fun insertBlanksShiftsTailRightAndKeepsCursor() {
        val line = TerminalLineBuffer()
        line.appendText("abcd")
        line.column(1)
        line.insertBlanks(2)
        assertEquals("a  bcd", line.toString())
        line.appendText("X")
        assertEquals("aX bcd", line.toString())
    }

    @Test fun eraseCharsBlanksCellsWithoutShifting() {
        val line = TerminalLineBuffer()
        line.appendText("abcdef")
        line.column(2)
        line.eraseChars(2)
        assertEquals("ab  ef", line.toString())
    }

    @Test fun reverseStyleSequenceIsPreserved() {
        val line = TerminalLineBuffer()
        line.sgr("\u001b[7m")
        line.append('a')
        assertEquals("\u001b[7ma\u001b[0m", line.toString())
        line.sgr("\u001b[27m")
        line.append('b')
        assertEquals("\u001b[7ma\u001b[0mb", line.toString())
    }

    @Test fun backspaceOverWideCharacterMovesBeforeWholeGlyph() {
        val line = TerminalLineBuffer()
        line.appendText("中")
        line.backspace()
        line.appendText("X")
        assertEquals("X ", line.toString())
    }

    @Test fun combiningMarkDoesNotAdvanceCursor() {
        val line = TerminalLineBuffer()
        line.appendText("e")
        line.appendCodePoint(0x0301)
        line.appendText("X")
        assertEquals("eX", line.toString())
    }
}
