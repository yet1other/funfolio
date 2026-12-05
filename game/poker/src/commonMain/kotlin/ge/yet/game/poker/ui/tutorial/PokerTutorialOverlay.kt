package ge.yet.game.poker.ui.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.poker.component.game.store.PokerStore
import ge.yet.game.poker.generated.resources.MR
import ge.yet.game.poker.generated.resources.poker_tutorial_skip
import ge.yet.game.poker.ui.board.BoardAnchors
import ge.yet.game.uikit.components.tutorial.TutorialOverlayScaffold
import ge.yet.game.uikit.components.tutorial.TutorialSkipButton

internal object PokerTutorialTags {
    const val Overlay = "poker_tutorial"
    const val Skip = "poker_tutorial_skip"
}

/** The three wordless steps of the brief. */
internal enum class PokerTutorialStep {
    /** Your hole cards, then the community row; a finger rests on each. */
    CARDS,

    /** The Check (or Call) button; the finger taps it. */
    CHECK,

    /** Raise; the finger taps it, then slides the thumb to ½ pot. */
    RAISE,
}

/**
 * The step to show now, on the first table only. [stage] is the screen's saved progress: 0
 * until the cards step has shown, 1 until your first action, 2 after it. Check and Raise wait
 * for your turn.
 */
internal fun tutorialStep(state: PokerStore.State, stage: Int): PokerTutorialStep? {
    if (state.tutorialSeen || state.preview || state.sheetOpen || state.leaveDialogOpen || state.tableOver) return null
    val hole = state.hand?.player(ge.yet.game.poker.domain.model.PokerRecord.HUMAN)?.hole.orEmpty()
    return when (stage) {
        0 -> if (hole.isNotEmpty() && !state.dealing) PokerTutorialStep.CARDS else null
        1 -> if (state.interactive && state.raisePanel == null) PokerTutorialStep.CHECK else null
        else -> if (state.interactive && state.canRaise) PokerTutorialStep.RAISE else null
    }
}

/**
 * The tutorial over the whole table ([TutorialOverlayScaffold]; touches pass through, so each
 * step ends on the real action). Skip sits bottom-end (44 dp).
 */
@Composable
internal fun PokerTutorialOverlay(
    step: PokerTutorialStep,
    raisePanelOpen: Boolean,
    anchors: BoardAnchors,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    fun usable(rect: Rect) = rect.width > 0f && rect.height > 0f
    val (spotlights, finger) = when (step) {
        PokerTutorialStep.CARDS -> {
            val hole = anchors.hole.takeIf(::usable) ?: return
            val community = anchors.community.takeIf(::usable) ?: return
            listOf(hole.inflate(4f * density), community.inflate(4f * density)) to listOf(hole.center, community.center)
        }
        PokerTutorialStep.CHECK -> {
            val check = anchors.check.takeIf(::usable) ?: return
            listOf(check.inflate(4f * density)) to listOf(check.center + Offset(0f, check.height * 0.6f), check.center)
        }
        PokerTutorialStep.RAISE -> if (!raisePanelOpen) {
            val raise = anchors.raise.takeIf(::usable) ?: return
            listOf(raise.inflate(4f * density)) to listOf(raise.center + Offset(0f, raise.height * 0.6f), raise.center)
        } else {
            val slider = anchors.slider.takeIf(::usable) ?: return
            val half = anchors.halfPot.takeIf(::usable) ?: return
            // The finger slides the thumb from the minimum to about ½ pot.
            val from = Offset(slider.left + 12f * density, slider.center.y)
            val to = Offset(half.center.x, slider.center.y)
            listOf(slider.inflate(4f * density)) to listOf(from, to)
        }
    }
    TutorialOverlayScaffold(
        spotlights = spotlights,
        fingerPath = finger,
        spotlightCornerRadius = 8.dp,
        modifier = modifier.fillMaxSize().testTag(PokerTutorialTags.Overlay),
        skip = {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomEnd) {
                TutorialSkipButton(
                    label = stringResource(MR.strings.poker_tutorial_skip),
                    onClick = onSkip,
                    modifier = Modifier.testTag(PokerTutorialTags.Skip),
                )
            }
        },
    )
}
