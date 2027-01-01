package com.aoooa.adb

import com.aoooa.adb.adb.protocol.TerminalSgr
import com.aoooa.adb.adb.protocol.TerminalStreamProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TerminalStreamProcessorTest {
    @Test fun extendedColorsApplyToForegroundAndBackground() {
        val colors = TerminalSgr().applyParameters("38;5;196;48:2::1:2:3")
        assertEquals(0xffff0000.toInt(), colors.foreground)
        assertEquals(0xff010203.toInt(), colors.background)
        assertNull(colors.applyParameters("39").foreground)
        assertNull(colors.applyParameters("49").background)
        assertEquals(colors, colors.applyParameters("38;2;0;256;0"))
        assertEquals(TerminalSgr(), colors.applyParameters("0"))
    }

    @Test fun splitColonSequenceKeepsTextAndStyle() {
        val stream = TerminalStreamProcessor()
        assertEquals("", stream.process("\u001b[38:2::255:").second)
        assertEquals(listOf("\u001b[38:2::255:0:0mX\u001b[0m"), stream.process("0:0mX\n").first)
    }

    @Test fun supplementaryCharacterSurvivesChunkBoundaryAndOverwritesAtomically() {
        val stream = TerminalStreamProcessor()
        val scalar = "\uD83D\uDE00"
        assertEquals("", stream.process(scalar.substring(0, 1)).second)
        assertEquals(scalar + "Z", stream.process(scalar.substring(1) + "Z").second)
        assertEquals(listOf("A Z"), stream.process("\rA\n").first)
    }

    @Test fun directoryMarkerReportsPathWithoutShowingItInOutput() {
        val seen = mutableListOf<String>()
        val stream = TerminalStreamProcessor { seen.add(it) }
        stream.process("\u001b]aoooa-cwd;/sd")
        assertEquals("$ ", stream.process("card\u0007$ ").second)
        assertEquals(listOf("/sdcard"), seen)
    }

    @Test fun carriageReturnAtChunkBoundaryRewindsImmediately() {
        val stream = TerminalStreamProcessor()
        assertEquals("abc", stream.process("abc\r").second)
        assertEquals("Xbc", stream.process("X").second)
    }

    @Test fun eraseDisplayRequestsConsoleClear() {
        var cleared = 0
        val stream = TerminalStreamProcessor(onClearScreen = { cleared++ })
        val lines = stream.process("keep\u001b[2J\u001b[Hshow\n").first
        assertEquals(listOf("show"), lines)
        assertEquals(1, cleared)
    }

    @Test fun cursorPositionColumnMovesWithinLine() {
        val stream = TerminalStreamProcessor()
        assertEquals("abXYef", stream.process("abcdef\u001b[1;3HXY").second)
    }

    @Test fun horizontalCursorArithmeticRespectsWideCharacters() {
        val stream = TerminalStreamProcessor()
        assertEquals("中", stream.process("中文AB\u001b[4D\u001b[K").second)
    }

    @Test fun deleteCharSequenceRemovesCellAndKeepsCursor() {
        val stream = TerminalStreamProcessor()
        assertEquals("abd", stream.process("abcd\u001b[2D\u001b[P").second)
    }

    @Test fun insertCharSequenceShiftsTail() {
        val stream = TerminalStreamProcessor()
        assertEquals("abXcd", stream.process("abcd\u001b[2D\u001b[@X").second)
    }

    @Test fun eraseCharsSequenceBlanksAtCursor() {
        val stream = TerminalStreamProcessor()
        assertEquals("ab  ef", stream.process("abcdef\u001b[4D\u001b[2X").second)
    }

    @Test fun tabExpandsInProcessor() {
        val stream = TerminalStreamProcessor()
        assertEquals("a       b", stream.process("a\tb").second)
    }

    @Test fun tabPreservesExistingCells() {
        assertEquals("abcdefghX", TerminalStreamProcessor().process("abcdefgh\r\tX").second)
        assertEquals("1234567中Z      X", TerminalStreamProcessor().process("1234567中Z\r\t\tX").second)
    }

    @Test fun clearAlsoDiscardsCompletedLinesInCurrentChunk() {
        for (mode in listOf(2, 3)) {
            val result = TerminalStreamProcessor().process("old\n\u001b[${mode}Jnew\n")
            assertEquals(listOf("new"), result.first)
        }
    }

    @Test fun reverseSgrAppliesAndResetsWithinLine() {
        val stream = TerminalStreamProcessor()
        assertEquals("\u001b[7mR\u001b[0mP", stream.process("\u001b[7mR\u001b[27mP").second)
    }

    @Test fun cursorPositionDefaultsToFirstColumnWhenColumnOmitted() {
        val stream = TerminalStreamProcessor()
        assertEquals("Xbcdef", stream.process("abcdef\u001b[HX").second)
        val withColumn = TerminalStreamProcessor()
        assertEquals("abcdXf", withColumn.process("abcdef\u001b[;5HX").second)
    }

    @Test fun cursorSaveAndRestoreKeepsPreviousColumn() {
        val stream = TerminalStreamProcessor()
        val line = stream.process("abcdef\u001b[s\u001b[2G\u001b[uX").second
        assertEquals("abcdefX", line)
    }

    @Test fun eraseLineModesClearRequestedRange() {
        val end = TerminalStreamProcessor()
        assertEquals("    ef", end.process("abcdef\u001b[3D\u001b[1K").second)
        val toEnd = TerminalStreamProcessor()
        assertEquals("abc", toEnd.process("abcdef\u001b[3D\u001b[K").second)
    }

    @Test fun eraseDisplayModeZeroClearsFromCursor() {
        val stream = TerminalStreamProcessor()
        assertEquals("abc", stream.process("abcdef\u001b[3D\u001b[J").second)
    }

    @Test fun eraseDisplayModeThreeAlsoRequestsConsoleClear() {
        var cleared = 0
        val stream = TerminalStreamProcessor(onClearScreen = { cleared++ })
        val lines = stream.process("old\u001b[3J\u001b[Hnew\n").first
        assertEquals(listOf("new"), lines)
        assertEquals(1, cleared)
    }
}
