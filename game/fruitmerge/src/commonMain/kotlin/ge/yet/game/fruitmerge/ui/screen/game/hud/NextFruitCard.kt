package ge.yet.game.fruitmerge.ui.screen.game.hud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onLayoutRectChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toRect
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.fruitmerge.domain.model.FruitLevel
import ge.yet.game.fruitmerge.generated.resources.MR
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_next_fruit
import ge.yet.game.fruitmerge.ui.FruitMergeTestTags
import ge.yet.game.fruitmerge.ui.FruitPreview
import ge.yet.game.fruitmerge.ui.fruitNameResource
import ge.yet.game.fruitmerge.ui.rememberFruitMergePalette
import ge.yet.game.fruitmerge.ui.screen.game.transfer.FruitAnchor

/**
 * The basket card that shows the next fruit with a "Next" chevron and label.
 * It reports where its fruit sits in the window, so a drop can fly from there.
 */
@Composable
internal fun NextFruitCard(
    level: FruitLevel,
    faceTimeSeconds: Float,
    reducedMotion: Boolean,
    onFruitAnchorChanged: (FruitAnchor) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberFruitMergePalette()
    val label = stringResource(MR.strings.fruitmerge_next_fruit)
    val fruit = stringResource(fruitNameResource(level))
    Surface(
        modifier = modifier
            .size(NextCardWidth, NextCardHeight)
            .semantics {
                testTag = FruitMergeTestTags.Next
                contentDescription = "$label: $fruit"
            },
        shape = MaterialTheme.shapes.large,
        color = palette.paper,
        contentColor = palette.ink,
        border = BorderStroke(2.dp, palette.woodDark.copy(alpha = 0.62f)),
        shadowElevation = 3.dp,
    ) {
        Box {
            val grain = palette.woodDark.copy(alpha = 0.10f)
            Canvas(Modifier.fillMaxSize()) { drawWoodGrain(grain) }
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                FruitPreview(
                    level = level,
                    faceTimeSeconds = faceTimeSeconds,
                    reducedMotion = reducedMotion,
                    modifier = Modifier
                        .size(46.dp)
                        .onLayoutRectChanged(debounceMillis = 0) { bounds ->
                            onFruitAnchorChanged(bounds.boundsInWindow.toFruitAnchor())
                        },
                )
                val accent = palette.coral
                Canvas(Modifier.size(width = 14.dp, height = 22.dp)) { drawChevron(accent) }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal val NextCardWidth = 136.dp
internal val NextCardHeight = 56.dp

private fun IntRect.toFruitAnchor(): FruitAnchor {
    val bounds = toRect()
    return FruitAnchor(
        centerInWindow = bounds.center,
        radius = minOf(bounds.width, bounds.height) * PREVIEW_RADIUS_FRACTION,
    )
}

/** Six slightly sloping grain lines across the card. */
private fun DrawScope.drawWoodGrain(color: Color) {
    repeat(6) { index ->
        val y = size.height * (0.18f + index * 0.13f)
        drawLine(
            color = color,
            start = Offset(size.width * 0.05f, y),
            end = Offset(size.width * 0.95f, y + size.height * 0.04f),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

/** A "<" chevron pointing from the label back at the fruit. */
private fun DrawScope.drawChevron(color: Color) {
    val stroke = 2.5.dp.toPx()
    val middle = Offset(size.width * 0.30f, size.height * 0.50f)
    drawLine(color, Offset(size.width * 0.72f, size.height * 0.22f), middle, stroke)
    drawLine(color, middle, Offset(size.width * 0.72f, size.height * 0.78f), stroke)
}

private const val PREVIEW_RADIUS_FRACTION: Float = 0.34f
