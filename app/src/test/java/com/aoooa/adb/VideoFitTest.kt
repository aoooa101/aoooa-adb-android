package com.aoooa.adb

import com.aoooa.adb.ui.control.videoFit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 控制画面按比例居中时的适配计算：横屏画面按宽度、竖屏画面按高度。 */
class VideoFitTest {

    @Test
    fun landscapeVideoFitsWidthOnTallScreen() {
        val fit = videoFit(1920, 1080, 1080, 2400)
        assertEquals(1920f / 1080f, fit!!.ratio, 0.0001f)
        assertFalse(fit.matchHeight)
    }

    @Test
    fun portraitVideoFitsHeightOnWideScreen() {
        val fit = videoFit(1080, 2400, 2400, 1080)
        assertEquals(1080f / 2400f, fit!!.ratio, 0.0001f)
        assertTrue(fit.matchHeight)
    }

    @Test
    fun equalRatioDoesNotForceHeightMatch() {
        val fit = videoFit(1080, 2400, 1080, 2400)
        assertEquals(0.45f, fit!!.ratio, 0.0001f)
        assertFalse(fit.matchHeight)
    }

    @Test
    fun unknownVideoSizeFallsBackToFill() {
        assertNull(videoFit(0, 0, 1080, 2400))
        assertNull(videoFit(1080, 0, 1080, 2400))
    }

    @Test
    fun unboundedConstraintsFallBackToFill() {
        assertNull(videoFit(1920, 1080, Int.MAX_VALUE, 2400))
        assertNull(videoFit(1920, 1080, 1080, Int.MAX_VALUE))
    }

    @Test
    fun largeDimensionsDoNotOverflow() {
        val fit = videoFit(200000, 100000, 100000, 100000)
        assertEquals(2f, fit!!.ratio, 0.0001f)
        assertFalse(fit.matchHeight)
    }
}
