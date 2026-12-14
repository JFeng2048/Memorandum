package com.jfeng2048.memorandum.feature.home

import org.junit.Assert.*
import org.junit.Test

class DrawMotionTest {
    @Test fun pagesOverlapAndSettleBeforeDraw() {
        val pages = 0 until DrawMotion.LEAVES
        assertTrue(pages.all { DrawMotion.leaf(0f, it) == 0f })
        assertTrue(pages.count { DrawMotion.leaf(.5f, it) in 0.01f..0.99f } >= 2)
        assertTrue(pages.all { DrawMotion.leaf(1f, it) == 1f })
    }

    @Test fun ticketConcealsAnswerUntilFlipAndNeverMirrorsText() {
        assertFalse(DrawMotion.showAnswer(.5f))
        assertTrue(DrawMotion.showAnswer(.65f))
        assertTrue((0..100).all { DrawMotion.angle(it / 100f) in -90f..90f })
        assertEquals(0f, DrawMotion.angle(1f), .001f)
        assertEquals(1f, DrawMotion.scale(1f), .001f)
    }
}
