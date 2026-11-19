package ge.yet.game.dominoes.ui.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.component.game.store.DominoesStore
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_tutorial_skip
import ge.yet.game.dominoes.ui.table.TableAnchors
import ge.yet.game.uikit.components.tutorial.TutorialOverlayScaffold
import ge.yet.game.uikit.components.tutorial.TutorialSkipButton

internal object DominoesTutorialTags {
    const val Overlay = "dominoes_tutorial"
    const val Skip = "dominoes_tutorial_skip"
}

/** The two wordless steps of the brief. */
internal enum class DominoesTutorialStep { PLAY, DRAW }

/**
 * The step to show now, on the first match only: Draw whenever a draw is due,
 * otherwise Play until the player's first tile reaches the table; null when
 * neither applies.
 */
internal fun tutorialStep(state: DominoesStore.State): DominoesTutorialStep? {
    if (state.tutorialSeen || state.sheetOpen || !state.interactive) return null
    if (state.canDraw) return DominoesTutorialStep.DRAW
    val round = state.round ?: return null
    val played = round.number > 1 || round.line.placements.any { it.seat == DominoesRecord.HUMAN }
    return if (!played && state.legalPlays.isNotEmpty()) DominoesTutorialStep.PLAY else null
}

/** The play the first step shows: the heaviest legal tile, on the right end when it may go there. */
internal fun tutorialPlay(state: DominoesStore.State): DominoesMove.Play? =
    state.legalPlays.sortedWith(compareByDescending<DominoesMove.Play> { it.tile.pips }.thenByDescending { it.end.ordinal }).firstOrNull()

/**
 * The tutorial over the whole table ([TutorialOverlayScaffold]; touches pass
 * through, so each step ends on the real action): 1. a spotlight on a hand
 * tile and its end, the finger dragging the tile onto it; 2. a spotlight on
 * Draw and the finger tapping it. Skip sits bottom-end.
 */
@Composable
internal fun DominoesTutorialOverlay(
    step: DominoesTutorialStep,
    state: DominoesStore.State,
    anchors: TableAnchors,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val (spotlights, finger) = when (step) {
        DominoesTutorialStep.PLAY -> {
            val play = tutorialPlay(state) ?: return
            val tile = anchors.handTiles[play.tile] ?: return
            val layout = anchors.layout ?: return
            val slot = anchors.matRect(layout.slot(play.end, play.tile), density)
            listOf(tile.inflate(4f * density), slot.inflate(6f * density)) to listOf(tile.center, slot.center)
        }
        DominoesTutorialStep.DRAW -> {
            val primary = anchors.primary.takeIf { it.width > 0f } ?: return
            val lift = Offset(0f, primary.height * 0.6f)
            listOf(primary.inflate(4f * density)) to listOf(primary.center + lift, primary.center)
        }
    }
    TutorialOverlayScaffold(
        spotlights = spotlights,
        fingerPath = finger,
        spotlightCornerRadius = 8.dp,
        modifier = modifier.fillMaxSize().testTag(DominoesTutorialTags.Overlay),
        skip = {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomEnd) {
                TutorialSkipButton(
                    label = stringResource(MR.strings.dominoes_tutorial_skip),
                    onClick = onSkip,
                    modifier = Modifier.testTag(DominoesTutorialTags.Skip),
                )
            }
        },
    )
}
