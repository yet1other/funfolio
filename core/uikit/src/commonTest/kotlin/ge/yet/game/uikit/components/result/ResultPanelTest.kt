package ge.yet.game.uikit.components.result

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ResultPanelTest {

    @Test
    fun panel_has_a_heading_a_spoken_score_and_two_actions() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            FunfolioTheme {
                ResultPanel(
                    headline = "Game over",
                    score = "4.2K",
                    scoreDescription = "Score 4210",
                    primaryLabel = "Play again",
                    onPrimary = { clicks += "primary" },
                    secondaryLabel = "Catalog",
                    onSecondary = { clicks += "secondary" },
                )
            }
        }

        onNodeWithText("Game over").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithContentDescription("Score 4210").assertExists()
        onNodeWithText("Play again").performClick()
        onNodeWithText("Catalog").performClick()
        assertEquals(listOf("primary", "secondary"), clicks)
    }

    @Test
    fun secondary_action_is_optional() = runComposeUiTest {
        setContent { FunfolioTheme { ResultPanel("You win", "2048", "Keep going", {}) } }
        onNodeWithText("Keep going").assertExists()
        onNodeWithText("Catalog").assertDoesNotExist()
    }
}
