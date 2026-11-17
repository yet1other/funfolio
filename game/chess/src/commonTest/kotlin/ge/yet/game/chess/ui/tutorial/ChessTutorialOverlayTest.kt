package ge.yet.game.chess.ui.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.chess.component.game.store.ChessStore
import ge.yet.game.chess.component.game.store.ChessTutorialStep
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.sq
import ge.yet.game.chess.ui.board.BoardGeometry
import ge.yet.game.chess.ui.chessState
import ge.yet.game.chess.ui.screen.game.ChessScreen
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChessTutorialOverlayTest {
    private val geometry = BoardGeometry(cell = 40f, margin = 14f, flipped = false)

    @Test
    fun each_step_spotlights_the_piece_to_act_on_and_the_finger_ends_on_the_target() {
        val knight = chessTutorialScene(ChessTutorialStep.SELECT_KNIGHT, ChessStore.State(), geometry)
        assertEquals(listOf(geometry.cellRect(sq("b1"))), knight.spotlights)
        assertEquals(geometry.cellCenter(sq("b1")), knight.finger.last())

        val dots = chessState(fen = ChessTutorialStep.KNIGHT_FEN) { rules -> copy(targets = rules.legalMovesFrom(sq("b1"))) }
        val move = chessTutorialScene(ChessTutorialStep.MOVE_KNIGHT, dots, geometry)
        assertEquals(1 + dots.targets.size, move.spotlights.size)
        assertEquals(geometry.cellCenter(sq("c3")), move.finger.last())

        val rook = chessTutorialScene(ChessTutorialStep.CAPTURE_WITH_ROOK, ChessStore.State(), geometry)
        assertEquals(geometry.cellCenter(sq("h1")), rook.finger.first())
        assertEquals(geometry.cellCenter(sq("h3")), rook.finger.last())
        assertTrue(rook.spotlights.single().contains(geometry.cellCenter(sq("h2"))), "one spotlight spans the drag")
    }

    @Test
    fun skip_sends_the_skip_intent() = runComposeUiTest {
        val intents = mutableListOf<ChessStore.Intent>()
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(
                        state = chessState(fen = ChessTutorialStep.KNIGHT_FEN, setup = ChessSetup(mode = ChessMode.TWO_PLAYERS)) {
                            copy(tutorial = ChessTutorialStep.SELECT_KNIGHT)
                        },
                        onIntent = { intents += it },
                    )
                }
            }
        }
        onNodeWithTag(ChessTutorialTags.Overlay).assertExists()
        onNodeWithTag(ChessTutorialTags.Skip).performClick()
        assertEquals(ChessStore.Intent.SkipTutorial, intents.last())
    }
}
