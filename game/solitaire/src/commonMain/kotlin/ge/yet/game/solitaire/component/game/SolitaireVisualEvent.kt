package ge.yet.game.solitaire.component.game

import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.Suit

/**
 * A one-shot table event. One action can publish several (a move, the card it revealed, the
 * suit it completed), each with its own increasing [id]. The screen plays each event once; the
 * store keeps the id of the last event the screen played
 * ([ge.yet.game.solitaire.component.game.store.SolitaireStore.State.playedEventId]), so a
 * recreated screen shows the settled table and never plays an event again.
 */
internal sealed interface SolitaireVisualEvent {
    val id: Long

    /** A new deal (or a replay) was dealt. */
    data class Dealt(override val id: Long) : SolitaireVisualEvent

    /** The stock turned [cards] onto the waste (the last one on top). */
    data class StockTurned(override val id: Long, val cards: List<Card>) : SolitaireVisualEvent

    /** The waste went back to the stock. */
    data class Recycled(override val id: Long) : SolitaireVisualEvent

    /**
     * [cards] (the head first) moved by [move]. [points] is the move's own score change (+5 waste to
     * tableau, +10 to a foundation, −15 back from one); a reveal's +5 comes as [Revealed].
     */
    data class Moved(override val id: Long, val move: Move, val cards: List<Card>, val points: Int) : SolitaireVisualEvent

    /** [card] landed on its foundation (popup S "+10" by the foundation). */
    data class ToFoundation(override val id: Long, val card: Card, val points: Int) : SolitaireVisualEvent

    /** The top card of [column] turned face up (popup S "+5" by the card). */
    data class Revealed(override val id: Long, val column: Int, val card: Card, val points: Int) : SolitaireVisualEvent

    /** The King of [suit] landed: popup M "Spades complete". */
    data class SuitComplete(override val id: Long, val suit: Suit) : SolitaireVisualEvent

    /** Undo took back [move]. */
    data class Undone(override val id: Long, val move: Move) : SolitaireVisualEvent

    /** A tap, drop or move of [card] was refused (null: the stock tap had nothing to turn). */
    data class Refused(override val id: Long, val card: Card?) : SolitaireVisualEvent

    /** Step [index] (0-based) of the automatic finish moved [card] to its foundation. */
    data class FinishStep(override val id: Long, val index: Int, val card: Card) : SolitaireVisualEvent

    /** The automatic finish started (popup L "Finishing"). */
    data class Finishing(override val id: Long) : SolitaireVisualEvent

    /** All 52 cards are home (popup XL "Solved"). */
    data class Won(override val id: Long, val score: Int) : SolitaireVisualEvent
}
