package ge.yet.game.backgammon.component.game.store

import com.arkivanov.mvikotlin.core.store.Store
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.component.game.BackgammonTarget
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonSideChoice
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.engine.BackgammonRules

internal interface BackgammonStore : Store<BackgammonStore.Intent, BackgammonStore.State, BackgammonStore.Label> {
    sealed interface Intent {
        /** The side to move rolls (a human turn only). */
        data object Roll : Intent

        /** A tap on a point, the bar or the tray: selects a checker, or moves the selected one there. */
        data class Tap(val target: BackgammonTarget) : Intent

        /** Plays exactly this legal checker move (for example from a list of moves). */
        data class Move(val move: CheckerMove) : Intent

        /** A drag of the top checker on [from] released over [to]. */
        data class Drop(val from: BackgammonTarget, val to: BackgammonTarget) : Intent

        /** Takes back the last checker move of this turn. */
        data object Undo : Intent

        /** Ends the turn once every playable die is used. */
        data object Done : Intent

        /** Shows the Club evaluation's best next single move (levels 1–3). */
        data object Hint : Intent

        data object OpenNewGame : Intent
        data object DismissNewGame : Intent
        data class EditDraft(val draft: BackgammonDraft) : Intent

        /** Starts a new game with the sheet's draft. */
        data object NewGame : Intent

        /** The player (in two-player mode, the side to move) resigns: the opponent wins a single game. */
        data object Resign : Intent

        /** From the result: the panel closes and the final board stays read-only. */
        data object Review : Intent

        /** The screen played the event [id]; a recreated screen will not play it again. */
        data class EventPlayed(val id: Long) : Intent

        data object CompleteTutorial : Intent
        data object DismissNote : Intent
    }

    /** The new-game sheet's choices. */
    data class BackgammonDraft(
        val mode: BackgammonMode = BackgammonMode.AI,
        val level: BackgammonAiLevel = BackgammonAiLevel.CASUAL,
        val side: BackgammonSideChoice = BackgammonSideChoice.WHITE,
    )

    data class State(
        val loading: Boolean = true,
        val record: BackgammonRecord? = null,
        /** The picked-up checker: a point or the bar of the side to move. */
        val selected: BackgammonTarget? = null,
        /** The legal moves of the selected checker (its target rings). */
        val targets: List<CheckerMove> = emptyList(),
        /** Every legal next single move of the side to move (empty when it is not a human's turn to move). */
        val legalMoves: List<CheckerMove> = emptyList(),
        val hint: CheckerMove? = null,
        /** The AI is choosing its play. */
        val thinking: Boolean = false,
        /** The side to move rolled and cannot play: "No legal move" until the turn passes. */
        val noLegalMove: Boolean = false,
        val sheetOpen: Boolean = false,
        val draft: BackgammonDraft = BackgammonDraft(),
        val levelsBeaten: Set<Int> = emptySet(),
        val tutorialSeen: Boolean = false,
        val corruptSave: Boolean = false,
        val active: Boolean = true,
        /** After Review: the finished board is read-only. */
        val reviewing: Boolean = false,
        val event: BackgammonVisualEvent? = null,
        /** The id of the last event the screen played. */
        val playedEventId: Long = 0,
        /** The AI level the player beat for the first time in the game that just ended. */
        val newBestLevel: Int? = null,
    ) {
        val game: BackgammonGame? get() = record?.game

        /** The event the screen still has to play; null after a recreation once it was played. */
        val pendingEvent: BackgammonVisualEvent? get() = event?.takeIf { it.id != playedEventId }

        val humanToMove: Boolean
            get() {
                val record = record ?: return false
                return !record.game.isOver && record.setup.isHuman(record.game.sideToMove)
            }

        val canRoll: Boolean get() = interactive && game?.rolled == false

        val canUndo: Boolean get() = interactive && game?.turnMoves?.isNotEmpty() == true

        val canDone: Boolean
            get() {
                val game = game ?: return false
                return interactive && game.rolled && legalMoves.isEmpty()
            }

        val hintAvailable: Boolean
            get() {
                val record = record ?: return false
                return interactive && record.setup.mode == BackgammonMode.AI && record.setup.level.offersHint &&
                    legalMoves.isNotEmpty() && hint == null
            }

        fun pips(side: BackgammonSide): Int = record?.let { BackgammonRules.pipCount(it.game.board, side) } ?: 0

        /** The human may act on the table right now. */
        val interactive: Boolean get() = !loading && active && !reviewing && !thinking && humanToMove
    }

    sealed interface Label {
        /** The game [gameId] just ended (borne off or resigned). */
        data class GameEnded(val gameId: Long) : Label
    }
}
