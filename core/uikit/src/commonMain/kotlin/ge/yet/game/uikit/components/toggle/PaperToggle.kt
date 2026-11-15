package ge.yet.game.uikit.components.toggle

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.components.modifier.focusRing
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.StoneGray

val PaperToggleTrackWidth: Dp = 52.dp
val PaperToggleTrackHeight: Dp = 32.dp

/** Minimum height of a toggle row, so the whole row is the touch target. */
val PaperToggleRowMinHeight: Dp = 48.dp

/**
 * A Pressed Paper toggle row: the [label] on the start side and a 52×32 track
 * on the end side. The whole row is one toggleable target of at least 48 dp.
 *
 * The toggle commits at once and has no loading or error state. A failed save
 * shows a text line below the row, which the caller draws.
 */
@Composable
fun PaperToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = PaperToggleRowMinHeight)
            .toggleable(
                value = checked,
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke(this)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else StoneGray,
            modifier = Modifier.weight(1f),
        )
        PaperToggleTrack(checked = checked, enabled = enabled, interactionSource = source)
    }
}

/**
 * The 52×32 track and thumb alone, without input handling. [PaperToggleRow]
 * owns the toggleable semantics; use the track directly only inside a parent
 * that is itself toggleable.
 */
@Composable
fun PaperToggleTrack(
    checked: Boolean,
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val paper = LocalFunfolioColors.current
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val trackShape = RoundedCornerShape(PaperToggleTrackHeight / 2)

    val trackColor = when {
        !enabled -> paper.primaryDisabled
        checked -> scheme.primary
        pressed -> paper.secondaryPressed
        else -> scheme.secondary
    }
    val thumbSize = when {
        pressed && enabled -> 26.dp
        checked || !enabled -> 24.dp
        else -> 20.dp
    }
    val thumbColor = when {
        !enabled -> Ivory
        checked -> scheme.onPrimary
        pressed -> Ivory
        else -> StoneGray
    }
    val thumbStart = if (checked) PaperToggleTrackWidth - thumbSize - 4.dp else (PaperToggleTrackHeight - thumbSize) / 2

    val animatedTrack by animateColorAsState(trackColor, MotionTokens.Tap.spec(reduced), label = "track")
    val animatedStart by animateDpAsState(thumbStart, MotionTokens.Tap.spec(reduced), label = "thumbStart")
    val animatedSize by animateDpAsState(thumbSize, MotionTokens.Tap.spec(reduced), label = "thumbSize")

    Box(
        modifier = modifier
            .size(PaperToggleTrackWidth, PaperToggleTrackHeight)
            .focusRing(interactionSource, trackShape)
            .background(animatedTrack, trackShape)
            .border(
                BorderStroke(1.5.dp, if (!checked && enabled && !pressed) StoneGray else animatedTrack),
                trackShape,
            ),
    ) {
        Box(
            modifier = Modifier
                .offset(x = animatedStart, y = (PaperToggleTrackHeight - animatedSize) / 2)
                .size(animatedSize)
                .background(thumbColor, CircleShape),
        )
    }
}
