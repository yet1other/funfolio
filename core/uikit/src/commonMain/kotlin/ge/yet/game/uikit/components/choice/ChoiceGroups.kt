package ge.yet.game.uikit.components.choice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Single-choice tiles sharing the full width evenly, such as AI / Two players.
 * [description] replaces the spoken label of a tile when given.
 */
@Composable
fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    style: ChoiceTileStyle = ChoiceTileDefaults.paper(),
    description: (@Composable (T) -> String)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ChoiceSpacing),
    ) {
        options.forEach { option ->
            ChoiceTile(
                text = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.weight(1f),
                style = style,
                description = description?.invoke(option),
            )
        }
    }
}

/**
 * Single-choice tiles at their own one-line width that wrap onto the next line
 * instead of squeezing a label onto two lines ("1 Novice" stays whole).
 */
@Composable
fun <T> ChoiceFlow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    style: ChoiceTileStyle = ChoiceTileDefaults.paper(),
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ChoiceSpacing),
        verticalArrangement = Arrangement.spacedBy(ChoiceSpacing),
    ) {
        options.forEach { option ->
            ChoiceTile(
                text = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.widthIn(min = MinFlowTileWidth),
                style = style,
            )
        }
    }
}

private val ChoiceSpacing = 6.dp
private val MinFlowTileWidth = 48.dp
