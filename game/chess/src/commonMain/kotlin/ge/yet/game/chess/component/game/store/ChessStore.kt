package ge.yet.game.chess.component.game.store

import com.arkivanov.mvikotlin.core.store.Store
import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.component.game.ChessVisualEvent
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessPosition
import ge.yet.game.chess.domain.model.ChessSideChoice
import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessPieceType

internal interface ChessStore : Store<ChessStore.Intent, ChessStore.State, ChessStore.Label> {
    sealed interface Intent {
        /** A tap on a board cell (tap-tap selection and moving). */
        data class TapSquare(val square: Int) : Intent

        /** A drag of the piece on [from] released over [to]. */
        data class Drop(val from: Int, val to: Int) : Intent

        /** The promotion picker result; null cancels the move. */
        data class Promote(val type: ChessPieceType?) : Intent

        data object Undo : Intent
        data object Hint : Intent
        data object OpenNewGame : Intent
        data object DismissNewGame : Intent
        data class EditDraft(val draft: ChessDraft) : Intent
        data object StartGame : Intent
        data object Resign : Intent
        data object SkipTutorial : Intent
        data object DismissNote : Intent
    }

    /** The new-game sheet's choices. */
    data class ChessDraft(
        val mode: ChessMode = ChessMode.AI,
        val level: ChessAiLevel = ChessAiLevel.CASUAL,
        val side: ChessSideChoice = ChessSideChoice.WHITE,
    )

    data class PendingPromotion(val from: Int, val to: Int)

    /** The AI is thinking; [id] restarts the UI's think bar. */
    data class Thinking(val id: Long, val maxMillis: Long)

    data class State(
        val loading: Boolean = true,
        val position: ChessPosition? = null,
        val selected: Int? = null,
        val targets: List<ChessMove> = emptyList(),
        val promotion: PendingPromotion? = null,
        val thinking: Thinking? = null,
        val hint: ChessMove? = null,
        val sheetOpen: Boolean = false,
        val draft: ChessDraft = ChessDraft(),
        val tutorial: ChessTutorialStep? = null,
        val tutorialSeen: Boolean = false,
        val levelsBeaten: Set<Int> = emptySet(),
        val corruptSave: Boolean = false,
        val active: Boolean = true,
        val event: ChessVisualEvent? = null,
        /** The AI level the player beat for the first time in the game that just ended. */
        val newBestLevel: Int? = null,
    ) {
        val undoAvailable: Boolean
            get() {
                val p = position ?: return false
                if (tutorial != null || p.isOver || p.plies.isEmpty()) return false
                return if (p.setup.mode == ChessMode.AI) p.plies.any { p.setup.isHuman(it.color) } else true
            }

        val hintAvailable: Boolean
            get() {
                val p = position ?: return false
                return tutorial == null && p.setup.mode == ChessMode.AI && p.setup.level.offersHint &&
                    p.humanToMove && thinking == null && hint == null
            }
    }

    sealed interface Label {
        /** The game [gameId] just ended (mate, draw or resignation). */
        data class GameEnded(val gameId: Long) : Label
    }
}

/** The three wordless tutorial steps from the brief. */
internal enum class ChessTutorialStep {
    /** Tap the knight. */
    SELECT_KNIGHT,

    /** Tap one of its dots. */
    MOVE_KNIGHT,

    /** Drag the rook onto the pawn. */
    CAPTURE_WITH_ROOK;

    companion object {
        const val KNIGHT_FEN = "4k3/7p/8/8/8/8/P7/1N2K3 w - - 0 1"
        const val ROOK_FEN = "4k3/8/8/8/8/7p/8/4K2R w - - 0 1"
    }
}
