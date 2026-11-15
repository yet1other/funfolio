package ge.yet.game.uikit.components.button

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.components.modifier.PressedIconScale
import ge.yet.game.uikit.components.modifier.focusRing
import ge.yet.game.uikit.components.modifier.pressIn
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.StoneGray

/**
 * The Pressed Paper icon button: a 48 dp circle.
 *
 * [contentDescription] is required because the button has no visible label.
 * This is for game and sheet controls. The host frame's Back and Settings keep
 * [IconCircleButton] and do not take this style.
 */
@Composable
fun PaperIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    isError: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scheme = MaterialTheme.colorScheme
    val paper = LocalFunfolioColors.current
    val container = when {
        !enabled -> scheme.secondary.copy(alpha = 0.6f)
        isError -> scheme.errorContainer
        pressed -> paper.secondaryPressed
        else -> scheme.secondary
    }
    val content = when {
        !enabled -> StoneGray
        isError -> if (paper.isDark) scheme.onErrorContainer else scheme.error
        else -> scheme.onSurface
    }
    Box(
        modifier = modifier
            .size(PaperIconButtonSize)
            .pressIn(source, PressedIconScale)
            .focusRing(source, CircleShape)
            .clip(CircleShape)
            .background(container, CircleShape)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = content,
                trackColor = paper.secondaryPressed,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        }
    }
}

val PaperIconButtonSize = 48.dp
