package ge.yet.game.chess.ui.a11y

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.ui.chessState
import ge.yet.game.chess.ui.screen.game.ChessScreen
import ge.yet.game.chess.ui.screen.game.ChessScreenTags
import ge.yet.game.chess.ui.screen.game.sheet.MoveListSheet
import kotlin.test.assertFalse
import ge.yet.game.uikit.components.scoresheet.scoreSheetColumns
import kotlin.test.assertEquals
import ge.yet.game.chess.ui.screen.game.sheet.toScoreSheetPly
import ge.yet.game.uikit.components.scoresheet.scoreSheetRows
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChessAccessibilityTest {
    @Test
    fun at_200_percent_type_the_board_keeps_36_dp_cells() = runComposeUiTest {
        setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 2f)) {
                FunfolioTheme(darkTheme = false) {
                    Box(Modifier.size(390.dp, 760.dp)) {
                        ChessScreen(state = chessState(listOf("e4", "e5", "Nf3", "Nc6")), onIntent = {})
                    }
                }
            }
        }
        val board = onNodeWithTag(ChessScreenTags.Board).getUnclippedBoundsInRoot()
        assertTrue((board.right - board.left).value >= 8 * 36f, "board ${board.right - board.left}")
    }

    @Test
    fun the_last_move_is_announced_politely_with_its_san() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(state = chessState(listOf("e4", "e5", "Nf3"), setup = ChessSetup(mode = ChessMode.TWO_PLAYERS)), onIntent = {})
                }
            }
        }
        onNodeWithContentDescription("White knight g1 to f3 (Nf3)")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun each_move_row_is_one_node_read_as_the_move_and_both_plies() = runComposeUiTest {
        val plies = chessState(listOf("e4", "e5", "Nf3")).position!!.plies
        setContent { sheetHost(390.dp, fontScale = 1f) { MoveListSheet(plies = plies, onDismiss = {}) } }
        onNodeWithContentDescription("Move 1, White e4, Black e5").assertExists()
        onNodeWithContentDescription("Move 2, White Nf3").assertExists()
    }

    @Test
    fun at_200_percent_type_the_table_keeps_three_columns() = runComposeUiTest {
        val plies = chessState(listOf("e4", "e5", "Nf3", "Nc6")).position!!.plies
        setContent { sheetHost(390.dp, fontScale = 2f) { MoveListSheet(plies = plies, onDismiss = {}) } }
        onNodeWithContentDescription("Move 2, White Nf3, Black Nc6").assertExists()
    }

    @Test
    fun only_cells_narrower_than_72_dp_fall_back_to_one_column() {
        // A 390 dp phone at 200% type keeps #, White and Black.
        assertFalse(scoreSheetColumns(390.dp, fontScale = 2f).oneColumn)
        assertTrue(scoreSheetColumns(390.dp, fontScale = 2f).cell >= 72.dp)
        // A 320 dp phone at 200%: 320 − 40 − 72 = 208, two cells of 104 dp.
        assertFalse(scoreSheetColumns(320.dp, fontScale = 2f).oneColumn)
        // Only below 72 dp per cell: 250 dp at 200% leaves 69 dp.
        assertTrue(scoreSheetColumns(250.dp, fontScale = 2f).oneColumn)
    }

    @Test
    fun the_sheet_opens_scrolled_to_the_newest_move() = runComposeUiTest {
        // 44 plies of legal moves, picked deterministically.
        val rules = ChessRules.standard()
        val sans = List(44) { ply ->
            val moves = rules.legalMoves()
            val move = moves[(ply * 7) % moves.size]
            rules.toSan(move).also { rules.playUnchecked(move) }
        }
        val plies = chessState(sans).position!!.plies
        setContent { sheetHost(390.dp, fontScale = 1f) { MoveListSheet(plies = plies, onDismiss = {}) } }
        waitForIdle()
        val last = scoreSheetRows(plies.map { it.toScoreSheetPly() }).last()
        assertEquals(22, last.number)
        onNodeWithContentDescription("Move 22, White ${last.first!!.notation}, Black ${last.second!!.notation}").assertIsDisplayed()
    }
}

@Composable
private fun sheetHost(width: Dp, fontScale: Float, content: @Composable () -> Unit) {
    val base = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
        FunfolioTheme(darkTheme = false) {
            Box(Modifier.size(width, 760.dp)) { content() }
        }
    }
}
