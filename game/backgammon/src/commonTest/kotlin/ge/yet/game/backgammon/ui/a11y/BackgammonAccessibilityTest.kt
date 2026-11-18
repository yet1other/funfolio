package ge.yet.game.backgammon.ui.a11y

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.backgammon.component.game.store.BackgammonStore
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonSide.BLACK
import ge.yet.game.backgammon.ui.MidBoard
import ge.yet.game.backgammon.ui.canvasBoard
import ge.yet.game.backgammon.ui.move
import ge.yet.game.backgammon.ui.screen.game.BackgammonScreen
import ge.yet.game.backgammon.ui.screen.game.BackgammonScreenTags
import ge.yet.game.backgammon.ui.selecting
import ge.yet.game.backgammon.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class BackgammonAccessibilityTest {
    private val lastTurn = listOf(move(BLACK, 12, 17, 5), move(BLACK, 17, 20, 3))

    @Test
    fun points_the_bar_trays_and_dice_read_as_the_brief_says() = runComposeUiTest {
        val state = uiState(MidBoard, dice = BackgammonDice(5, 3), lastTurn = lastTurn).selecting(13)
        setContent { Table(state) }
        onNodeWithContentDescription("Point 13, 3 white checkers, selected").assertExists()
        onNodeWithContentDescription("Point 7, empty").assertExists()
        onNodeWithContentDescription("Point 17, 3 black checkers, last move").assertExists()
        onNodeWithContentDescription("Point 8, 1 white checker, legal target").assertExists()
        onNodeWithContentDescription("Point 10, empty, legal target").assertExists()
        onNodeWithContentDescription("Bar, empty").assertExists()
        onNodeWithContentDescription("White borne off, 0").assertExists()
        onNodeWithContentDescription("Dice 5 and 3, 0 used").assertExists()
    }

    @Test
    fun the_bar_bear_off_and_moves_are_described() = runComposeUiTest {
        val board = canvasBoard(
            white = mapOf(6 to 3, 5 to 3, 4 to 2, 3 to 2, 2 to 1, 1 to 1),
            black = mapOf(12 to 3, 17 to 4, 19 to 3, 20 to 2, 22 to 2),
            blackBar = 1,
        )
        val state = uiState(board, dice = BackgammonDice(6, 4), moves = listOf(6 to 4)).selecting(6)
        setContent { Table(state) }
        onNodeWithContentDescription("Bar, 1 black checker").assertExists()
        onNodeWithContentDescription("White borne off, 3, legal target").assertExists()
        onNodeWithContentDescription("Dice 6 and 4, 1 used").assertExists()
        // The newest move is announced politely.
        onNodeWithContentDescription("White 6 to 2")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun at_200_percent_type_the_rows_wrap_and_the_board_keeps_its_size() = runComposeUiTest {
        val state = uiState(MidBoard, lastTurn = lastTurn)
        var board = 0f to 0f
        setContent { Table(state, fontScale = 2f) }
        val bounds = onNodeWithTag(BackgammonScreenTags.Board).getUnclippedBoundsInRoot()
        board = (bounds.right - bounds.left).value to (bounds.bottom - bounds.top).value
        // 300 × 568: p = 30, so the board is 12 × 30 + 28 tall, with two 20 dp tray rows and the 12 dp overhang each way.
        assertEquals(300f, board.first, 0.5f)
        assertEquals(12 * 30f + 28f + 40f + 24f, board.second, 0.5f)
        // The opponent row wrapped instead of squeezing the board.
        val row = onNodeWithTag(BackgammonScreenTags.OpponentRow).getUnclippedBoundsInRoot()
        assertTrue((row.bottom - row.top) > 34.dp, "opponent row ${row.bottom - row.top}")
        assertEquals(row.bottom - 12.dp, bounds.top, "the board starts right under the opponent row")
    }

    @Composable
    private fun Table(state: BackgammonStore.State, fontScale: Float = 1f, width: Dp = 300.dp, height: Dp = 568.dp) {
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(width, height)) { BackgammonScreen(state = state, onIntent = {}) }
            }
        }
    }
}
