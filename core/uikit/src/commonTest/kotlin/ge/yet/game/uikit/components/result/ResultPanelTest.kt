package ge.yet.game.uikit.components.result

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.theme.contrastRatio
import kotlin.test.assertTrue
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

    @Test
    fun a_null_score_draws_no_score_line_and_no_score_semantics() = runComposeUiTest {
        setContent {
            FunfolioTheme {
                ResultPanel(
                    headline = "Checkmate",
                    score = null,
                    detail = "White wins · 34 moves",
                    primaryLabel = "New game",
                    onPrimary = {},
                    secondaryActions = listOf(ResultPanelAction("Review") {}),
                )
            }
        }
        onNodeWithText("Checkmate").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithText("White wins · 34 moves").assertExists()
        // Headline, detail and two button labels; nothing else carries text or a description.
        assertEquals(0, onAllNodes(hasContentDescription("", substring = true)).fetchSemanticsNodes().size)
        assertEquals(
            listOf("Checkmate", "White wins · 34 moves", "New game", "Review"),
            onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
                .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } },
        )
    }

    @Test
    fun two_secondary_actions_share_one_row() = runComposeUiTest {
        setContent { FunfolioTheme { TwoActionPanel(fontScale = 1f) } }
        val review = onNodeWithText("Review").getBoundsInRoot()
        val takeBack = onNodeWithText("Take back").getBoundsInRoot()
        assertEquals(review.top, takeBack.top)
        assertTrue(takeBack.left > review.right, "Take back sits right of Review")
    }

    @Test
    fun two_secondary_actions_stack_at_2x_font_scale() = runComposeUiTest {
        setContent { FunfolioTheme { TwoActionPanel(fontScale = 2f) } }
        val review = onNodeWithText("Review").getBoundsInRoot()
        val takeBack = onNodeWithText("Take back").getBoundsInRoot()
        assertTrue(takeBack.top > review.bottom, "Take back sits below Review")
    }

    @Test
    fun two_secondary_actions_stack_below_280_dp() = runComposeUiTest {
        // 300 dp panel minus 2 × 20 dp padding leaves 260 dp for the actions.
        setContent { FunfolioTheme { TwoActionPanel(fontScale = 1f, width = 300) } }
        val review = onNodeWithText("Review").getBoundsInRoot()
        val takeBack = onNodeWithText("Take back").getBoundsInRoot()
        assertTrue(takeBack.top > review.bottom, "Take back sits below Review")
    }

    @Test
    fun detail_line_and_outlined_stamp_meet_contrast_on_both_panel_surfaces() {
        for (dark in listOf(false, true)) {
            for (placement in ResultPanelPlacement.entries) {
                var colors: Triple<Color, Color, Color>? = null
                runComposeUiTest {
                    setContent {
                        FunfolioTheme(darkTheme = dark) {
                            val panel = resultPanelColor(placement)
                            val detail = MaterialTheme.colorScheme.onSurfaceVariant
                            val stamp = MaterialTheme.colorScheme.primary
                            SideEffect { colors = Triple(panel, detail, stamp) }
                        }
                    }
                    waitForIdle()
                }
                val (panel, detail, stamp) = colors!!
                val where = "${if (dark) "dark" else "light"} $placement"
                assertTrue(contrastRatio(detail, panel) >= 4.5f, "detail on $where: ${contrastRatio(detail, panel)}")
                assertTrue(contrastRatio(stamp, panel) >= 3f, "outlined stamp on $where: ${contrastRatio(stamp, panel)}")
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun TwoActionPanel(fontScale: Float, width: Int = 390) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            ResultPanel(
                headline = "Checkmate",
                score = null,
                primaryLabel = "New game",
                onPrimary = {},
                secondaryActions = listOf(ResultPanelAction("Review") {}, ResultPanelAction("Take back") {}),
                modifier = Modifier.width(width.dp),
            )
        }
    }
}
