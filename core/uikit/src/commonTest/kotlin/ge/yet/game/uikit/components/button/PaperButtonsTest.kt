package ge.yet.game.uikit.components.button

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.components.icon.Restart
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PaperButtonsTest {

    private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val showsProgress = SemanticsMatcher.expectValue(
        SemanticsProperties.ProgressBarRangeInfo,
        ProgressBarRangeInfo.Indeterminate,
    )

    @Test
    fun primary_button_clicks_and_is_a_48dp_button() = runComposeUiTest {
        var clicks = 0
        setContent { FunfolioTheme(darkTheme = false) { PrimaryTerracottaButton("Play again", { clicks++ }) } }

        onNodeWithText("Play again", useUnmergedTree = false)
            .assert(isButton)
            .assertIsEnabled()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun disabled_primary_button_ignores_clicks() = runComposeUiTest {
        var clicks = 0
        setContent { FunfolioTheme { PrimaryTerracottaButton("Play again", { clicks++ }, enabled = false) } }

        onNodeWithText("Play again").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun loading_button_shows_progress_and_ignores_clicks() = runComposeUiTest {
        var clicks = 0
        setContent { FunfolioTheme { SecondaryWarmSandButton("Saving", { clicks++ }, loading = true) } }

        onNodeWithText("Saving").assertIsNotEnabled().performClick()
        onNode(showsProgress, useUnmergedTree = true).assertExists()
        assertEquals(0, clicks)
    }

    @Test
    fun error_buttons_stay_clickable_in_both_modes() = runComposeUiTest {
        var clicks = 0
        setContent {
            FunfolioTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    PrimaryTerracottaButton("Try again", { clicks++ }, isError = true)
                    SecondaryWarmSandButton("Retry", { clicks++ }, isError = true)
                }
            }
        }

        onNodeWithText("Try again").assertIsEnabled().performClick()
        onNodeWithText("Retry").assertIsEnabled().performClick()
        assertEquals(2, clicks)
    }

    @Test
    fun a_custom_label_replaces_the_visible_text_once() = runComposeUiTest {
        setContent {
            FunfolioTheme {
                PrimaryTerracottaButton(
                    text = "Continue (4)",
                    onClick = {},
                    leadingIcon = { tint -> androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier) },
                    contentDescription = "Continue (4), Advertisement",
                )
            }
        }

        onNode(isButton).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.ContentDescription,
                listOf("Continue (4), Advertisement"),
            ),
        )
    }

    @Test
    fun icon_button_has_its_description_and_a_48dp_target() = runComposeUiTest {
        var clicks = 0
        setContent { FunfolioTheme { PaperIconButton(Restart, "Restart", { clicks++ }) } }

        onNodeWithContentDescription("Restart")
            .assert(isButton)
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun disabled_icon_button_is_not_enabled() = runComposeUiTest {
        setContent { FunfolioTheme { PaperIconButton(Restart, "Restart", {}, enabled = false) } }
        onNodeWithContentDescription("Restart").assertIsNotEnabled()
    }
}
