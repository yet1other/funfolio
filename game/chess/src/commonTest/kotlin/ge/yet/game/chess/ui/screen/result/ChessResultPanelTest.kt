package ge.yet.game.chess.ui.screen.result

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import ge.yet.game.chess.component.result.ChessResultKind
import ge.yet.game.chess.component.result.ChessResultSnapshot
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChessResultPanelTest {

    @Test
    fun the_panel_has_no_score_line_a_detail_line_and_the_outlined_level_stamp() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            FunfolioTheme(darkTheme = true) {
                ChessResultPanel(
                    snapshot = snapshot(newBestLevel = 3),
                    onNewGame = { clicks += "new" },
                    onReview = { clicks += "review" },
                )
            }
        }

        onNodeWithText("Checkmate").assertExists()
        onNodeWithText("White wins · 34 moves").assertExists()
        // No score line in any notation.
        onNodeWithText("1–0").assertDoesNotExist()
        onNodeWithContentDescription("1–0").assertDoesNotExist()
        // The stamp alone, announced once by its label.
        onNodeWithContentDescription("Level 3 beaten").assertExists()
        onNodeWithText("Take back").assertDoesNotExist()
        onNodeWithText("New game").performClick()
        onNodeWithText("Review").performClick()
        assertEquals(listOf("new", "review"), clicks)
    }

    @Test
    fun no_stamp_without_a_new_best_level() = runComposeUiTest {
        setContent {
            FunfolioTheme {
                ChessResultPanel(snapshot = snapshot(newBestLevel = null), onNewGame = {}, onReview = {})
            }
        }
        onNodeWithContentDescription("Level", substring = true).assertDoesNotExist()
    }

    private fun snapshot(newBestLevel: Int?) = ChessResultSnapshot(
        gameId = 1,
        kind = ChessResultKind.CHECKMATE,
        whiteWon = true,
        moves = 34,
        vsAi = true,
        playerWon = true,
        aiLevel = 3,
        hintsUsed = 0,
        newBestLevel = newBestLevel,
    )
}
