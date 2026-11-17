package ge.yet.game.chess.ui.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.component.game.store.ChessStore
import ge.yet.game.chess.component.game.store.ChessTutorialStep
import ge.yet.game.chess.domain.rules.ChessSquare
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_tutorial_skip
import ge.yet.game.chess.ui.board.BoardGeometry
import ge.yet.game.uikit.components.tutorial.TutorialOverlayScaffold
import ge.yet.game.uikit.components.tutorial.TutorialSkipButton

internal object ChessTutorialTags {
    const val Overlay = "chess_tutorial"
    const val Skip = "chess_tutorial_skip"
}

/** Spotlights and the ghost finger for one tutorial step, in board pixels. */
internal data class ChessTutorialScene(val spotlights: List<Rect>, val finger: List<Offset>)

/**
 * The three wordless steps from the brief, on a near-empty board:
 * 1. tap the knight (spotlight on b1, a finger tap);
 * 2. tap a dot (the finger moves from the knight to c3);
 * 3. drag the rook onto the pawn (the finger drags h1 to h3).
 * Each step ends on the real action; touches pass through to the board.
 */
internal fun chessTutorialScene(step: ChessTutorialStep, state: ChessStore.State, geometry: BoardGeometry): ChessTutorialScene {
    val b1 = ChessSquare.of(1, 0)
    val c3 = ChessSquare.of(2, 2)
    val h1 = ChessSquare.of(7, 0)
    val h3 = ChessSquare.of(7, 2)
    val lift = Offset(0f, geometry.cell * 0.6f)
    return when (step) {
        ChessTutorialStep.SELECT_KNIGHT -> ChessTutorialScene(
            spotlights = listOf(geometry.cellRect(b1)),
            finger = listOf(geometry.cellCenter(b1) + lift, geometry.cellCenter(b1)),
        )
        ChessTutorialStep.MOVE_KNIGHT -> ChessTutorialScene(
            spotlights = listOf(geometry.cellRect(b1)) + state.targets.map { geometry.cellRect(it.to) },
            finger = listOf(geometry.cellCenter(b1), geometry.cellCenter(c3)),
        )
        ChessTutorialStep.CAPTURE_WITH_ROOK -> ChessTutorialScene(
            spotlights = listOf(geometry.cellRect(h1).union(geometry.cellRect(h3))),
            finger = listOf(geometry.cellCenter(h1), geometry.cellCenter(h3)),
        )
    }
}

private fun Rect.union(other: Rect) = Rect(minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom))

@Composable
internal fun ChessTutorialOverlay(
    step: ChessTutorialStep,
    state: ChessStore.State,
    geometry: BoardGeometry,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scene = chessTutorialScene(step, state, geometry)
    TutorialOverlayScaffold(
        spotlights = scene.spotlights,
        fingerPath = scene.finger,
        spotlightCornerRadius = 6.dp,
        modifier = modifier.fillMaxSize().testTag(ChessTutorialTags.Overlay),
        skip = {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.TopEnd) {
                TutorialSkipButton(
                    label = stringResource(MR.strings.chess_tutorial_skip),
                    onClick = onSkip,
                    modifier = Modifier.testTag(ChessTutorialTags.Skip),
                )
            }
        },
    )
}
