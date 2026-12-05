package ge.yet.game.poker.component.game.store

import com.arkivanov.mvikotlin.core.store.Store
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.component.game.PokerVisualEvent
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.ActionOptions
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.HandValue
import ge.yet.game.poker.domain.model.PokerHand
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.engine.PokerRules
import ge.yet.game.poker.engine.RaisePreset
import kotlin.time.TimeMark

internal interface PokerStore : Store<PokerStore.Intent, PokerStore.State, PokerStore.Label> {
    sealed interface Intent {
        /** Fold (only on your turn; allowed even when a check is free). */
        data object Fold : Intent

        /** Check (only when nothing is owed). */
        data object Check : Intent

        /** Call the bet, or all-in for less. */
        data object Call : Intent

        /** Opens the raise panel at the minimum raise (only when a raise is allowed). */
        data object OpenRaise : Intent

        /**
         * Sets the raise panel's value. [snap] (the slider) snaps to the nearest stop; a typed
         * value is kept as typed and checked on [ConfirmRaise].
         */
        data class SetRaise(val value: Int, val snap: Boolean = true) : Intent

        /** A preset pill: Min, ½ pot, Pot, All-in. */
        data class SetRaisePreset(val preset: RaisePreset) : Intent

        /** "Raise to N": raises, or refuses a value outside the legal range ([PokerVisualEvent.RaiseRefused]). */
        data object ConfirmRaise : Intent

        /** Closes the raise panel. */
        data object CancelRaise : Intent

        /** "Next hand" after a hand is over. */
        data object NextHand : Intent

        /** A tap during the showdown hold ends it early. */
        data object SkipShowdown : Intent

        /** A tap on your hole cards shows (or hides) your live best hand. */
        data object ToggleLiveHand : Intent

        /** Opens the new-table sheet (from a result panel: "Change table"). */
        data object OpenNewTable : Intent

        /** Closes the sheet over a table still in play. */
        data object DismissNewTable : Intent

        data class EditDraft(val draft: PokerDraft) : Intent

        /** "Sit down": a new table with the sheet's draft. */
        data object NewTable : Intent

        /** "Free new table" / "New table" from a result: the same setup, 2 000 chips each. */
        data object FreeNewTable : Intent

        /** ⋯ → Leave table: asks first. */
        data object AskLeave : Intent
        data object DismissLeave : Intent

        /** "Leave this table? Your chips reset." confirmed: the table ends ([TableEnd.LEFT]). */
        data object ConfirmLeave : Intent

        /** The screen played the event [id]; a recreated screen will not play it again. */
        data class EventPlayed(val id: Long) : Intent

        data object CompleteTutorial : Intent

        /** The four-colour card option (as in Solitaire). */
        data class SetFourColour(val enabled: Boolean) : Intent

        /** Dismisses the "saved table could not be read" note. */
        data object DismissNote : Intent
    }

    /** The new-table sheet's choices. */
    data class PokerDraft(
        val seats: Int = 6,
        val level: PokerAiLevel = PokerAiLevel.STEADY,
    )

    /** An AI seat is choosing: its plate's bar fills from [startedAt] over [thinkMillis]. */
    data class PokerThinking(
        val seat: Int,
        val startedAt: TimeMark,
        /** The think time drawn for this action: the bar's length, and the earliest the seat acts. */
        val thinkMillis: Long,
        /** The level's deadline: the search stops by then. */
        val maxMillis: Long,
    )

    /** The raise panel: the value it shows ("Raise to 240"). */
    data class RaisePanel(val value: Int)

    /** What the note line says. */
    sealed interface Note {
        /** Your turn: [toCall] chips to call (0: you may check). */
        data class YourTurn(val toCall: Int) : Note

        data class Thinking(val seat: Int) : Note

        /** "Kip raises to 120", "Mo folds", "Ada checks", "Rui calls 40", "Lev is all-in for 380". */
        data class Acted(val seat: Int, val kind: ActionKind, val amount: Int, val betTo: Int, val allIn: Boolean) : Note

        /** "Kip wins 480 · Two pair, kings and sevens"; a split names every winner. [value] is null without a showdown. */
        data class Won(val winners: List<Int>, val amount: Int, val value: HandValue?) : Note
    }

    data class State(
        val loading: Boolean = true,
        val record: PokerRecord? = null,
        /** True while [record] is only the table under the new-table sheet: nothing is dealt or saved yet. */
        val preview: Boolean = false,
        val sheetOpen: Boolean = false,
        val draft: PokerDraft = PokerDraft(),
        val thinking: PokerThinking? = null,
        /** The hole cards are flying out: nobody acts yet. */
        val dealing: Boolean = false,
        /** A finished street waits a moment before the next one is dealt. */
        val streetPause: Boolean = false,
        /** A hand just ended: the pot goes to its winner in a moment ([PokerVisualEvent.HandWon]). */
        val settling: Boolean = false,
        /** The showdown holds the face-up hands (2 400 ms or until a tap). */
        val showdownHold: Boolean = false,
        val raisePanel: RaisePanel? = null,
        val leaveDialogOpen: Boolean = false,
        /** Your live best hand is shown (cards lifted and underlined). */
        val liveHandShown: Boolean = false,
        val fourColour: Boolean = false,
        val tutorialSeen: Boolean = false,
        /** Your best stack at any table (all time). */
        val bestStack: Int = 0,
        val levelsBeaten: Set<Int> = emptySet(),
        val corruptSave: Boolean = false,
        val active: Boolean = true,
        val event: PokerVisualEvent? = null,
        /** The id of the last event the screen played. */
        val playedEventId: Long = 0,
    ) {
        val table: PokerTable? get() = record?.table
        val hand: PokerHand? get() = record?.hand
        val setup: PokerSetup? get() = record?.setup

        /** The event the screen still has to play; null after a recreation once it was played. */
        val pendingEvent: PokerVisualEvent? get() = event?.takeIf { it.id != playedEventId }

        val tableOver: Boolean get() = record?.end != null

        /** It is your turn in the hand (the table may still be dealing). */
        val humanToAct: Boolean
            get() {
                val hand = hand ?: return false
                return !preview && !tableOver && !hand.isComplete && hand.toAct == PokerRecord.HUMAN
            }

        /** You may act right now: the action row is enabled. */
        val interactive: Boolean
            get() = !loading && active && !sheetOpen && !leaveDialogOpen && !dealing && humanToAct

        /** Your options while [interactive]. */
        val options: ActionOptions? get() = if (interactive) PokerRules.options(hand!!) else null

        val canCheck: Boolean get() = options?.canCheck == true
        val canCall: Boolean get() = options?.let { !it.canCheck } == true
        val canRaise: Boolean get() = options?.canRaise == true

        /** "Call 40": what a call costs (0 when you may check). */
        val callAmount: Int get() = options?.toCall ?: 0

        /** The raise slider's stops while the panel is open. */
        val raiseSteps: List<Int> get() = options?.let(PokerRules::raiseSteps) ?: emptyList()

        /** "Next hand" replaces the action row. */
        val nextHandShown: Boolean
            get() = !loading && !preview && !tableOver && hand?.isComplete == true && !settling && !showdownHold

        /** Your best hand with the board so far (named on your plate). */
        val liveHand: HandValue? get() = hand?.let { PokerRules.handOf(it, PokerRecord.HUMAN) }

        /** The seat whose status pill is tinted: the last seat that acted this hand. */
        val lastActor: Int? get() = (hand?.history?.lastOrNull { it is HandEvent.Action } as HandEvent.Action?)?.seat

        val note: Note?
            get() {
                val hand = hand ?: return null
                if (preview) return null
                hand.result?.let { result ->
                    val winners = result.winners
                    val best = winners.mapNotNull { result.values[it] }.maxOrNull()
                    return Note.Won(winners, result.winnings.sum(), best)
                }
                thinking?.let { return Note.Thinking(it.seat) }
                if (humanToAct && !dealing) return Note.YourTurn(PokerRules.options(hand)?.toCall ?: 0)
                val last = hand.history.lastOrNull { it is HandEvent.Action } as HandEvent.Action? ?: return null
                return Note.Acted(last.seat, last.kind, last.amount, last.betTo, last.allIn)
            }
    }

    sealed interface Label {
        /** Table [tableId] ended ([end]): the result panel opens. */
        data class TableEnded(val tableId: Long, val end: TableEnd) : Label
    }
}
