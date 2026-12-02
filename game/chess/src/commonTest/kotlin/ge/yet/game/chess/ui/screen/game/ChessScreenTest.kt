package ge.yet.game.chess.ui.screen.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import ge.yet.game.chess.ui.screen.game.sheet.ChessSheetTags
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChessScreenTest {
    private val host = "chess_test_host"

    @Test
    fun portrait_stacks_from_the_top_with_a_full_width_board() = runComposeUiTest {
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
        // Canvas: the board uses the width less 6 dp a side, and the stack starts at the top, not centred.
        assertEquals((root.right - root.left).value - 12f, (board.right - board.left).value, absoluteTolerance = 8f)
        assertTrue((board.top - root.top).value < 60f, "the board sits under the opponent row, ${board.top - root.top}")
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
        // New game is never a primary button during play: it lives in the overflow.
        onNodeWithText("New game").assertDoesNotExist()
        onNodeWithContentDescription("More").assertExists()
    }

    @Test
    fun vs_ai_the_overflow_holds_new_game_and_resign() = runComposeUiTest {
        val intents = mutableListOf<ChessStore.Intent>()
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(state = chessState(listOf("e4", "e5")), onIntent = { intents += it })
                }
            }
        }
        onNodeWithText("Hint").assertExists()
        onNodeWithContentDescription("More").performClick()
        onNodeWithText("Resign").assertExists()
        onNodeWithText("New game").performClick()
        assertEquals<ChessStore.Intent>(ChessStore.Intent.OpenNewGame, intents.last())
    }

    @Test
    fun two_players_offer_undo_and_flip_and_flip_turns_the_rows() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = true) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(state = chessState(listOf("e4"), setup = ChessSetup(mode = ChessMode.TWO_PLAYERS)), onIntent = {})
                }
            }
        }
        onNodeWithText("Hint").assertDoesNotExist()
        val blackTab = onNodeWithText("Black · to move").assertIsSelected().getUnclippedBoundsInRoot()
        val whiteTab = onNodeWithText("White").assertIsNotSelected().getUnclippedBoundsInRoot()
        assertTrue(blackTab.top < whiteTab.top, "Black plays from the top")
        onNodeWithText("Flip").performClick()
        val flippedBlack = onNodeWithText("Black · to move").getUnclippedBoundsInRoot()
        val flippedWhite = onNodeWithText("White").getUnclippedBoundsInRoot()
        assertTrue(flippedBlack.top > flippedWhite.top, "after Flip Black sits at the bottom")
    }

    @Test
    fun rows_name_the_sides_and_mark_check() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(state = chessState(listOf("e4", "f5", "Qh5+")), onIntent = {})
                }
            }
        }
        onNodeWithText("You · White").assertIsNotSelected()
        onNodeWithText("Black").assertIsSelected()
        onNodeWithText("+ Check").assertExists()
    }

    @Test
    fun the_strip_shows_the_last_pairs_and_opens_all_moves() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    ChessScreen(state = chessState(listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "a6")), onIntent = {})
                }
            }
        }
        onNodeWithText("2.", useUnmergedTree = true).assertExists()
        onNodeWithText("3.", useUnmergedTree = true).assertExists()
        onNodeWithText("1.", useUnmergedTree = true).assertDoesNotExist()
        onNodeWithText("a6", useUnmergedTree = true).assertExists()
        onNodeWithTag(ChessScreenTags.MoveStrip).performClick()
        waitForIdle()
        onNodeWithTag(ChessSheetTags.Moves).assertExists()
    }

    @Test
    fun an_empty_game_shows_the_strip_with_an_empty_line() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) { ChessScreen(state = chessState(), onIntent = {}) }
            }
        }
        onNodeWithText("No moves yet", useUnmergedTree = true).assertExists()
        onNodeWithText("All moves", useUnmergedTree = true).assertExists()
    }
}
