package ge.yet.game.checkers.ui.screen.result

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import ge.yet.game.checkers.component.result.CheckersResultKind
import ge.yet.game.checkers.component.result.CheckersResultSnapshot
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CheckersResultPanelTest {

    @Test
    fun the_panel_has_no_score_line_a_detail_line_and_the_outlined_level_stamp() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            FunfolioTheme(darkTheme = true) {
                CheckersResultPanel(
                    snapshot = snapshot(newBestLevel = 3),
                    onNewGame = { clicks += "new" },
                    onReview = { clicks += "review" },
                )
            }
        }

        onNodeWithText("Win").assertExists()
        onNodeWithText("White wins · 28 moves").assertExists()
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
                CheckersResultPanel(snapshot = snapshot(newBestLevel = null), onNewGame = {}, onReview = {})
            }
        }
        onNodeWithContentDescription("Level", substring = true).assertDoesNotExist()
    }

    private fun snapshot(newBestLevel: Int?) = CheckersResultSnapshot(
        gameId = 1,
        kind = CheckersResultKind.NO_MOVES,
        whiteWon = true,
        moves = 28,
        vsAi = true,
        playerWon = true,
        aiLevel = 3,
        hintsUsed = 0,
        newBestLevel = newBestLevel,
    )
}
