package ge.yet.game.twentyfortyeight.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.twentyfortyeight.ui.motion.MotionPolicy
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.theme.NotchShape
import ge.yet.game.uikit.theme.TabularFigures

/** Ledger tiles use the sm 8 corner. */
internal val TileCornerRadius: Dp = 8.dp

/** The tile shape: a plain sm 8 tile, or the folio notch from 128 up. */
internal fun tileShape(notched: Boolean, tileSize: Dp): Shape =
    if (notched) NotchShape(cornerRadius = TileCornerRadius, notch = (tileSize * 0.14f).coerceIn(6.dp, 12.dp))
    else RoundedCornerShape(TileCornerRadius)

@Composable
internal fun TwentyFortyEightTile(
    value: Long,
    modifier: Modifier = Modifier,
    entrance: TileEntrance? = null,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    // One entrance per freshly settled tile: the merge stamp or the spawn fade.
    val progress = remember { Animatable(if (entrance == null) 1f else 0f) }
    LaunchedEffect(Unit) {
        when (entrance) {
            TileEntrance.Stamp -> progress.animateTo(
                1f,
                tween(MotionPolicy.Normal.mergeStampMs, easing = FunfolioEasing.Standard),
            )
            TileEntrance.Spawn -> progress.animateTo(
                1f,
                tween(
                    MotionPolicy.Normal.spawnMs,
                    delayMillis = MotionPolicy.Normal.spawnDelayMs,
                    easing = FunfolioEasing.Standard,
                ),
            )
            null -> Unit
        }
    }
    val theme = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        TileTheme.Dark
    } else {
        TileTheme.Light
    }
    val style = TileStylePolicy.style(value, theme)
    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                when (entrance) {
                    TileEntrance.Stamp -> {
                        val s = mergeStampScale(progress.value)
                        scaleX = s
                        scaleY = s
                    }
                    TileEntrance.Spawn -> {
                        val (s, a) = spawnEntrance(progress.value)
                        scaleX = s
                        scaleY = s
                        alpha = a
                    }
                    null -> Unit
                }
            }
            .clearAndSetSemantics {},
    ) {
        val tileSize = maxWidth
        val shape = remember(style.notched, tileSize) { tileShape(style.notched, tileSize) }
        val markColor = (style.outline ?: style.foreground).copy(alpha = 0.32f)
        val pipColor = style.foreground.copy(alpha = PIP_ALPHA)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(style.background)
                .then(
                    style.outline?.let { ring ->
                        Modifier.border(width = 2.dp, color = ring, shape = shape)
                    } ?: Modifier,
                )
                .drawBehind { drawInsetMarks(style.insetMarkCount, markColor) },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(tileSize * 0.04f, Alignment.CenterVertically),
            ) {
                val typography = MaterialTheme.typography.headlineMedium
                Text(
                    text = value.toString(),
                    // Tiles are silent; the board speaks one row-major summary.
                    modifier = Modifier.clearAndSetSemantics {},
                    color = style.foreground,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = MinimumTileFontSize,
                        maxFontSize = typography.fontSize * style.textScale,
                        stepSize = 0.25.sp,
                    ),
                    style = typography.copy(
                        fontSize = typography.fontSize * style.textScale,
                        lineHeight = TextUnit.Unspecified,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = TabularFigures,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    onTextLayout = onTextLayout,
                )
                PipRail(
                    count = style.pipCount,
                    color = pipColor,
                    tileSize = tileSize,
                )
            }
        }
    }
}

/**
 * The pip rail: one pip per power of two under the numeral, wrapping onto a
 * second row on large tiles, so a tile's rank reads without its colour.
 */
@Composable
private fun PipRail(count: Int, color: Color, tileSize: Dp) {
    if (count <= 0) return
    val pip = (tileSize * 0.045f).coerceIn(2.dp, 4.dp)
    val gap = pip * 0.7f
    val perRow = pipsPerRow(count)
    val rows = (count + perRow - 1) / perRow
    Box(
        modifier = Modifier
            .fillMaxWidth(0.7f)
            .height(pip * rows + gap * (rows - 1))
            .drawBehind {
                val p = pip.toPx()
                val g = gap.toPx()
                repeat(count) { i ->
                    val row = i / perRow
                    val inRow = if (row == rows - 1) count - row * perRow else perRow
                    val col = i % perRow
                    val rowWidth = inRow * p + (inRow - 1) * g
                    val x = (size.width - rowWidth) / 2f + col * (p + g) + p / 2f
                    val y = row * (p + g) + p / 2f
                    drawCircle(color, radius = p / 2f, center = Offset(x, y))
                }
            },
    )
}

/** Pips per row: one row up to 9 pips, then two balanced rows. */
internal fun pipsPerRow(count: Int): Int = if (count <= 9) count.coerceAtLeast(1) else (count + 1) / 2

private fun DrawScope.drawInsetMarks(count: Int, color: Color) {
    repeat(count) { index ->
        val inset = (4.dp * (index + 1)).toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            cornerRadius = CornerRadius((6.dp - index.dp).coerceAtLeast(1.dp).toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

private const val PIP_ALPHA = 0.6f
private val MinimumTileFontSize = 7.sp
