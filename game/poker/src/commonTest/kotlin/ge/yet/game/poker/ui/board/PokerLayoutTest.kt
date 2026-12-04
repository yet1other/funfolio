package ge.yet.game.poker.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import ge.yet.game.poker.component.game.store.PokerStore
import ge.yet.game.poker.ui.flopTable
import ge.yet.game.poker.ui.screen.game.PokerRowTags
import ge.yet.game.poker.ui.screen.game.PokerScreen
import ge.yet.game.poker.ui.screen.game.PokerScreenTags
import ge.yet.game.poker.ui.sixSeatTable
import ge.yet.game.poker.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The canvas geometry: one table, rows stacked from the top. Portrait 300 wide: the 288 × 234
 * mat at (6, 4), your hole cards 60 × 84 at y 248. Landscape: the mat fills `W − 12 − 240`,
 * and the 240 dp panel keeps its width while the board shrinks.
 */
@OptIn(ExperimentalTestApi::class)
class PokerLayoutTest {
    @Test
    fun portrait_rows_stack_from_the_top_as_on_the_canvas() = runComposeUiTest {
        setContent { Table(uiState(sixSeatTable()), 300.dp, 620.dp) }
        val mat = bounds(PokerBoardTags.Mat)
        near("mat left", mat.left, 6.dp)
        near("mat top", mat.top, 4.dp)
        near("mat width", mat.right - mat.left, 288.dp)
        near("mat height", mat.bottom - mat.top, 234.dp)
        val card = bounds(PokerBoardTags.HoleCardPrefix + 0)
        near("hole card left", card.left, 10.dp)
        near("hole card top", card.top, 248.dp)
        near("hole card width", card.right - card.left, 60.dp)
        near("hole card height", card.bottom - card.top, 84.dp)
        val plate = bounds(PokerScreenTags.YourPlate)
        near("your plate width", plate.right - plate.left, 146.dp)
        val note = bounds(PokerRowTags.Note)
        val actions = bounds(PokerRowTags.Actions)
        assertTrue(note.top >= card.bottom, "the note under your zone: $note, $card")
        assertTrue(actions.top >= note.bottom, "the actions under the note: $actions, $note")
        assertTrue(actions.bottom <= 620.dp, "the actions on screen: $actions")
        near("actions width", actions.right - actions.left, 288.dp)
    }

    @Test
    fun the_open_raise_panel_sits_between_the_note_and_the_confirm_row() = runComposeUiTest {
        setContent { Table(uiState(flopTable()) { copy(raisePanel = PokerStore.RaisePanel(80)) }, 300.dp, 620.dp) }
        val note = bounds(PokerRowTags.Note)
        val panel = bounds(PokerRowTags.RaisePanel)
        val confirm = bounds(PokerRowTags.Confirm)
        assertTrue(panel.top >= note.bottom && confirm.top >= panel.bottom, "note $note, panel $panel, confirm $confirm")
        assertTrue(panel.bottom - panel.top >= 120.dp - 0.5.dp, "the panel is 120 tall: $panel")
        assertTrue(confirm.bottom <= 620.dp, "the confirm row on screen: $confirm")
    }

    @Test
    fun landscape_keeps_the_240_panel_and_shrinks_the_board() = runComposeUiTest {
        var width by mutableStateOf(620.dp)
        setContent { Table(uiState(sixSeatTable()), width, 248.dp) }
        for (w in listOf(620.dp, 568.dp)) {
            width = w
            waitForIdle()
            val mat = bounds(PokerBoardTags.Mat)
            val zone = bounds(PokerScreenTags.Zone)
            val actions = bounds(PokerRowTags.Actions)
            near("mat width at $w", mat.right - mat.left, w - 12.dp - 240.dp)
            assertTrue(mat.bottom - mat.top <= 236.dp + 0.5.dp, "the mat fits the height at $w: $mat")
            near("panel content left at $w", zone.left, w - 6.dp - 230.dp)
            near("panel content width at $w", zone.right - zone.left, 230.dp)
            near("hole card width at $w", bounds(PokerBoardTags.HoleCardPrefix + 1).let { it.right - it.left }, 60.dp)
            assertTrue(actions.bottom <= 242.dp + 0.5.dp, "the actions on screen at $w: $actions")
            assertTrue(actions.left >= zone.left - 0.5.dp, "the actions in the panel at $w: $actions")
        }
    }

    private fun ComposeUiTest.bounds(tag: String): DpRect = onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun near(name: String, actual: Dp, expected: Dp) =
        assertTrue(abs((actual - expected).value) <= 0.5f, "$name: $actual, canvas $expected")

    @Composable
    private fun Table(state: PokerStore.State, width: Dp, height: Dp) {
        FunfolioTheme(darkTheme = false) {
            Box(Modifier.size(width, height)) { PokerScreen(state = state, onIntent = {}) }
        }
    }
}
