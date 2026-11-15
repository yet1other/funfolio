package ge.yet.game.uikit.components.button

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The Pressed Paper secondary button: WarmSand in light, DarkSurface in dark.
 * [loading] and [isError] behave as on [PrimaryTerracottaButton].
 */
@Composable
fun SecondaryWarmSandButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    isError: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    PaperButton(
        kind = PaperButtonKind.Secondary,
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        isError = isError,
        interactionSource = interactionSource,
    )
}
