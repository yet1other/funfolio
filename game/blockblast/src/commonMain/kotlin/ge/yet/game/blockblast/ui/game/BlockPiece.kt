package ge.yet.game.blockblast.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.game.drawMarkedPiece
import ge.yet.game.uikit.game.inkMarkFor
import ge.yet.game.uikit.game.themedPieceColor
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors

/** How a grid cell or piece cell is drawn. */
internal enum class CellLook {
    /** An empty grid cell: WarmSand (dark: #1E1E1C) with a 1 dp inner hairline. */
    Empty,

    /** A placed piece: an inked paper tile with its mark. */
    Filled,

    /** The drop preview: the piece color at 35% with its mark at 80%. */
    Ghost,
}

internal const val GhostFillAlpha = 0.35f
internal const val GhostMarkAlpha = 0.8f

/** Alpha of the edge light that raises a cell in a line the held piece would clear. */
private const val PredictEdgeAlpha = 0.45f

/**
 * One Block Blast cell, drawn in a single pass with the shared paper tile and
 * piece mark, so colour is never the only signal.
 *
 * @param colorId the piece color (1..6); ignored for [CellLook.Empty].
 * @param inkRingAlpha the one-cell ink ring drawn on a freshly placed cell.
 * @param saturation lowers the fill's saturation for the game-over sweep; read
 *   in the draw phase, so animating it redraws without recomposing.
 * @param predictEdge raises the cell with 1 dp of edge light when the held
 *   piece would clear its line. No glow until the drop.
 */
@Composable
internal fun BlockPiece(
    colorId: Int,
    cellSize: Dp,
    modifier: Modifier = Modifier,
    look: CellLook = CellLook.Filled,
    scale: Float = 1f,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
    alpha: Float = 1f,
    inkRingAlpha: Float = 0f,
    rotationDeg: Float = 0f,
    translateYPx: Float = 0f,
    predictEdge: Boolean = false,
    saturation: () -> Float = { 1f },
) {
    val isDark = LocalFunfolioColors.current.isDark
    val emptyFill = MaterialTheme.colorScheme.surfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = modifier
            .size(cellSize)
            .graphicsLayer {
                this.scaleX = scale * scaleX
                this.scaleY = scale * scaleY
                rotationZ = rotationDeg
                translationY = translateYPx
                this.alpha = alpha
            }
            .drawBehind {
                val corner = CornerRadius(FunfolioShapeTokens.xs.toPx())
                when (look) {
                    CellLook.Empty -> {
                        drawRoundRect(emptyFill, cornerRadius = corner)
                        val inset = 0.5.dp.toPx()
                        drawRoundRect(
                            color = hairline,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = corner,
                            style = Stroke(1.dp.toPx()),
                        )
                    }
                    CellLook.Filled -> drawMarkedPiece(
                        colorId = colorId,
                        isDark = isDark,
                        topLeft = Offset.Zero,
                        size = size,
                        saturation = saturation(),
                    )
                    CellLook.Ghost -> drawMarkedPiece(
                        colorId = colorId,
                        isDark = isDark,
                        topLeft = Offset.Zero,
                        size = size,
                        alpha = GhostFillAlpha,
                        markAlpha = GhostMarkAlpha,
                    )
                }
                if (predictEdge && look != CellLook.Empty) {
                    drawRect(Ivory.copy(alpha = PredictEdgeAlpha), size = Size(size.width, 1.dp.toPx()))
                }
                if (inkRingAlpha > 0f && look == CellLook.Filled) {
                    val ink = inkMarkFor(themedPieceColor(colorId, isDark))
                    drawCircle(
                        color = ink.copy(alpha = inkRingAlpha),
                        radius = size.minDimension * 0.42f,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            },
    )
}
