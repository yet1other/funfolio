package ge.yet.game.blockblast.ui.result

import kotlin.test.Test
import kotlin.test.assertEquals

class ReviveRingTest {

    @Test
    fun the_ring_starts_full_and_matches_each_digit() {
        assertEquals(1f, reviveRingFraction(seconds = 4, total = 4))
        assertEquals(0.75f, reviveRingFraction(seconds = 3, total = 4))
        assertEquals(0f, reviveRingFraction(seconds = 0, total = 4))
    }

    @Test
    fun the_ring_stays_in_range() {
        assertEquals(0f, reviveRingFraction(seconds = -1, total = 4))
        assertEquals(1f, reviveRingFraction(seconds = 9, total = 4))
        assertEquals(0f, reviveRingFraction(seconds = 1, total = 0))
    }
}
