package ge.yet.game.uikit.components.button

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The Pressed Paper primary button. Use one per view.
 *
 * @param loading shows a spinner before [text] and ignores clicks; pass the
 *   in-progress label (for example "Starting") as [text].
 * @param isError switches to the Crimson retry style; pass a verb such as "Try again".
 */
@Composable
fun PrimaryTerracottaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    isError: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    PaperButton(
        kind = PaperButtonKind.Primary,
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        isError = isError,
        interactionSource = interactionSource,
    )
}
