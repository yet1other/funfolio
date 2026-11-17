package ge.yet.game.checkers.ui.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.component.game.store.CheckersTutorialStep
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.sq
import ge.yet.game.checkers.ui.board.BoardGeometry
import ge.yet.game.checkers.ui.checkersState
import ge.yet.game.checkers.ui.screen.game.CheckersScreen
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CheckersTutorialOverlayTest {
    private val geometry = BoardGeometry(cell = 40f, margin = 22f, flipped = false)

    @Test
    fun the_finger_ends_on_each_steps_target() {
        val state = CheckersStore.State()
        assertEquals(geometry.cellCenter(sq("d4")), checkersTutorialScene(CheckersTutorialStep.STEP, state, geometry).finger.last())
        assertEquals(geometry.cellCenter(sq("e5")), checkersTutorialScene(CheckersTutorialStep.CAPTURE, state, geometry).finger.last())
        val double = checkersTutorialScene(CheckersTutorialStep.DOUBLE_JUMP, state, geometry)
        assertEquals(listOf(sq("a1"), sq("c3"), sq("e5")).map(geometry::cellCenter), double.finger)
        assertEquals(3, double.spotlights.size)
    }

    @Test
    fun skip_sends_the_skip_intent() = runComposeUiTest {
        val intents = mutableListOf<CheckersStore.Intent>()
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    CheckersScreen(
                        state = checkersState(fen = CheckersTutorialStep.STEP_FEN, setup = CheckersSetup(mode = CheckersMode.TWO_PLAYERS)) {
                            copy(tutorial = CheckersTutorialStep.STEP)
                        },
                        onIntent = { intents += it },
                    )
                }
            }
        }
        onNodeWithTag(CheckersTutorialTags.Overlay).assertExists()
        onNodeWithTag(CheckersTutorialTags.Skip).performClick()
        assertEquals(CheckersStore.Intent.SkipTutorial, intents.last())
    }
}
