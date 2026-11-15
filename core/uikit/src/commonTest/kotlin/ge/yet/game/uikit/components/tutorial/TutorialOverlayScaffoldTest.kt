package ge.yet.game.uikit.components.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TutorialOverlayScaffoldTest {

    @Test
    fun skip_is_a_48dp_target_in_the_game_supplied_slot() = runComposeUiTest {
        var skipped = 0
        setContent {
            FunfolioTheme {
                TutorialOverlayScaffold(
                    spotlights = listOf(Rect(40f, 40f, 136f, 136f)),
                    fingerPath = listOf(Offset(60f, 60f), Offset(120f, 120f)),
                    skip = {
                        TutorialSkipButton("Skip", { skipped++ }, Modifier.align(Alignment.BottomEnd))
                    },
                )
            }
        }

        onNodeWithTag(TutorialScrimTag).assertExists()
        onNodeWithText("Skip").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).performClick()
        assertEquals(1, skipped)
    }

    @Test
    fun finger_moves_along_the_path_by_segment() {
        val path = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(10f, 10f))
        assertEquals(Offset(0f, 0f), pointAlong(path, 0f))
        assertEquals(Offset(10f, 0f), pointAlong(path, 0.5f))
        assertEquals(Offset(10f, 5f), pointAlong(path, 0.75f))
        assertEquals(Offset(10f, 10f), pointAlong(path, 1f))
        assertEquals(Offset(10f, 10f), pointAlong(path, 3f))
    }
}
