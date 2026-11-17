package ge.yet.game.chess.ui.a11y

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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.ui.chessState
import ge.yet.game.chess.ui.screen.game.ChessScreen
import ge.yet.game.chess.ui.screen.game.ChessScreenTags
import ge.yet.game.chess.ui.screen.game.MoveListSheet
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
    fun at_large_type_the_move_list_is_one_column() = runComposeUiTest {
        val plies = chessState(listOf("e4", "e5", "Nf3")).position!!.plies
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) { MoveListSheet(plies = plies, largeType = true, onDismiss = {}) }
            }
        }
        waitForIdle()
        // One ply per line: "1. e4", "1… e5", "2. Nf3".
        onNodeWithText("1. e4").assertExists()
        onNodeWithText("1… e5").assertExists()
        onNodeWithText("2. Nf3").assertExists()
    }
}
