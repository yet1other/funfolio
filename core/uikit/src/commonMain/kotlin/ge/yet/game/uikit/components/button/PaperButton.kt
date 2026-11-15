package ge.yet.game.uikit.components.button

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.components.modifier.focusRing
import ge.yet.game.uikit.components.modifier.pressIn
import ge.yet.game.uikit.theme.LocalFunfolioColors

/** Height of Pressed Paper primary and secondary buttons. */
val PaperButtonHeight: Dp = 52.dp

/** Container and content colors of one button state. */
@Immutable
internal data class PaperButtonColors(
    val container: Color,
    val content: Color,
    val border: Color = Color.Transparent,
)

internal enum class PaperButtonKind { Primary, Secondary }

@Composable
internal fun paperButtonColors(
    kind: PaperButtonKind,
    enabled: Boolean,
    pressed: Boolean,
    isError: Boolean,
): PaperButtonColors {
    val scheme = MaterialTheme.colorScheme
    val paper = LocalFunfolioColors.current
    return when (kind) {
        PaperButtonKind.Primary -> when {
            !enabled -> PaperButtonColors(paper.primaryDisabled, scheme.onPrimary.copy(alpha = 0.6f))
            isError -> PaperButtonColors(scheme.error, scheme.onError)
            pressed -> PaperButtonColors(paper.primaryPressed, scheme.onPrimary)
            else -> PaperButtonColors(scheme.primary, scheme.onPrimary)
        }
        PaperButtonKind.Secondary -> when {
            !enabled -> PaperButtonColors(scheme.secondary.copy(alpha = 0.6f), scheme.onSecondary.copy(alpha = 0.45f))
            isError && paper.isDark -> PaperButtonColors(scheme.errorContainer, scheme.onErrorContainer)
            isError -> PaperButtonColors(scheme.secondary, scheme.error, border = scheme.error)
            pressed -> PaperButtonColors(paper.secondaryPressed, scheme.onSecondary)
            else -> PaperButtonColors(scheme.secondary, scheme.onSecondary)
        }
    }
}

/**
 * Shared body of [PrimaryTerracottaButton] and [SecondaryWarmSandButton]:
 * 52 dp tall, md 14 corners, a 15 sp medium label, the press-in and the focus
 * ring. While [loading], a spinner leads the label and clicks are ignored.
 */
@Composable
internal fun PaperButton(
    kind: PaperButtonKind,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    loading: Boolean,
    isError: Boolean,
    interactionSource: MutableInteractionSource?,
    leadingIcon: (@Composable (tint: Color) -> Unit)? = null,
    contentDescription: String? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val colors = paperButtonColors(kind, enabled, pressed, isError)
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = PaperButtonHeight, minWidth = PaperButtonHeight)
            .pressIn(source)
            .focusRing(source, shape)
            .clip(shape)
            .background(colors.container, shape)
            .border(BorderStroke(1.5.dp, colors.border), shape)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!loading && leadingIcon != null) {
            leadingIcon(colors.content)
        }
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = colors.content,
                trackColor = colors.content.copy(alpha = 0.35f),
                strokeWidth = 2.dp,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // On the label itself, so it replaces the text instead of being read after it.
            modifier = if (contentDescription != null) {
                Modifier.semantics { this.contentDescription = contentDescription }
            } else {
                Modifier
            },
        )
    }
}
