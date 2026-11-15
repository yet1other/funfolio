package ge.yet.game.blockblast.ui.game.effects

import ge.yet.game.blockblast.domain.model.Grid
import ge.yet.game.blockblast.domain.model.Position
import ge.yet.game.uikit.game.MaxParticlesPerEvent
import ge.yet.game.uikit.game.popup.PopupTier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ClearRewardsTest {

    private fun row(y: Int) = (0 until Grid.SIZE).map { Position(it, y) }
    private fun column(x: Int) = (0 until Grid.SIZE).map { Position(x, it) }

    @Test
    fun the_reward_size_follows_the_event() {
        assertEquals(PopupTier.S, clearRewardTier(1, comboLevel = 1, boardCleared = false))
        assertEquals(PopupTier.M, clearRewardTier(2, comboLevel = 1, boardCleared = false))
        assertEquals(PopupTier.L, clearRewardTier(3, comboLevel = 1, boardCleared = false))
        assertEquals(PopupTier.XL, clearRewardTier(4, comboLevel = 1, boardCleared = false))
        assertEquals(PopupTier.XL, clearRewardTier(1, comboLevel = 4, boardCleared = false))
        assertEquals(PopupTier.XL, clearRewardTier(1, comboLevel = 1, boardCleared = true))
    }

    @Test
    fun flecks_stay_within_the_per_event_budget() {
        PopupTier.entries.forEach { assertTrue(it.particles <= MaxParticlesPerEvent) }
        assertEquals(0, clearRewardTier(1, 1, false).particles)
    }

    @Test
    fun crossing_lines_count_once_each() {
        val cross = (row(3) + column(5)).distinct()
        assertEquals(2, clearedLineCount(cross))
        assertEquals(1, clearedLineCount(row(0)))
        assertEquals(0, clearedLineCount(row(0).drop(1)))
    }
}
