package ge.yet.game.chess.ui.screen.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.chess.component.game.store.ChessStore
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.sq
import ge.yet.game.chess.ui.board.CellTagPrefix
import ge.yet.game.chess.ui.chessState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChessScreenTest {
    private val host = "chess_test_host"

    @Test
    fun portrait_puts_the_strip_above_and_below_a_square_centred_board() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp).testTag(host)) { ChessScreen(state = chessState(), onIntent = {}) }
            }
        }
        val board = onNodeWithTag(ChessScreenTags.Board).getUnclippedBoundsInRoot()
        val strip = onNodeWithTag(ChessScreenTags.MoveStrip).getUnclippedBoundsInRoot()
        val root = onNodeWithTag(host).getUnclippedBoundsInRoot()
        assertEquals((board.right - board.left).value, (board.bottom - board.top).value, absoluteTolerance = 0.5f)
        assertTrue(strip.top >= board.bottom, "the move strip sits below the board")
        assertEquals(((root.left + root.right) / 2).value, ((board.left + board.right) / 2).value, absoluteTolerance = 1f)
        assertTrue((board.right - board.left).value >= 288f, "the board keeps at least 36 dp cells")
    }

    @Test
    fun landscape_puts_the_strip_beside_the_board() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = true) {
                Box(Modifier.size(844.dp, 390.dp).testTag(host)) { ChessScreen(state = chessState(), onIntent = {}) }
            }
        }
        val board = onNodeWithTag(ChessScreenTags.Board).getUnclippedBoundsInRoot()
        val strip = onNodeWithTag(ChessScreenTags.MoveStrip).getUnclippedBoundsInRoot()
        assertTrue(strip.left >= board.right, "the move strip sits beside the board")
        assertEquals((board.right - board.left).value, (board.bottom - board.top).value, absoluteTolerance = 0.5f)
    }

    @Test
    fun cells_read_their_content_and_tap_through_accessibility() = runComposeUiTest {
        val intents = mutableListOf<ChessStore.Intent>()
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(
                        state = chessState(listOf("e4")) { rules -> copy(selected = sq("g8").let { null }) },
                        onIntent = { intents += it },
                    )
                }
            }
        }
        onNodeWithContentDescription("e1, white king", substring = true).assertExists()
        onNodeWithContentDescription("e3, empty", substring = true).assertExists()
        onNodeWithContentDescription("e4, white pawn, last move from e2", substring = true).assertExists()
        onNodeWithTag("${CellTagPrefix}g8").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf<ChessStore.Intent>(ChessStore.Intent.TapSquare(sq("g8"))), intents)
    }

    @Test
    fun the_selected_piece_and_its_targets_are_announced() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(
                        state = chessState(setup = ChessSetup(mode = ChessMode.TWO_PLAYERS)) { rules ->
                            copy(selected = sq("g1"), targets = rules.legalMovesFrom(sq("g1")))
                        },
                        onIntent = {},
                    )
                }
            }
        }
        onNodeWithContentDescription("g1, white knight, selected", substring = true).assertExists()
        onNodeWithContentDescription("f3, empty, legal move", substring = true).assertExists()
        onNodeWithContentDescription("h3, empty, legal move", substring = true).assertExists()
    }

    @Test
    fun check_is_announced_on_the_kings_cell() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(state = chessState(listOf("e4", "f5", "Qh5+"), setup = ChessSetup(mode = ChessMode.TWO_PLAYERS)), onIntent = {})
                }
            }
        }
        onNodeWithContentDescription("e8, black king, check", substring = true).assertExists()
    }

    @Test
    fun promotion_picker_offers_four_named_tiles() = runComposeUiTest {
        val intents = mutableListOf<ChessStore.Intent>()
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(
                        state = chessState(fen = "8/P6k/8/8/8/8/8/K7 w - - 0 1", setup = ChessSetup(mode = ChessMode.TWO_PLAYERS)) {
                            copy(promotion = ChessStore.PendingPromotion(sq("a7"), sq("a8")))
                        },
                        onIntent = { intents += it },
                    )
                }
            }
        }
        listOf("queen", "rook", "bishop", "knight").forEach {
            onNodeWithContentDescription("Promote to $it").assertExists()
        }
        onNodeWithContentDescription("Promote to rook").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(ChessStore.Intent.Promote(ge.yet.game.chess.domain.rules.ChessPieceType.ROOK), intents.last())
    }

    @Test
    fun hint_is_offered_only_at_levels_one_to_three() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(
                        state = chessState(setup = ChessSetup(mode = ChessMode.AI, level = ge.yet.game.chess.ai.ChessAiLevel.EXPERT)),
                        onIntent = {},
                    )
                }
            }
        }
        onNodeWithText("Hint").assertDoesNotExist()
        onNodeWithText("Undo").assertExists()
        onNodeWithText("New game").assertExists()
    }
}
