package ge.yet.game.uikit.components.result

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The result panel over a board must take its own taps (owner report: New game did
 * nothing in Backgammon, Checkers and Dominoes) while the board under it takes none.
 */
class ResultOverBoardTest {

    @Test
    fun the_panel_takes_taps_and_the_board_under_it_takes_none() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            FunfolioTheme {
                Box(Modifier.size(360.dp, 640.dp)) {
                    Box(Modifier.fillMaxSize().testTag("board").clickable { clicks += "board" })
                    ResultOverBoard {
                        ResultPanel(
                            headline = "You win",
                            score = null,
                            primaryLabel = "New game",
                            onPrimary = { clicks += "new game" },
                            placement = ResultPanelPlacement.OverBoard,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }

        onNodeWithText("New game").performClick()
        // A real finger moves a little between down and up.
        onNodeWithText("New game").performTouchInput {
            down(center)
            moveBy(Offset(3f, 2f))
            moveBy(Offset(-2f, 1f))
            up()
        }
        onNodeWithTag("board").performTouchInput { click(Offset(20f, 20f)) }

        assertEquals(listOf("new game", "new game"), clicks)
    }
}
