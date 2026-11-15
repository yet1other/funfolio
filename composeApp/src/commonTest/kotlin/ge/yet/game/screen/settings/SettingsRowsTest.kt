package ge.yet.game.screen.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.testing.PlatformTest
import ge.yet.game.uikit.components.icon.DarkMode
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SettingsRowsTest : PlatformTest() {

    @Test
    fun toggle_row_is_one_switch_target_that_commits_at_once() = runComposeUiTest {
        val changes = mutableListOf<Boolean>()
        setContent {
            FunfolioTheme(darkTheme = true) {
                var checked by remember { mutableStateOf(false) }
                SettingsToggleRow(DarkMode, "Dark theme", "Use the dark palette", checked) {
                    checked = it
                    changes += it
                }
            }
        }

        onNodeWithText("Dark theme")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertHeightIsAtLeast(48.dp)
            .assertIsOff()
            .performClick()
            .assertIsOn()
        assertEquals(listOf(true), changes)
    }
}
