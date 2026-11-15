package ge.yet.game.fallingblocks.ui.board

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LedgerBoardTest {

    @Test
    fun `margin carries 12 ticks at level 3 and 18 at level 4`() {
        assertEquals(12, metronomeTickCount(level = 3))
        assertEquals(18, metronomeTickCount(level = 4))
    }

    @Test
    fun `the tick count grows with the level within bounds`() {
        assertEquals(6, metronomeTickCount(level = 1))
        assertEquals(6, metronomeTickCount(level = 2))
        assertEquals(36, metronomeTickCount(level = 50))
        val counts = (1..20).map(::metronomeTickCount)
        assertTrue(counts.zipWithNext().all { (a, b) -> b >= a })
    }

    @Test
    fun `the lit tick follows each gravity step and wraps`() {
        assertEquals(0, metronomeLitTick(step = 0, count = 12))
        assertEquals(4, metronomeLitTick(step = 4, count = 12))
        assertEquals(1, metronomeLitTick(step = 13, count = 12))
        assertEquals(0, metronomeLitTick(step = -3, count = 12))
    }

    @Test
    fun `the page turn wipes in 300 ms`() {
        assertEquals(300, PAGE_TURN_MILLIS)
    }
}
