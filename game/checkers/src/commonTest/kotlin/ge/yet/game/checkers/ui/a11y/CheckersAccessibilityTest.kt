package ge.yet.game.checkers.ui.a11y

import kotlin.test.assertFalse
import ge.yet.game.checkers.ui.screen.game.sheet.toScoreSheetPly
import ge.yet.game.uikit.components.scoresheet.scoreSheetRows
import ge.yet.game.uikit.components.scoresheet.scoreSheetColumns
import ge.yet.game.checkers.ui.screen.game.sheet.MoveListSheet
import ge.yet.game.checkers.domain.rules.CheckersRules
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.ui.checkersState
import ge.yet.game.checkers.ui.screen.game.CheckersScreen
import ge.yet.game.checkers.ui.screen.game.CheckersScreenTags
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CheckersAccessibilityTest {
    @Test
    fun at_200_percent_type_the_board_keeps_36_dp_cells() = runComposeUiTest {
        setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 2f)) {
                FunfolioTheme(darkTheme = false) {
                    Box(Modifier.size(390.dp, 760.dp)) { CheckersScreen(state = checkersState(listOf("c3-d4", "f6-g5")), onIntent = {}) }
                }
            }
        }
        val board = onNodeWithTag(CheckersScreenTags.Board).getUnclippedBoundsInRoot()
        assertTrue((board.right - board.left).value >= 8 * 36f, "board ${board.right - board.left}")
    }

    @Test
    fun the_last_move_is_announced_politely() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    CheckersScreen(state = checkersState(listOf("c3-d4"), setup = CheckersSetup(mode = CheckersMode.TWO_PLAYERS)), onIntent = {})
                }
            }
        }
        onNodeWithContentDescription("White man c3-d4")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun each_move_row_is_one_node_read_as_the_move_and_both_plies() = runComposeUiTest {
        val plies = checkersState(listOf("c3-d4", "f6-e5", "d4:f6")).position!!.plies
        setContent { movesHost(fontScale = 1f) { MoveListSheet(plies = plies, onDismiss = {}) } }
        onNodeWithContentDescription("Move 1, White c3-d4, Black f6-e5").assertExists()
        onNodeWithContentDescription("Move 2, White d4:f6").assertExists()
    }

    @Test
    fun at_200_percent_type_the_table_keeps_three_columns() = runComposeUiTest {
        val plies = checkersState(listOf("c3-d4", "f6-e5")).position!!.plies
        setContent { movesHost(fontScale = 2f) { MoveListSheet(plies = plies, onDismiss = {}) } }
        onNodeWithContentDescription("Move 1, White c3-d4, Black f6-e5").assertExists()
        assertFalse(scoreSheetColumns(390.dp, fontScale = 2f).oneColumn)
        assertTrue(scoreSheetColumns(250.dp, fontScale = 2f).oneColumn)
    }

    @Test
    fun the_sheet_opens_scrolled_to_the_newest_move() = runComposeUiTest {
        // At least 40 plies of legal moves, picked deterministically (the first stride whose game lasts that long).
        val moves = (1..30).asSequence().map { stride ->
            val rules = CheckersRules.standard()
            buildList {
                while (size < 44 && rules.outcome() == null) {
                    val legal = rules.legalMoves()
                    val move = legal[(size * stride) % legal.size]
                    add(move.notation)
                    rules.doMove(move)
                }
            }
        }.first { it.size >= 40 }
        val plies = checkersState(moves).position!!.plies
        setContent { movesHost(fontScale = 1f) { MoveListSheet(plies = plies, onDismiss = {}) } }
        waitForIdle()
        val last = scoreSheetRows(plies.map { it.toScoreSheetPly() }).last()
        val black = last.second
        val description = if (black != null) {
            "Move ${last.number}, White ${last.first!!.notation}, Black ${black.notation}"
        } else {
            "Move ${last.number}, White ${last.first!!.notation}"
        }
        assertTrue(plies.size >= 40, "plies ${plies.size}")
        onNodeWithContentDescription(description).assertIsDisplayed()
    }
}

@Composable
private fun movesHost(fontScale: Float, content: @Composable () -> Unit) {
    val base = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
        FunfolioTheme(darkTheme = true) {
            Box(Modifier.size(390.dp, 760.dp)) { content() }
        }
    }
}
