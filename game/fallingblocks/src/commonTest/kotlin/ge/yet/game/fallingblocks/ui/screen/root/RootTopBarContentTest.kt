package ge.yet.game.fallingblocks.ui.screen.root

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RootTopBarContentTest {
    @Test
    fun `top bar shows score and level chips as on the board`() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                FallingBlocksScoreHeader(score = 6_120, level = 3)
            }
        }

        onNodeWithContentDescription("Score 6120").assertIsDisplayed()
        onNodeWithContentDescription("Level 3").assertIsDisplayed()
        onAllNodesWithTag(ScorePillTag).assertCountEquals(2)
        onNodeWithText("Best").assertDoesNotExist()
        onNodeWithText("Next").assertDoesNotExist()

        val header = onNodeWithTag("falling_blocks_score_header").getUnclippedBoundsInRoot()
        assertTrue((header.bottom - header.top).value < 56f, "chips stay inside the title slot")
    }

    @Test
    fun `a long score stays on one line`() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = true) {
                FallingBlocksScoreHeader(score = 12_345_678, level = 12)
            }
        }

        onNodeWithContentDescription("Score 12345678").assertIsDisplayed()
        onNodeWithText("12.3M").assertExists()
        onNodeWithContentDescription("Level 12").assertIsDisplayed()
    }
}
