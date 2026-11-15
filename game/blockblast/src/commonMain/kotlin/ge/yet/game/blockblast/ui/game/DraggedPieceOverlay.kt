package ge.yet.game.blockblast.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.times
import ge.yet.game.blockblast.domain.model.Piece
import ge.yet.game.uikit.components.modifier.CellOffset
import ge.yet.game.uikit.components.modifier.liftedPieceShadow
import ge.yet.game.uikit.coordinates.windowToViewport
import ge.yet.game.uikit.game.themedPieceColor
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.theme.LocalFunfolioColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Floating polyomino that follows the finger while the user is dragging from
 * the tray. Owns:
 *   - the absolute placement (anchored above the finger by [verticalLift])
 *   - the lift transform (scale + alpha)
 *   - the single silhouette shadow (one graphics layer regardless of cell count)
 *
 * Extracted from `BlockBlastGameContent` so the screen file stays readable as more
 * features land. All inputs are values; nothing about the drag pipeline lives
 * here besides rendering.
 */
@Composable
internal fun DraggedPieceOverlay(
    piece: Piece,
    cellSize: Dp,
    gap: Dp,
    verticalLift: Dp,
    dragDropState: DragDropState,
    viewportOriginInWindow: Offset,
    reducedMotion: Boolean,
    onReturnFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shadowCells = remember(piece) {
        piece.shape.cells.map { CellOffset(it.x, it.y) }
    }
    val returnProgress = remember(piece.pieceId) { Animatable(0f) }
    val slotShake = remember(piece.pieceId) { Animatable(0f) }
    val isDark = LocalFunfolioColors.current.isDark
    val color = themedPieceColor(piece.colorId, isDark)

    // Invalid drop: back to the slot along an arc (140 ms), then a short 2 dp
    // sideways shake at the slot (120 ms). Reduced motion fades back in place.
    LaunchedEffect(dragDropState.isReturning, reducedMotion) {
        if (!dragDropState.isReturning) {
            returnProgress.snapTo(0f)
            slotShake.snapTo(0f)
            return@LaunchedEffect
        }

        returnProgress.snapTo(0f)
        slotShake.snapTo(0f)
        if (reducedMotion) {
            returnProgress.animateTo(1f, tween(InvalidReturnShakeMillis, easing = LinearEasing))
        } else {
            returnProgress.animateTo(1f, tween(InvalidReturnArcMillis, easing = FunfolioEasing.Standard))
            slotShake.animateTo(1f, tween(InvalidReturnShakeMillis, easing = LinearEasing))
        }
        onReturnFinished()
    }

    Box(
        modifier = modifier
            .offset {
                val ghostW = cellSize.toPx() * piece.shape.width +
                    gap.toPx() * (piece.shape.width - 1).coerceAtLeast(0)
                val ghostH = cellSize.toPx() * piece.shape.height +
                    gap.toPx() * (piece.shape.height - 1).coerceAtLeast(0)
                val progress = returnProgress.value
                val dragPositionInWindow = if (dragDropState.isReturning) {
                    val start = dragDropState.returnStartPositionInWindow
                    if (reducedMotion) {
                        start
                    } else {
                        val target = dragDropState.sourcePositionInWindow + Offset(
                            x = 0f,
                            y = ghostH / 2f + verticalLift.toPx(),
                        )
                        returnArc(start, target, progress) +
                            Offset(slotShakeOffset(slotShake.value) * density, 0f)
                    }
                } else {
                    dragDropState.dragPositionInWindow
                }
                val positionInViewport = windowToViewport(
                    pointInWindow = dragPositionInWindow,
                    viewportOriginInWindow = viewportOriginInWindow,
                )
                IntOffset(
                    x = (positionInViewport.x - ghostW / 2f).toInt(),
                    y = (positionInViewport.y - ghostH - verticalLift.toPx()).toInt(),
                )
            }
            .graphicsLayer {
                val progress = returnProgress.value.coerceIn(0f, 1f)
                val returning = dragDropState.isReturning
                // Lifted to 1.06; it settles back to 1 on its way home.
                val liftScale = if (returning && !reducedMotion) LiftScale - (LiftScale - 1f) * progress else LiftScale
                scaleX = liftScale
                scaleY = liftScale
                alpha = when {
                    returning && reducedMotion -> 1f - progress
                    // Hands back to the tray's own copy of the piece: fades as it
                    // arrives, and is gone by the end of the slot shake.
                    returning -> (1f - 0.6f * progress) * (1f - slotShake.value)
                    // Over cells where it cannot land, the piece dims and no ghost is drawn.
                    dragDropState.isHoveringInvalid -> InvalidHoverAlpha
                    else -> 1f
                }
            },
    ) {
        val totalW = piece.shape.width * cellSize + (piece.shape.width - 1) * gap
        val totalH = piece.shape.height * cellSize + (piece.shape.height - 1) * gap
        Box(
            modifier = Modifier
                .size(totalW, totalH)
                .then(
                    // A shadow cannot show on true black; dark mode relies on the
                    // pieces' own bevel and the lift scale.
                    if (isDark) {
                        Modifier
                    } else {
                        Modifier.liftedPieceShadow(
                            pieceColor = color,
                            cells = shadowCells,
                            cellSizeDp = cellSize.value,
                            gapDp = gap.value,
                            cornerRadiusDp = 4f,
                            lift = 1f,
                        )
                    },
                ),
        ) {
            piece.shape.cells.forEach { pos ->
                BlockPiece(
                    colorId = piece.colorId,
                    cellSize = cellSize,
                    modifier = Modifier.offset(
                        x = pos.x * (cellSize + gap),
                        y = pos.y * (cellSize + gap),
                    ),
                )
            }
        }
    }
}

/** Scale of a lifted piece. Nothing grows on touch beyond this. */
internal const val LiftScale = 1.06f

/** Alpha of the held piece over cells where it cannot land. */
internal const val InvalidHoverAlpha = 0.5f

internal const val InvalidReturnArcMillis = 140
internal const val InvalidReturnShakeMillis = 120

/**
 * A point on the invalid-drop arc from [start] to [target] at [t] (0..1): a
 * quadratic curve whose control point sits above the midpoint, so the piece
 * lifts slightly on its way back instead of sliding in a straight line.
 */
internal fun returnArc(start: Offset, target: Offset, t: Float): Offset {
    val p = t.coerceIn(0f, 1f)
    val mid = (start + target) / 2f
    val lift = (target - start).getDistance() * 0.25f
    val control = Offset(mid.x, minOf(start.y, target.y) - lift)
    val u = 1f - p
    return start * (u * u) + control * (2f * u * p) + target * (p * p)
}

/** Sideways offset in dp of the slot shake at [t] (0..1): two damped 2 dp swings. */
internal fun slotShakeOffset(t: Float): Float {
    val p = t.coerceIn(0f, 1f)
    if (p <= 0f || p >= 1f) return 0f
    return (sin(p * 4f * PI.toFloat()) * 2f * (1f - p))
}
