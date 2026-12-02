package ge.yet.game.uikit.components.choice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** How a [ChoiceTile] looks; build one with [ChoiceTileDefaults]. */
@Immutable
data class ChoiceTileStyle(
    val shape: Shape,
    val minHeight: Dp,
    val contentPadding: PaddingValues,
    val textStyle: TextStyle,
    val maxLines: Int,
    val containerColor: Color,
    val selectedContainerColor: Color,
    val contentColor: Color,
    val selectedContentColor: Color,
    /** Drawn around the selected tile only; null draws no border. */
    val selectedBorderColor: Color?,
)

object ChoiceTileDefaults {
    /** The Pressed Paper tile: 48 dp tall, 14 dp corners, a 2 dp primary ring on the selected tile, one line of text. */
    @Composable
    fun paper(): ChoiceTileStyle {
        val scheme = MaterialTheme.colorScheme
        return ChoiceTileStyle(
            shape = RoundedCornerShape(14.dp),
            minHeight = 48.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            textStyle = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            containerColor = scheme.surfaceVariant,
            selectedContainerColor = scheme.primaryContainer,
            contentColor = scheme.onSurfaceVariant,
            selectedContentColor = scheme.onPrimaryContainer,
            selectedBorderColor = scheme.primary,
        )
    }

    /** The compact canvas tile: 44 dp tall, 12 dp corners, 12 sp semibold; the selected tile is filled with the game's mark ink. */
    @Composable
    fun compact(
        containerColor: Color,
        selectedContainerColor: Color,
        selectedContentColor: Color,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
    ): ChoiceTileStyle = ChoiceTileStyle(
        shape = RoundedCornerShape(12.dp),
        minHeight = 44.dp,
        contentPadding = PaddingValues(6.dp),
        textStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
        maxLines = Int.MAX_VALUE,
        containerColor = containerColor,
        selectedContainerColor = selectedContainerColor,
        contentColor = contentColor,
        selectedContentColor = selectedContentColor,
        selectedBorderColor = null,
    )
}

/**
 * One single-choice tile. It is a radio button for accessibility and announces
 * [description] instead of [text] when one is given (for example "Level 3, Club").
 */
@Composable
fun ChoiceTile(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ChoiceTileStyle = ChoiceTileDefaults.paper(),
    description: String? = null,
) {
    val border = style.selectedBorderColor?.takeIf { selected }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = style.minHeight)
            .background(if (selected) style.selectedContainerColor else style.containerColor, style.shape)
            .then(if (border != null) Modifier.border(SelectedBorderWidth, border, style.shape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .padding(style.contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = style.textStyle,
            color = if (selected) style.selectedContentColor else style.contentColor,
            textAlign = TextAlign.Center,
            maxLines = style.maxLines,
        )
    }
}

private val SelectedBorderWidth = 2.dp
