package ge.yet.game.poker.ui.board

import androidx.compose.runtime.Immutable
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandCategory
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.HandValue
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.PokerHand
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.engine.PokerPots
import ge.yet.game.poker.engine.Pot

/** What a seat's status pill says (brief "Seat plate", line 3). */
internal sealed interface Status {
    data class SmallBlind(val amount: Int) : Status
    data class BigBlind(val amount: Int) : Status
    data object Check : Status
    data class Call(val betTo: Int) : Status
    data class Bet(val betTo: Int) : Status
    data class Raise(val betTo: Int) : Status
    data class AllIn(val betTo: Int?) : Status
    data object Fold : Status
    data object Out : Status
}

/**
 * The pill of [seat] in [hand]: its fold, its last action on this street, its blind before it
 * acts, "All-in" on later streets, or null (two card backs).
 */
internal fun statusOf(hand: PokerHand, seat: Int): Status? {
    val player = hand.player(seat)
    if (!player.inHand) return Status.Out
    if (player.folded) return Status.Fold
    val last = hand.history.lastOrNull { it is HandEvent.Action && it.seat == seat && it.street == hand.street } as HandEvent.Action?
    if (last != null) {
        return when {
            last.allIn -> Status.AllIn(last.betTo)
            last.kind == ActionKind.CHECK -> Status.Check
            last.kind == ActionKind.CALL -> Status.Call(last.betTo)
            last.kind == ActionKind.BET -> Status.Bet(last.betTo)
            last.kind == ActionKind.RAISE -> Status.Raise(last.betTo)
            else -> Status.Fold
        }
    }
    if (player.allIn) return Status.AllIn(null)
    if (hand.street == Street.PREFLOP) {
        val blind = hand.history.lastOrNull { it is HandEvent.Blind && it.seat == seat } as HandEvent.Blind?
        if (blind != null) return if (blind.big) Status.BigBlind(blind.amount) else Status.SmallBlind(blind.amount)
    }
    return null
}

/** The seat that posted the small (or [big]) blind this hand, if any. */
internal fun blindSeat(hand: PokerHand, big: Boolean): Int? =
    (hand.history.firstOrNull { it is HandEvent.Blind && it.big == big } as HandEvent.Blind?)?.seat

/**
 * True when the last action closed its street: the hand waits at the street's end (or is over)
 * and the ledger's newest line is that street's. Its bets slide into the ledger.
 */
internal fun sweeps(hand: PokerHand): Boolean {
    if (hand.phase == HandPhase.BETTING) return false
    val last = hand.history.lastOrNull { it is HandEvent.Action } as HandEvent.Action? ?: return false
    val lastEvent = hand.history.lastOrNull { it !is HandEvent.Returned }
    return lastEvent == last && hand.ledger.lastOrNull()?.street == last.street
}

/** What each seat put in on [street] (blinds included, uncalled chips given back taken off). */
internal fun streetBets(hand: PokerHand, street: Street): Map<Int, Int> {
    val bets = HashMap<Int, Int>()
    for (event in hand.history) {
        when (event) {
            is HandEvent.Blind -> if (street == Street.PREFLOP) bets[event.seat] = maxOf(bets[event.seat] ?: 0, event.amount)
            is HandEvent.Action -> if (event.street == street) bets[event.seat] = maxOf(bets[event.seat] ?: 0, event.betTo)
            is HandEvent.Returned -> if (event.street == street) bets[event.seat] = (bets[event.seat] ?: 0) - event.amount
            is HandEvent.Dealt -> Unit
        }
    }
    return bets.filterValues { it > 0 }
}

/** The blinds posted this hand (the canvas's "Blinds 30" line before the preflop line is written). */
internal fun blindsPosted(hand: PokerHand): Int = hand.history.filterIsInstance<HandEvent.Blind>().sumOf { it.amount }

/**
 * The pots of the chips already in the ledger (the street's bets are still in front of the
 * seats): the main pot first, then the side pots. After the hand, the pots it was paid from.
 */
internal fun ledgerPots(hand: PokerHand): List<Pot> {
    hand.result?.let { result -> return result.pots.map { Pot(it.amount, it.eligible) } }
    return PokerPots.build(hand.players.map { it.copy(committed = it.committed - it.streetBet) })
}

/** One line of the ledger: a street (null for the canvas's "Blinds" line) and its chips. */
@Immutable
internal data class LedgerEntry(val street: Street?, val amount: Int)

/** The ledger's lines: one per finished street that took chips, or "Blinds" while the preflop line is not written yet. */
internal fun ledgerEntries(hand: PokerHand): List<LedgerEntry> {
    // A street checked through adds nothing: it gets no line.
    if (hand.ledger.isNotEmpty()) return hand.ledger.filter { it.amount > 0 }.map { LedgerEntry(it.street, it.amount) }
    val blinds = blindsPosted(hand)
    return if (blinds > 0) listOf(LedgerEntry(null, blinds)) else emptyList()
}

/**
 * The cards to lift and underline: at a showdown the winning five (brief "Showdown"); with your
 * live hand shown, every card of it. Lifted cards rise only for the showdown's winners and your
 * hole cards.
 */
internal fun winningCards(hand: PokerHand): Set<Card> {
    val result = hand.result ?: return emptySet()
    if (!result.showdown) return emptySet()
    val best = result.winners.mapNotNull { result.values[it] }.maxOrNull() ?: return emptySet()
    return best.cards.toSet()
}

/**
 * The cards that make [value]'s category, without its kickers: the pair of a "pair of sevens,
 * ace kicker", as the canvas underlines your live hand. The evaluator lists them first.
 */
internal fun madeCards(value: HandValue): List<Card> {
    val count = when (value.category) {
        HandCategory.HIGH_CARD -> 1
        HandCategory.PAIR -> 2
        HandCategory.THREE_OF_A_KIND -> 3
        HandCategory.TWO_PAIR, HandCategory.FOUR_OF_A_KIND -> 4
        else -> 5
    }
    return value.cards.take(count)
}
