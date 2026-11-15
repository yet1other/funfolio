package ge.yet.game.blockblast.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import ge.yet.game.blockblast.domain.model.FeedbackType
import ge.yet.game.blockblast.ui.game.effects.DropSquash
import ge.yet.game.blockblast.ui.game.effects.comboTier
import ge.yet.game.blockblast.ui.game.effects.feedbackTier
import ge.yet.game.uikit.game.popup.PopupTier
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PressedPaperBoardTest {

    @Test
    fun gap_is_3dp_below_40dp_cells_and_4dp_from_40dp() {
        // 8 cells of 40 dp with 7 gaps of 4 dp need 348 dp.
        assertEquals(3.dp, gridGap(347.dp))
        assertEquals(4.dp, gridGap(348.dp))
        assertEquals(3.dp, gridGap(300.dp))
    }

    @Test
    fun game_over_sweep_desaturates_rows_top_to_bottom() {
        assertEquals(1f, gameOverSaturation(row = 0, progress = 0f))
        assertEquals(0.2f, gameOverSaturation(row = 0, progress = 0.25f), 0.001f)
        // Mid-sweep the top row is already grey while the bottom row is untouched.
        assertTrue(gameOverSaturation(row = 0, progress = 0.5f) < gameOverSaturation(row = 7, progress = 0.5f))
        assertEquals(1f, gameOverSaturation(row = 7, progress = 0.5f))
        (0 until 8).forEach { assertEquals(0.2f, gameOverSaturation(it, 1f), 0.001f) }
    }

    @Test
    fun drop_squash_keeps_the_area() {
        assertEquals(1.08f, DropSquash.scaleX)
        assertEquals(1f, DropSquash.area, 1e-5f)
    }

    @Test
    fun invalid_return_arcs_above_the_straight_line_and_lands_on_the_slot() {
        val start = Offset(300f, 100f)
        val target = Offset(100f, 600f)
        assertEquals(start, returnArc(start, target, 0f))
        assertEquals(target, returnArc(start, target, 1f))
        val mid = returnArc(start, target, 0.5f)
        val straightMidY = (start.y + target.y) / 2f
        assertTrue(mid.y < straightMidY, "the arc should lift above the straight path")
    }

    @Test
    fun slot_shake_is_two_dp_at_most_and_settles() {
        val samples = (0..100).map { slotShakeOffset(it / 100f) }
        assertTrue(samples.all { abs(it) <= 2f })
        assertEquals(0f, slotShakeOffset(0f))
        assertEquals(0f, slotShakeOffset(1f))
    }

    @Test
    fun lifted_piece_and_invalid_hover_follow_the_board() {
        assertEquals(1.06f, LiftScale)
        assertEquals(0.5f, InvalidHoverAlpha)
        assertEquals(140, InvalidReturnArcMillis)
        assertEquals(120, InvalidReturnShakeMillis)
    }

    @Test
    fun popups_take_the_reward_tier_of_their_event() {
        assertEquals(PopupTier.L, comboTier(2))
        assertEquals(PopupTier.L, comboTier(3))
        assertEquals(PopupTier.XL, comboTier(4))
        assertEquals(PopupTier.M, feedbackTier(FeedbackType.GOOD))
        assertEquals(PopupTier.L, feedbackTier(FeedbackType.EXCELLENT))
        assertEquals(PopupTier.XL, feedbackTier(FeedbackType.UNBELIEVABLE))
    }
}
