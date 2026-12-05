package ge.yet.game.poker.component.game

import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandValue
import ge.yet.game.poker.domain.model.Street

/**
 * A one-shot table event. The screen plays its motion once per [id]; the store keeps the id of
 * the last event the screen played
 * ([ge.yet.game.poker.component.game.store.PokerStore.State.playedEventId]), so a recreated
 * screen shows the settled table and never plays the last event again.
 */
internal sealed interface PokerVisualEvent {
    val id: Long

    /**
     * Hand [handNumber] was dealt: two cards each to [seats] (in dealing order, from the small
     * blind), one at a time ([ge.yet.game.poker.component.game.store.PokerStoreFactory.DEAL_CARD_MILLIS]
     * per card), after the blinds were posted.
     */
    data class Dealt(override val id: Long, val handNumber: Int, val seats: List<Int>) : PokerVisualEvent

    /**
     * [seat] acted: [amount] chips went in, its bet on this street is now [betTo]. When the hand
     * is at `STREET_END` after it, the street's bets slide into the ledger (its new line).
     */
    data class Acted(
        override val id: Long,
        val seat: Int,
        val kind: ActionKind,
        val amount: Int,
        val betTo: Int,
        val allIn: Boolean,
    ) : PokerVisualEvent

    /** The [street]'s community [cards] were dealt (they flip, 80 ms apart). */
    data class StreetDealt(override val id: Long, val street: Street, val cards: List<Card>) : PokerVisualEvent

    /**
     * The hand was won. [winnings] by seat (what each collected). At a [showdown] the live
     * hands turn face up in [showOrder] and [values] names them; [winningCards] are the cards
     * of the best hand (they rise and get the mark underline). [tier] is the feedback tier.
     */
    data class HandWon(
        override val id: Long,
        val handNumber: Int,
        val winnings: List<Int>,
        val showdown: Boolean,
        val showOrder: List<Int>,
        val values: Map<Int, HandValue>,
        val winningCards: List<Card>,
        val tier: Tier,
    ) : PokerVisualEvent

    /** A typed raise [value] outside [minRaiseTo]..[maxRaiseTo] was refused: the value shakes. */
    data class RaiseRefused(override val id: Long, val value: Int, val minRaiseTo: Int, val maxRaiseTo: Int) : PokerVisualEvent

    /** You won the table (the XL moment). */
    data class TableWon(override val id: Long) : PokerVisualEvent

    /** You ran out of chips. */
    data class Bust(override val id: Long) : PokerVisualEvent

    /** The win feedback tier (brief "Feedback and rewards"). */
    enum class Tier {
        /** "+120" at the winner's plate. */
        S,

        /** A straight or better at a showdown: "+480 · Flush". */
        M,

        /** An all-in showdown: 16 flecks, "+1 260". */
        L,
    }
}
