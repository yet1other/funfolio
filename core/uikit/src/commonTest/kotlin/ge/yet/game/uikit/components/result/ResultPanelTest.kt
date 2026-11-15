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
import androidx.compose.ui.unit.sp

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

    @Test
    fun score_display_stops_growing_at_1_6x_font_scale() = runComposeUiTest {
        var capped: androidx.compose.ui.text.TextStyle? = null
        val base = androidx.compose.ui.text.TextStyle(fontSize = 56.sp, lineHeight = 60.sp)
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density = 2f, fontScale = 2f),
            ) {
                val style = cappedScoreStyle(base)
                androidx.compose.runtime.SideEffect { capped = style }
            }
        }
        // At 2x the 56 sp numeral renders as 56 * 1.6 = 89.6 effective sp: 44.8 sp scaled by 2.
        assertEquals(56f * ScoreDisplayMaxFontScale / 2f, capped!!.fontSize.value, 0.01f)
    }

    @Test
    fun score_display_is_untouched_below_the_cap() = runComposeUiTest {
        var result: androidx.compose.ui.text.TextStyle? = null
        val base = androidx.compose.ui.text.TextStyle(fontSize = 56.sp)
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density = 2f, fontScale = 1.3f),
            ) {
                val style = cappedScoreStyle(base)
                androidx.compose.runtime.SideEffect { result = style }
            }
        }
        assertEquals(56f, result!!.fontSize.value, 0.01f)
    }
}
