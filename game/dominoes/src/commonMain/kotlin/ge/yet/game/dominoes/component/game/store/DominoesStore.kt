package ge.yet.game.dominoes.component.game.store

import com.arkivanov.mvikotlin.core.store.Store
import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.dominoes.domain.model.DominoesMatch
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.engine.DominoesRules
import kotlin.time.TimeMark

internal interface DominoesStore : Store<DominoesStore.Intent, DominoesStore.State, DominoesStore.Label> {
    sealed interface Intent {
        /**
         * A tap on a hand tile: selects it and rings its legal ends. A second tap on the
         * selected tile plays it when only one end is legal, otherwise drops the selection.
         * A tile that fits no end is refused.
         */
        data class SelectTile(val tile: Tile) : Intent

        /** A tap on an open end: plays the selected tile there, or refuses it. */
        data class PlayOn(val end: LineEnd) : Intent

        /** A drag of [tile] released over [end]. */
        data class Drop(val tile: Tile, val end: LineEnd) : Intent

        /** Drops the selection (Back, or a tap on the mat). */
        data object ClearSelection : Intent

        /** Draws one tile (only when the player cannot play). */
        data object Draw : Intent

        /** Passes (only when the player cannot play and the boneyard is empty). */
        data object Pass : Intent

        /** From the round result: deals the next round. */
        data object NextRound : Intent

        data object OpenNewMatch : Intent
        data object DismissNewMatch : Intent
        data class EditDraft(val draft: DominoesDraft) : Intent

        /** Starts a new match with the sheet's draft. */
        data object NewMatch : Intent

        /** From a result: the panel closes and the table stays read-only. */
        data object Review : Intent

        /** The screen played the event [id]; a recreated screen will not play it again. */
        data class EventPlayed(val id: Long) : Intent

        data object CompleteTutorial : Intent
        data object DismissNote : Intent
    }

    /** The new-match sheet's choices. */
    data class DominoesDraft(
        val opponents: Int = 1,
        val level: DominoesAiLevel = DominoesAiLevel.CASUAL,
    )

    /** An AI seat is choosing: the plate shows "Thinking" with a bar filling from [startedAt]. */
    data class DominoesThinking(
        val seat: Int,
        val startedAt: TimeMark,
        /** The seat plays no sooner than this. */
        val minimumMillis: Long,
        /** The level's deadline: the search stops by then. */
        val maxMillis: Long,
    )

    /** What the note line says. */
    sealed interface Note {
        data object YourTurn : Note
        /** You cannot play: Draw is the primary action. */
        data object NoMatchDraw : Note
        /** You cannot play and the boneyard is empty: Pass is the primary action. */
        data object NoMatchPass : Note
        data class Thinking(val seat: Int) : Note
        data class Passes(val seat: Int) : Note
    }

    enum class PrimaryAction { NONE, DRAW, PASS }

    data class State(
        val loading: Boolean = true,
        val record: DominoesRecord? = null,
        /** True while [record] is only the table under the new-match sheet: nothing is played or saved yet. */
        val preview: Boolean = false,
        val selected: Tile? = null,
        /** The legal ends of the selected tile (its target rings). */
        val legalEnds: List<LineEnd> = emptyList(),
        /** Every legal play of the player (empty when it is not the player's turn). */
        val legalPlays: List<DominoesMove.Play> = emptyList(),
        val thinking: DominoesThinking? = null,
        /** The seat whose plate shows "Pass" (for 900 ms). */
        val passSeat: Int? = null,
        /** The round-end sequence (domino or block, points, match) is playing. */
        val roundEnding: Boolean = false,
        val sheetOpen: Boolean = false,
        val draft: DominoesDraft = DominoesDraft(),
        val levelsBeaten: Set<Int> = emptySet(),
        val tutorialSeen: Boolean = false,
        val corruptSave: Boolean = false,
        val active: Boolean = true,
        /** After Review: the table is read-only. */
        val reviewing: Boolean = false,
        val event: DominoesVisualEvent? = null,
        /** The id of the last event the screen played. */
        val playedEventId: Long = 0,
        /** The AI level the player beat for the first time in the match that just ended. */
        val newBestLevel: Int? = null,
    ) {
        val match: DominoesMatch? get() = record?.match
        val round: DominoesRound? get() = record?.round

        /** The event the screen still has to play; null after a recreation once it was played. */
        val pendingEvent: DominoesVisualEvent? get() = event?.takeIf { it.id != playedEventId }

        val humanToAct: Boolean
            get() {
                val round = round ?: return false
                return !preview && !round.isOver && round.toAct == DominoesRecord.HUMAN
            }

        /** The player may act on the table right now. */
        val interactive: Boolean get() = !loading && active && !reviewing && humanToAct

        val canDraw: Boolean get() = interactive && DominoesRules.canDraw(round!!)
        val canPass: Boolean get() = interactive && DominoesRules.canPass(round!!)

        val primaryAction: PrimaryAction
            get() = when {
                canDraw -> PrimaryAction.DRAW
                canPass -> PrimaryAction.PASS
                else -> PrimaryAction.NONE
            }

        val boneyardCount: Int get() = round?.boneyard?.size ?: 0

        val note: Note?
            get() {
                passSeat?.let { return Note.Passes(it) }
                thinking?.let { return Note.Thinking(it.seat) }
                return when (primaryAction) {
                    PrimaryAction.DRAW -> Note.NoMatchDraw
                    PrimaryAction.PASS -> Note.NoMatchPass
                    PrimaryAction.NONE -> if (interactive) Note.YourTurn else null
                }
            }
    }

    sealed interface Label {
        /** Round [round] of match [matchId] ended and the match goes on. */
        data class RoundEnded(val matchId: Long, val round: Int) : Label

        /** Match [matchId] ended. */
        data class MatchEnded(val matchId: Long) : Label
    }
}
