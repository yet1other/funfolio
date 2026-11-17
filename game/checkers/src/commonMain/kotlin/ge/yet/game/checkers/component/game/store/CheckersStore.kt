package ge.yet.game.checkers.component.game.store

import com.arkivanov.mvikotlin.core.store.Store
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.component.game.CheckersVisualEvent
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersPosition
import ge.yet.game.checkers.domain.model.CheckersSideChoice
import ge.yet.game.checkers.domain.rules.CheckersMove

internal interface CheckersStore : Store<CheckersStore.Intent, CheckersStore.State, CheckersStore.Label> {
    sealed interface Intent {
        data class TapSquare(val square: Int) : Intent

        /** A drag from [from] released after passing over [through] (in order), ending on the last one. */
        data class Drag(val from: Int, val through: List<Int>) : Intent

        data object Undo : Intent
        data object Hint : Intent
        data object OpenNewGame : Intent
        data object DismissNewGame : Intent
        data class EditDraft(val draft: CheckersDraft) : Intent
        data object StartGame : Intent
        data object Resign : Intent
        data object SkipTutorial : Intent
        data object DismissNote : Intent
    }

    data class CheckersDraft(
        val mode: CheckersMode = CheckersMode.AI,
        val level: CheckersAiLevel = CheckersAiLevel.CASUAL,
        val side: CheckersSideChoice = CheckersSideChoice.WHITE,
    )

    data class Thinking(val id: Long, val maxMillis: Long)

    data class State(
        val loading: Boolean = true,
        val position: CheckersPosition? = null,
        val selected: Int? = null,
        /** Legal steps of the selected man or king (no capture is possible). */
        val steps: List<CheckersMove> = emptyList(),
        /** The stitch path being built: the selected piece's square, then each chosen landing. */
        val path: List<Int> = emptyList(),
        /** Landings that may follow [path] (knot outlines). */
        val landings: List<Int> = emptyList(),
        val thinking: Thinking? = null,
        val hint: CheckersMove? = null,
        val sheetOpen: Boolean = false,
        val draft: CheckersDraft = CheckersDraft(),
        val tutorial: CheckersTutorialStep? = null,
        val tutorialSeen: Boolean = false,
        val levelsBeaten: Set<Int> = emptySet(),
        val corruptSave: Boolean = false,
        val active: Boolean = true,
        val event: CheckersVisualEvent? = null,
        val newBestLevel: Int? = null,
    ) {
        val undoAvailable: Boolean
            get() {
                val p = position ?: return false
                if (tutorial != null || p.isOver || p.plies.isEmpty()) return false
                return if (p.setup.mode == CheckersMode.AI) p.plies.any { p.setup.isHuman(it.color) && it.color == p.setup.humanColor } else true
            }

        val hintAvailable: Boolean
            get() {
                val p = position ?: return false
                return tutorial == null && p.setup.mode == CheckersMode.AI && p.setup.level.offersHint &&
                    p.humanToMove && thinking == null && hint == null
            }
    }

    sealed interface Label {
        data class GameEnded(val gameId: Long) : Label
    }
}

/** The three wordless tutorial steps from the brief. */
internal enum class CheckersTutorialStep {
    /** Tap a man, then tap a dot. */
    STEP,

    /** A capture is mandatory: tap the landing knot. */
    CAPTURE,

    /** A double jump: tap two knots, and the thread tightens. */
    DOUBLE_JUMP;

    companion object {
        const val STEP_FEN = "w:c3,g3:b8,h8"
        const val CAPTURE_FEN = "w:c3,g3:d4,b8"
        const val DOUBLE_FEN = "w:a1,h2:b2,b4,d4,h8"
    }
}
