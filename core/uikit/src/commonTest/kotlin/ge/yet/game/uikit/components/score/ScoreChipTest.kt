package ge.yet.game.uikit.components.score

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ScoreChipTest {

    @Test
    fun abbreviated_value_is_spoken_in_full() = runComposeUiTest {
        setContent { FunfolioTheme { ScoreChip("Score", ScoreChipValue.Shown(1_250)) } }

        onNodeWithContentDescription("Score 1250").assertHeightIsAtLeast(56.dp)
        onNodeWithText("1.2K", useUnmergedTree = true).assertExists()
    }

    @Test
    fun increment_shows_its_delta() = runComposeUiTest {
        setContent { FunfolioTheme { ScoreChip("Score", ScoreChipValue.Shown(4_330, increment = 120)) } }
        onNodeWithText("+120", useUnmergedTree = true).assertExists()
    }

    @Test
    fun empty_best_shows_a_dash() = runComposeUiTest {
        setContent { FunfolioTheme { ScoreChip("Best", ScoreChipValue.Empty) } }
        onNodeWithText(EmptyNumeral, useUnmergedTree = true).assertExists()
        onNodeWithContentDescription("Best").assertExists()
    }

    @Test
    fun loading_shows_a_skeleton_instead_of_a_number() = runComposeUiTest {
        setContent { FunfolioTheme { ScoreChip("Best", ScoreChipValue.Loading) } }
        onNodeWithTag(ScoreChipSkeletonTag, useUnmergedTree = true).assertExists()
        onNodeWithText(EmptyNumeral, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun not_saved_value_carries_its_reason() = runComposeUiTest {
        setContent { FunfolioTheme(darkTheme = true) { ScoreChip("Best", ScoreChipValue.NotSaved(9_870, "not saved")) } }
        onNodeWithContentDescription("Best 9870, not saved").assertExists()
    }
}
