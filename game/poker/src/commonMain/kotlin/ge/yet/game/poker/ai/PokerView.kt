package ge.yet.game.poker.ai

import ge.yet.game.poker.domain.model.ActionOptions
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.FoldStats
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.LedgerLine
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.engine.PokerRules

/** What a player sees of another seat: never its hole cards. */
internal data class SeatView(
    val seat: Int,
    val inHand: Boolean,
    val folded: Boolean,
    val stack: Int,
    val streetBet: Int,
    val committed: Int,
) {
    val live: Boolean get() = inHand && !folded
    val canBet: Boolean get() = live && stack > 0
}

/**
 * What a player at the table sees on its turn, and nothing more: its own [hole] cards, the
 * [board], every seat's public chips, the action [history] (which holds no hole cards) and the
 * fold rates the table has shown. The AI receives only this, so it cannot read hidden cards or
 * the deck.
 */
internal data class PokerView(
    val seat: Int,
    val hole: List<Card>,
    val board: List<Card>,
    val street: Street,
    val button: Int,
    val bigBlindSeat: Int,
    val seats: List<SeatView>,
    val options: ActionOptions,
    val history: List<HandEvent>,
    val ledger: List<LedgerLine>,
    val foldStats: List<FoldStats>,
    val handNumber: Int,
) {
    val pot: Int get() = options.pot

    /** The other seats still contesting the pot. */
    val opponents: List<SeatView> get() = seats.filter { it.live && it.seat != seat }

    /** The cards this seat cannot see: the deck less its hole cards and the board. */
    fun unseen(): List<Card> = Card.DECK.filter { it !in hole && it !in board }

    companion object {
        /** The view of the seat to act. */
        fun of(table: PokerTable): PokerView {
            val hand = requireNotNull(table.hand) { "no hand" }
            val options = requireNotNull(PokerRules.options(hand)) { "nobody to act" }
            val seat = options.seat
            return PokerView(
                seat = seat,
                hole = hand.players[seat].hole,
                board = hand.board,
                street = hand.street,
                button = hand.button,
                bigBlindSeat = hand.bigBlind,
                seats = hand.players.map { SeatView(it.seat, it.inHand, it.folded, it.stack, it.streetBet, it.committed) },
                options = options,
                history = hand.history,
                ledger = hand.ledger,
                foldStats = table.foldStats,
                handNumber = hand.number,
            )
        }
    }
}
