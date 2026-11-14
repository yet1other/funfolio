package ge.yet.game.blockblast.ui.game.effects

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Which side of its anchor a popup prefers before collision avoidance moves it. */
internal enum class PopupBias { Above, Center, Below }

/**
 * Greedy label placement for score/praise/combo popups, in viewport pixels.
 *
 * Each popup starts at the spot on the grid that produced it (the cleared
 * lines, the placed piece), shifted by its [PopupBias]. If that rectangle
 * overlaps a popup that is still on screen, nearby candidates are tried in
 * order of distance — up/down by one popup height, then sideways — and the
 * first free one wins. Every candidate is clamped inside the grid bounds.
 * A placement is kept until [release], so a popup never jumps while it plays.
 */
internal class PopupPlacer {
    private val placed = LinkedHashMap<String, Rect>()

    fun place(
        key: String,
        size: Size,
        anchor: Offset,
        bias: PopupBias,
        bounds: Rect,
        gap: Float,
    ): Rect {
        placed[key]?.let { existing ->
            if (existing.size == size) return existing
        }
        val others = placed.filterKeys { it != key }.values
        val base = anchor + Offset(0f, biasShift(bias, size.height, gap))
        val stepY = size.height + gap
        val stepX = size.width * 0.5f + gap
        var chosen: Rect? = null
        for (candidate in candidateOffsets(bias)) {
            val center = base + Offset(candidate.x * stepX, candidate.y * stepY)
            val rect = rectAround(center, size).clampedInto(bounds)
            if (others.none { it.overlaps(rect.inflate(gap / 2f)) }) {
                chosen = rect
                break
            }
        }
        val result = chosen ?: rectAround(base, size).clampedInto(bounds)
        placed[key] = result
        return result
    }

    fun release(key: String) {
        placed.remove(key)
    }

    private fun biasShift(bias: PopupBias, height: Float, gap: Float): Float = when (bias) {
        PopupBias.Above -> -(height / 2f + gap)
        PopupBias.Center -> 0f
        PopupBias.Below -> height / 2f + gap
    }

    private fun candidateOffsets(bias: PopupBias): List<Offset> {
        // Vertical moves first (they read as one stack of shouts), towards
        // the bias side first; then diagonal and sideways escapes.
        val dir = if (bias == PopupBias.Below) 1f else -1f
        val vertical = listOf(0f, dir, -dir, 2 * dir, -2 * dir, 3 * dir, -3 * dir)
        return vertical.map { Offset(0f, it) } +
            listOf(Offset(-1f, 0f), Offset(1f, 0f)) +
            vertical.drop(1).flatMap { listOf(Offset(-1f, it), Offset(1f, it)) }
    }
}

private fun rectAround(center: Offset, size: Size): Rect =
    Rect(center - Offset(size.width / 2f, size.height / 2f), size)

internal fun Rect.clampedInto(bounds: Rect): Rect {
    if (bounds.isEmpty) return this
    val dx = when {
        width >= bounds.width -> bounds.center.x - center.x
        left < bounds.left -> bounds.left - left
        right > bounds.right -> bounds.right - right
        else -> 0f
    }
    val dy = when {
        height >= bounds.height -> bounds.center.y - center.y
        top < bounds.top -> bounds.top - top
        bottom > bounds.bottom -> bounds.bottom - bottom
        else -> 0f
    }
    return translate(dx, dy)
}

/**
 * Lays out popups keyed by [keyOf] (applied with `layoutId`) at the rectangles
 * chosen by [placer]. Children without a known key fill nothing.
 */
@Composable
internal fun PlacedPopupLayout(
    placer: PopupPlacer,
    boundsInViewport: Rect,
    anchorOf: (key: String) -> Pair<Offset, PopupBias>?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gap = with(LocalDensity.current) { 6.dp.toPx() }
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val bounds = if (boundsInViewport.isEmpty) {
            Rect(0f, 0f, width.toFloat(), height.toFloat())
        } else {
            boundsInViewport
        }
        val placeables = measurables.map { measurable ->
            measurable.layoutId as? String to measurable.measure(loose)
        }
        layout(width, height) {
            for ((key, placeable) in placeables) {
                val anchor = key?.let(anchorOf) ?: continue
                val rect = placer.place(
                    key = key,
                    size = Size(placeable.width.toFloat(), placeable.height.toFloat()),
                    anchor = anchor.first,
                    bias = anchor.second,
                    bounds = bounds,
                    gap = gap,
                )
                placeable.place(rect.left.roundToInt(), rect.top.roundToInt())
            }
        }
    }
}
