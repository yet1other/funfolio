package ge.yet.game.poker.domain.model

/** The betting streets of one hand. */
internal enum class Street(val boardSize: Int) {
    PREFLOP(0),
    FLOP(3),
    TURN(4),
    RIVER(5),
}

/**
 * Where a hand stands.
 * - [BETTING]: [PokerHand.toAct] must act.
 * - [STREET_END]: the street's betting is over (or no seat can bet); the bets are in the
 *   ledger. [ge.yet.game.poker.engine.PokerRules.advance] deals the next street, or goes to the
 *   showdown after the river.
 * - [COMPLETE]: the pots are awarded ([PokerHand.result]) and the table's stacks are updated.
 */
internal enum class HandPhase { BETTING, STREET_END, COMPLETE }

/** A seat at the table. Seat 0 is you; the seats go clockwise. A seat with [out] has left the table. */
internal data class TableSeat(val stack: Int, val out: Boolean = false)

/**
 * One seat in the current hand.
 *
 * @property inHand dealt into this hand (false for a seat that is out).
 * @property stack the chips behind, not yet put in.
 * @property streetBet the chips put in on this street (swept into the ledger when it ends).
 * @property committed the chips put in this hand, [streetBet] included.
 * @property acted the seat acted since the last full bet or raise on this street.
 * @property actedAt the street's bet when the seat last acted: a seat that acted may raise again
 *   only when it faces at least a full raise since then (an all-in for less does not reopen).
 */
internal data class HandPlayer(
    val seat: Int,
    val inHand: Boolean,
    val hole: List<Card>,
    val stack: Int,
    val streetBet: Int = 0,
    val committed: Int = 0,
    val folded: Boolean = false,
    val acted: Boolean = false,
    val actedAt: Int = 0,
) {
    /** Still contesting the pot. */
    val live: Boolean get() = inHand && !folded

    /** Live with no chips behind. */
    val allIn: Boolean get() = live && stack == 0

    /** Live with chips behind: the seat can still bet. */
    val canBet: Boolean get() = live && stack > 0
}

/** The kind of a player's action, as the table shows it. */
internal enum class ActionKind { FOLD, CHECK, CALL, BET, RAISE }

/** One step of the hand, in order: the action history (public; hole cards are never in it). */
internal sealed interface HandEvent {
    /** [seat] posted a blind of [amount] ([big] for the big blind). */
    data class Blind(val seat: Int, val amount: Int, val big: Boolean, val allIn: Boolean) : HandEvent

    /**
     * [seat] acted on [street]. [amount] is the chips this action put in; [betTo] is the seat's
     * bet on the street after it (the "raise to" amount).
     */
    data class Action(
        val seat: Int,
        val street: Street,
        val kind: ActionKind,
        val amount: Int,
        val betTo: Int,
        val allIn: Boolean,
    ) : HandEvent

    /** The community cards of [street] were dealt. */
    data class Dealt(val street: Street, val cards: List<Card>) : HandEvent

    /** Nobody matched [amount] of [seat]'s bet on [street]: it went back to the seat's stack. */
    data class Returned(val seat: Int, val street: Street, val amount: Int) : HandEvent
}

/** One ruled line of the pot ledger: the chips that went in on [street]. */
internal data class LedgerLine(val street: Street, val amount: Int)

/** What the seat to act may do now. */
internal data class ActionOptions(
    val seat: Int,
    /** The chips a call puts in (capped at the stack: a short call is all-in). 0 when a check is possible. */
    val toCall: Int,
    val canCheck: Boolean,
    val canRaise: Boolean,
    /** The smallest legal "raise to" (or "bet"); equal to [maxRaiseTo] when only an all-in is left. */
    val minRaiseTo: Int,
    /** All-in: the seat's street bet plus its stack. */
    val maxRaiseTo: Int,
    /** True when nothing is bet on this street yet: the action is a Bet, not a Raise. */
    val isBet: Boolean,
    /** The street's bet the seat faces. */
    val currentBet: Int,
    /** Every chip in the pot now: the ledger plus the bets on this street. */
    val pot: Int,
)

/** A player's decision. A Bet is a [RaiseTo] when nothing is bet yet. */
internal sealed interface PokerAction {
    data object Fold : PokerAction
    data object Check : PokerAction
    data object Call : PokerAction
    data class RaiseTo(val amount: Int) : PokerAction
}

/** One pot after the hand: its [amount], the seats that could win it, and how it was split. */
internal data class PotShare(
    val amount: Int,
    val eligible: List<Int>,
    val winners: List<Int>,
    /** The chips each of [winners] got, in the same order (the odd chips go first left of the button). */
    val shares: List<Int>,
)

/** How a hand ended. */
internal data class HandResult(
    /** False when every other seat folded. */
    val showdown: Boolean,
    /** The main pot first, then the side pots in order of all-in size. */
    val pots: List<PotShare>,
    /** The order the hands were shown in (empty without a showdown). */
    val showOrder: List<Int>,
    /** Each shown seat's best hand. */
    val values: Map<Int, HandValue>,
    /** The chips each seat won, by seat index. */
    val winnings: List<Int>,
    /** Chips given back to a seat because nobody matched them (an uncalled bet), by seat index. */
    val returned: List<Int>,
) {
    /** The seats that won any chips, in seat order. */
    val winners: List<Int> get() = winnings.indices.filter { winnings[it] > 0 }
}

/**
 * One hand. Seats are table seats (all of them; [HandPlayer.inHand] is false for a seat that
 * is out). [deck] is the shuffled order: the hole cards are dealt from its start, one at a time
 * clockwise from the small blind, then the board follows (no burn cards).
 */
internal data class PokerHand(
    val number: Int,
    val seed: Long,
    val deck: List<Card>,
    val button: Int,
    val smallBlind: Int,
    val bigBlind: Int,
    val players: List<HandPlayer>,
    val board: List<Card>,
    val street: Street,
    val phase: HandPhase,
    /** The seat to act during [HandPhase.BETTING], else null. */
    val toAct: Int?,
    /** The highest bet on this street. */
    val currentBet: Int,
    /** The size of the last full bet or raise on this street: the minimum raise increment. */
    val lastRaiseSize: Int,
    /** The seat that bet or raised last on this street. */
    val lastAggressor: Int?,
    val ledger: List<LedgerLine>,
    val history: List<HandEvent>,
    val result: HandResult? = null,
) {
    val isComplete: Boolean get() = phase == HandPhase.COMPLETE

    /** Every chip put in this hand (the ledger plus the street's bets). */
    val pot: Int get() = players.sumOf { it.committed }

    fun player(seat: Int): HandPlayer = players[seat]
}

/** How often a seat folded when it faced a bet (Sharp reads yours). */
internal data class FoldStats(val faced: Int = 0, val folded: Int = 0) {
    val rate: Float get() = if (faced == 0) 0f else folded.toFloat() / faced
}

/**
 * The table: the seats, the button and the shuffle's generator state. [hand] is the current
 * hand, or the last one once it is complete; null before the first hand.
 */
internal data class PokerTable(
    val seats: List<TableSeat>,
    /** The dealer button; -1 before the first hand. */
    val button: Int,
    val rngState: Long,
    /** Hands dealt at this table. */
    val handsPlayed: Int,
    val hand: PokerHand?,
    val foldStats: List<FoldStats>,
) {
    val seatCount: Int get() = seats.size

    /** Every chip at the table: the stacks, plus the chips in a hand that is still running. */
    val totalChips: Int
        get() {
            val hand = hand
            return if (hand == null || hand.isComplete) seats.sumOf { it.stack } else hand.players.sumOf { it.stack + it.committed }
        }
}
