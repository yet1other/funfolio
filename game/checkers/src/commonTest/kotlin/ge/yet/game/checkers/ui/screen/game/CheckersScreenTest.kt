package ge.yet.game.checkers.ui.screen.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.sq
import ge.yet.game.checkers.ui.board.CellTagPrefix
import ge.yet.game.checkers.ui.checkersState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CheckersScreenTest {
    private val two = CheckersSetup(mode = CheckersMode.TWO_PLAYERS)

    @Test
    fun portrait_puts_the_strip_below_a_square_board() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp).testTag("host")) { CheckersScreen(state = checkersState(), onIntent = {}) }
            }
        }
        val board = onNodeWithTag(CheckersScreenTags.Board).getUnclippedBoundsInRoot()
        val strip = onNodeWithTag(CheckersScreenTags.MoveStrip).getUnclippedBoundsInRoot()
        assertEquals((board.right - board.left).value, (board.bottom - board.top).value, absoluteTolerance = 0.5f)
        assertTrue(strip.top >= board.bottom)
    }

    @Test
    fun landscape_puts_the_strip_beside_the_board() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = true) {
                Box(Modifier.size(844.dp, 390.dp)) { CheckersScreen(state = checkersState(), onIntent = {}) }
            }
        }
        val board = onNodeWithTag(CheckersScreenTags.Board).getUnclippedBoundsInRoot()
        val strip = onNodeWithTag(CheckersScreenTags.MoveStrip).getUnclippedBoundsInRoot()
        assertTrue(strip.left >= board.right)
    }

    @Test
    fun cells_read_men_kings_must_capture_and_light_cells() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) { CheckersScreen(state = checkersState(fen = "w:Kc3,e1:d4,Kh8", setup = two), onIntent = {}) }
            }
        }
        onNodeWithContentDescription("c3, white king, must capture", substring = true).assertExists()
        onNodeWithContentDescription("e1, white man").assertExists()
        onNodeWithContentDescription("d4, black man").assertExists()
        onNodeWithContentDescription("b1, not playable").assertExists()
    }

    @Test
    fun landings_are_numbered_and_tapping_a_cell_reports_it() = runComposeUiTest {
        val intents = mutableListOf<CheckersStore.Intent>()
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    CheckersScreen(
                        state = checkersState(fen = "w:a1,h2:b2,b4,d4,h8", setup = two) { r ->
                            val path = listOf(sq("a1"), sq("c3"))
                            copy(selected = sq("a1"), path = path, landings = r.nextLandings(path))
                        },
                        onIntent = { intents += it },
                    )
                }
            }
        }
        onNodeWithContentDescription("e5, empty, landing 2", substring = true).assertExists()
        onNodeWithContentDescription("a5, empty, landing 2", substring = true).assertExists()
        onNodeWithContentDescription("c3, empty, landing 1, on the path", substring = true).assertExists()
        onNodeWithContentDescription("Landing 1, 2 possible next").assertExists()
        onNodeWithTag("${CellTagPrefix}e5").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(CheckersStore.Intent.TapSquare(sq("e5")), intents.last())
    }
}
