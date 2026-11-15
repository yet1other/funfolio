package ge.yet.game.uikit.components.toggle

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
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PaperToggleTest {

    @Test
    fun the_whole_row_toggles_and_commits_at_once() = runComposeUiTest {
        val changes = mutableListOf<Boolean>()
        setContent {
            FunfolioTheme {
                var checked by remember { mutableStateOf(false) }
                PaperToggleRow("Sound", checked, { checked = it; changes += it })
            }
        }

        onNodeWithText("Sound")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertHeightIsAtLeast(48.dp)
            .assertIsOff()
            .performClick()
            .assertIsOn()
        assertEquals(listOf(true), changes)
    }

    @Test
    fun disabled_row_does_not_toggle() = runComposeUiTest {
        var changed = false
        setContent { FunfolioTheme { PaperToggleRow("Sound", checked = true, onCheckedChange = { changed = true }, enabled = false) } }

        onNodeWithText("Sound").assertIsNotEnabled().assertIsOn().performClick()
        assertEquals(false, changed)
    }
}
