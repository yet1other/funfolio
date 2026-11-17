package ge.yet.game.checkers.ui.tutorial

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
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.component.game.store.CheckersTutorialStep
import ge.yet.game.checkers.domain.rules.CheckersSquare
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_tutorial_skip
import ge.yet.game.checkers.ui.board.BoardGeometry
import ge.yet.game.uikit.components.tutorial.TutorialOverlayScaffold
import ge.yet.game.uikit.components.tutorial.TutorialSkipButton

internal object CheckersTutorialTags {
    const val Overlay = "checkers_tutorial"
    const val Skip = "checkers_tutorial_skip"
}

internal data class CheckersTutorialScene(val spotlights: List<Rect>, val finger: List<Offset>)

/**
 * The brief's three wordless steps:
 * 1. tap a man, then a dot (c3 to d4);
 * 2. a capture is mandatory: the must-capture ring shows on c3 and the finger taps the landing knot e5;
 * 3. a double jump: the finger taps the knots c3 and e5, and the thread tightens.
 * Touches pass through to the board; each step ends on the real action.
 */
internal fun checkersTutorialScene(step: CheckersTutorialStep, state: CheckersStore.State, geometry: BoardGeometry): CheckersTutorialScene {
    fun s(name: String) = requireNotNull(CheckersSquare.parse(name))
    val lit = (state.steps.map { it.to } + state.landings).map(geometry::cellRect)
    return when (step) {
        CheckersTutorialStep.STEP -> CheckersTutorialScene(
            spotlights = listOf(geometry.cellRect(s("c3"))) + lit,
            finger = listOf(geometry.cellCenter(s("c3")), geometry.cellCenter(s("d4"))),
        )
        CheckersTutorialStep.CAPTURE -> CheckersTutorialScene(
            spotlights = listOf(geometry.cellRect(s("c3")), geometry.cellRect(s("e5"))),
            finger = listOf(geometry.cellCenter(s("c3")), geometry.cellCenter(s("e5"))),
        )
        CheckersTutorialStep.DOUBLE_JUMP -> CheckersTutorialScene(
            spotlights = listOf(geometry.cellRect(s("a1")), geometry.cellRect(s("c3")), geometry.cellRect(s("e5"))),
            finger = listOf(geometry.cellCenter(s("a1")), geometry.cellCenter(s("c3")), geometry.cellCenter(s("e5"))),
        )
    }
}

@Composable
internal fun CheckersTutorialOverlay(
    step: CheckersTutorialStep,
    state: CheckersStore.State,
    geometry: BoardGeometry,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scene = checkersTutorialScene(step, state, geometry)
    TutorialOverlayScaffold(
        spotlights = scene.spotlights,
        fingerPath = scene.finger,
        spotlightCornerRadius = 6.dp,
        modifier = modifier.fillMaxSize().testTag(CheckersTutorialTags.Overlay),
        skip = {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.TopEnd) {
                TutorialSkipButton(stringResource(MR.strings.checkers_tutorial_skip), onSkip, Modifier.testTag(CheckersTutorialTags.Skip))
            }
        },
    )
}
