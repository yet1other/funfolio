package ge.yet.game.uikit.components.button

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * The Pressed Paper primary button. Use one per view.
 *
 * @param loading shows a spinner before [text] and ignores clicks; pass the
 *   in-progress label (for example "Starting") as [text].
 * @param isError switches to the Crimson retry style; pass a verb such as "Try again".
 * @param leadingIcon drawn before [text] in the label color, for example an ad marker.
 * @param contentDescription replaces the spoken label when the icon adds meaning.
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
    leadingIcon: (@Composable (tint: Color) -> Unit)? = null,
    contentDescription: String? = null,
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
        leadingIcon = leadingIcon,
        contentDescription = contentDescription,
    )
}
