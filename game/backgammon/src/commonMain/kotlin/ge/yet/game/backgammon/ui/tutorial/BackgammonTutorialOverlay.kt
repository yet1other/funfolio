package ge.yet.game.backgammon.ui.tutorial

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
import ge.yet.game.backgammon.component.game.store.BackgammonStore
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_tutorial_skip
import ge.yet.game.backgammon.ui.board.BoardGeometry
import ge.yet.game.uikit.components.tutorial.TutorialOverlayScaffold
import ge.yet.game.uikit.components.tutorial.TutorialSkipButton

internal object BackgammonTutorialTags {
    const val Overlay = "backgammon_tutorial"
    const val Skip = "backgammon_tutorial_skip"
}

/** The two wordless steps of the brief. */
internal enum class BackgammonTutorialStep { ROLL, MOVE }

/** The step to show now: Roll while the player may roll, then the first checker move; null when none applies. */
internal fun tutorialStep(state: BackgammonStore.State): BackgammonTutorialStep? {
    if (state.tutorialSeen || state.sheetOpen || !state.interactive) return null
    return when {
        state.canRoll -> BackgammonTutorialStep.ROLL
        state.legalMoves.isNotEmpty() && state.game?.turnMoves?.isEmpty() == true -> BackgammonTutorialStep.MOVE
        else -> null
    }
}

/**
 * The move the second step shows: a checker from the player's 24 point to
 * their 18 point when the roll allows it (the brief's 24 → 18), otherwise the
 * legal move from the farthest point.
 */
internal fun tutorialMove(state: BackgammonStore.State): CheckerMove? {
    val legal = state.legalMoves.filter { !it.bearsOff }
    return legal.firstOrNull { it.from == 24 && it.to == 18 } ?: legal.maxByOrNull { it.from * 10 + it.die }
}

/**
 * The tutorial over the whole screen ([TutorialOverlayScaffold], touches pass
 * through, so each step ends on the real action): 1. a spotlight on Roll and
 * a finger tap; 2. a spotlight on a checker and its target, and the finger
 * dragging along the column. Skip sits bottom-end.
 */
@Composable
internal fun BackgammonTutorialOverlay(
    step: BackgammonTutorialStep,
    state: BackgammonStore.State,
    geometry: BoardGeometry,
    boardOrigin: Offset,
    primary: Rect,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (spotlights, finger) = when (step) {
        BackgammonTutorialStep.ROLL -> {
            val lift = Offset(0f, primary.height * 0.6f)
            listOf(primary.inflate(4f * geometry.density)) to listOf(primary.center + lift, primary.center)
        }
        BackgammonTutorialStep.MOVE -> {
            val move = tutorialMove(state) ?: return
            val from = move.fromPoint?.let { geometry.pointRect(it) } ?: geometry.bar
            val to = move.toPoint?.let { geometry.pointRect(it) } ?: return
            val board = state.game?.board ?: return
            val fromCenter = move.fromPoint?.let { p -> geometry.slot(p, minOf(board.at(p)?.second ?: 1, geometry.perPoint) - 1) } ?: from.center
            val toCenter = geometry.slot(move.toPoint!!, board.at(move.toPoint!!)?.takeIf { it.first == move.side }?.second ?: 0)
            listOf(from.translate(boardOrigin), to.translate(boardOrigin)) to listOf(fromCenter + boardOrigin, toCenter + boardOrigin)
        }
    }
    TutorialOverlayScaffold(
        spotlights = spotlights,
        fingerPath = finger,
        spotlightCornerRadius = 8.dp,
        modifier = modifier.fillMaxSize().testTag(BackgammonTutorialTags.Overlay),
        skip = {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomEnd) {
                TutorialSkipButton(
                    label = stringResource(MR.strings.backgammon_tutorial_skip),
                    onClick = onSkip,
                    modifier = Modifier.testTag(BackgammonTutorialTags.Skip),
                )
            }
        },
    )
}
