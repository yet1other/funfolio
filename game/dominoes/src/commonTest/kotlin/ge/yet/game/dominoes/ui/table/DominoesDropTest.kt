package ge.yet.game.dominoes.ui.table

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.dominoes.component.game.store.DominoesStore.Intent
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.ui.screen.game.DominoesScreen
import ge.yet.game.dominoes.ui.screen.game.DominoesScreenTags
import ge.yet.game.dominoes.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A dragged tile drops at the nearest legal end without aim, cancels off the mat and is refused on a wrong end. */
@OptIn(ExperimentalTestApi::class)
class DominoesDropTest {
    private val both = LineEnd.entries
    private val layout = DominoesLineLayout.layout(LineOfPlay.EMPTY.place(t(6, 4), 0, LineEnd.RIGHT), 288f, 324f)

    /** The hand starts 24 dp below the mat. */
    private val hand = Rect(0f, 348f, 288f, 420f)

    /** The finger position that puts the drop point [offset] from the slot of [end]. */
    private fun fingerNear(end: LineEnd, offset: Offset) =
        layout.slot(end, t(6, 4)).center + offset + Offset(0f, LineLayout.DRAG_LIFT_DP / 2f)

    @Test
    fun a_drop_anywhere_on_the_mat_goes_to_the_nearer_legal_end() {
        for (end in both) {
            for (y in listOf(-135f, -60f, 60f, 135f)) {
                assertEquals(end, layout.dropEnd(fingerNear(end, Offset(0f, y)), t(6, 4), both, hand), "$end, $y dp")
            }
        }
    }

    @Test
    fun aiming_with_the_finger_or_with_the_lifted_tile_both_work() {
        for (end in both) {
            val slot = layout.slot(end, t(6, 4)).center
            assertEquals(end, layout.dropEnd(slot, t(6, 4), both, hand))
            assertEquals(end, layout.dropEnd(slot + Offset(0f, LineLayout.DRAG_LIFT_DP), t(6, 4), both, hand))
        }
    }

    @Test
    fun only_the_legal_end_attracts_even_for_a_drop_right_on_the_other_one() {
        val middle = Offset(144f, 162f + 60f)
        for (end in both) {
            val other = both.first { it != end }
            assertEquals(end, layout.dropEnd(middle, t(6, 4), listOf(end), hand))
            assertEquals(end, layout.dropEnd(fingerNear(other, Offset.Zero), t(6, 4), listOf(end), hand))
        }
        assertEquals(LineEnd.LEFT, layout.dropEnd(fingerNear(LineEnd.LEFT, Offset(0f, 60f)), t(5, 0), emptyList(), hand))
    }

    @Test
    fun a_drop_on_or_below_the_hand_cancels_and_one_past_the_mat_plays() {
        assertNull(layout.dropEnd(Offset(144f, 348f), t(6, 4), both, hand), "the hand's top edge")
        assertNull(layout.dropEnd(Offset(144f, 500f), t(6, 4), both, hand), "below the hand")
        assertEquals(LineEnd.LEFT, layout.dropEnd(Offset(-30f, 162f), t(6, 4), both, hand))
        assertEquals(LineEnd.RIGHT, layout.dropEnd(Offset(250f, -120f), t(6, 4), both, hand))
    }

    @Test
    fun a_quick_throw_released_over_the_hand_plays_and_a_slow_one_does_not() = runComposeUiTest {
        val intents = mutableListOf<Intent>()
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(300.dp, 568.dp)) { DominoesScreen(state = uiState(), onIntent = { intents += it }) }
            }
        }
        val tile = onNodeWithContentDescription("Your tile 6 and 3, playable on the right end")
        for (stepMillis in listOf(200L, 8L)) {
            assertEquals(emptyList(), intents.filterIsInstance<Intent.Drop>())
            tile.performTouchInput {
                down(center)
                repeat(4) { moveBy(Offset(0f, -8f * density), delayMillis = stepMillis) }
                up()
            }
            waitForIdle()
        }
        assertEquals(listOf(Intent.Drop(t(6, 3), LineEnd.RIGHT)), intents.filterIsInstance<Intent.Drop>())
    }

    @Test
    fun dragging_a_hand_tile_near_its_end_plays_it_and_back_over_the_hand_does_not() = runComposeUiTest {
        val intents = mutableListOf<Intent>()
        val state = uiState()
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(300.dp, 568.dp)) { DominoesScreen(state = state, onIntent = { intents += it }) }
            }
        }
        val mat = bounds(DominoesScreenTags.Mat)
        val line = DominoesLineLayout.layout(state.round!!.line, mat.width / density.density, mat.height / density.density)
        val slot = mat.topLeft + line.slot(LineEnd.RIGHT, t(6, 3)).center * density.density

        dragTile(to = bounds(DominoesScreenTags.Hand).center)
        assertEquals(emptyList(), intents.filterIsInstance<Intent.Drop>())

        // 60 dp from the slot, towards the middle of the mat: outside its 44 dp tap target.
        val inward = mat.center - slot
        dragTile(to = slot + inward / inward.getDistance() * (60f * density.density))
        assertEquals(listOf(Intent.Drop(t(6, 3), LineEnd.RIGHT)), intents.filterIsInstance<Intent.Drop>())
    }

    private fun ComposeUiTest.bounds(tag: String): Rect = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun ComposeUiTest.dragTile(to: Offset) {
        val tile = onNodeWithContentDescription("Your tile 6 and 3, playable on the right end")
        val origin = tile.fetchSemanticsNode().boundsInRoot.topLeft
        tile.performTouchInput {
            down(center)
            moveTo(center - Offset(0f, 40f * density))
            moveTo(to - origin)
            up()
        }
        waitForIdle()
    }
}
