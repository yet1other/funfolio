package ge.yet.game.uikit.components.dialog

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PaperDialogTest {

    @Test
    fun destructive_dialog_confirms_with_its_verb() = runComposeUiTest {
        var confirmed = 0
        var dismissed = 0
        setContent {
            FunfolioTheme {
                PaperDialog(
                    title = "Delete all game data?",
                    text = "You cannot undo this.",
                    confirmLabel = "Delete",
                    onConfirm = { confirmed++ },
                    dismissLabel = "Cancel",
                    onDismiss = { dismissed++ },
                    destructive = true,
                )
            }
        }

        onNodeWithText("Delete all game data?").assertExists()
        onNodeWithText("Delete").assertIsEnabled().performClick()
        onNodeWithText("Cancel").performClick()
        assertEquals(1, confirmed)
        assertEquals(1, dismissed)
    }

    @Test
    fun progress_locks_both_actions_and_error_replaces_the_body() = runComposeUiTest {
        setContent {
            FunfolioTheme {
                PaperDialog(
                    title = "Delete all game data?",
                    text = "You cannot undo this.",
                    confirmLabel = "Delete",
                    onConfirm = {},
                    dismissLabel = "Cancel",
                    onDismiss = {},
                    inProgress = true,
                    errorMessage = "Could not delete.",
                )
            }
        }

        onNodeWithText("Delete", useUnmergedTree = true).assertExists()
        onNodeWithText("Cancel").assertIsNotEnabled()
        onNodeWithText("Could not delete.").assertExists()
        onNodeWithText("You cannot undo this.").assertDoesNotExist()
    }
}
