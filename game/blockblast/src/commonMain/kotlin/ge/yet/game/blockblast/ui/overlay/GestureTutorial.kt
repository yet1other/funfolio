package ge.yet.game.blockblast.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import ge.yet.game.blockblast.domain.model.Piece
import ge.yet.game.blockblast.domain.model.Polyomino
import ge.yet.game.blockblast.ui.game.BlockPiece
import ge.yet.game.blockblast.ui.game.CellLook
import ge.yet.game.uikit.components.tutorial.TutorialOverlayScaffold
import kotlin.math.roundToInt

private val GHOST_CELL = 22.dp
private val GHOST_GAP = 3.dp

// How far above the fingertip the lifted ghost floats, mirroring a real drag.
private val GHOST_LIFT = 30.dp

/** Spotlight padding around the tray and the board. */
private val SPOTLIGHT_PAD = 6.dp

/**
 * Wordless first-launch onboarding on the shared [TutorialOverlayScaffold]:
 * the tray and the board are spotlit, and the ghost finger loops the core
 * gesture once every 1.2 s, lifting the first tray piece onto the board with a
 * ghost copy of [piece] riding above the fingertip.
 *
 * There are no words. Touches pass straight through, so the player dismisses
 * it by performing the gesture: the caller flips [dismissing] on first
 * engagement, the layer fades out, and [onExitComplete] persists the "seen"
 * flag. [trayBoundsInViewport] and [gridBoundsInViewport] are viewport-local
 * pixels. The caller skips this overlay entirely in reduced motion.
 */
@Composable
internal fun GestureTutorial(
    trayBoundsInViewport: Rect,
    gridBoundsInViewport: Rect,
    piece: Piece?,
    dismissing: Boolean,
    onExitComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (piece == null || trayBoundsInViewport == Rect.Zero || gridBoundsInViewport == Rect.Zero) return

    val density = LocalDensity.current
    val padPx = with(density) { SPOTLIGHT_PAD.toPx() }
    val liftPx = with(density) { GHOST_LIFT.toPx() }
    val cols = piece.shape.width
    val rows = piece.shape.height
    val ghostWPx = with(density) { (cols * GHOST_CELL + (cols - 1) * GHOST_GAP).toPx() }
    val ghostHPx = with(density) { (rows * GHOST_CELL + (rows - 1) * GHOST_GAP).toPx() }

    // From the first tray slot (left third) to the centre of the board.
    val trayPoint = Offset(
        trayBoundsInViewport.left + trayBoundsInViewport.width / 6f,
        trayBoundsInViewport.center.y,
    )
    val boardPoint = gridBoundsInViewport.center

    val exitAlpha = remember { Animatable(1f) }
    LaunchedEffect(dismissing) {
        if (dismissing) {
            exitAlpha.animateTo(0f, tween(380))
            onExitComplete()
        }
    }

    TutorialOverlayScaffold(
        spotlights = listOf(trayBoundsInViewport.inflate(padPx), gridBoundsInViewport.inflate(padPx)),
        fingerPath = listOf(trayPoint, boardPoint),
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value },
    ) { fingerAt ->
        GhostPiece(
            shape = piece.shape,
            colorId = piece.colorId,
            modifier = Modifier.offset {
                val finger = fingerAt()
                IntOffset(
                    (finger.x - ghostWPx / 2f).roundToInt(),
                    (finger.y - liftPx - ghostHPx).roundToInt(),
                )
            },
        )
    }
}

@Composable
private fun GhostPiece(
    shape: Polyomino,
    colorId: Int,
    modifier: Modifier = Modifier,
) {
    val w = shape.width * GHOST_CELL + (shape.width - 1) * GHOST_GAP
    val h = shape.height * GHOST_CELL + (shape.height - 1) * GHOST_GAP
    Box(modifier = modifier.size(w, h)) {
        shape.cells.forEach { pos ->
            BlockPiece(
                colorId = colorId,
                cellSize = GHOST_CELL,
                look = CellLook.Ghost,
                modifier = Modifier.offset(
                    x = pos.x * (GHOST_CELL + GHOST_GAP),
                    y = pos.y * (GHOST_CELL + GHOST_GAP),
                ),
            )
        }
    }
}
