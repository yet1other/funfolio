package ge.yet.game.poker.ui

import ge.yet.game.poker.component.game.PokerVisualEvent
import ge.yet.game.poker.component.game.store.PokerStore
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.engine.act
import ge.yet.game.poker.engine.call
import ge.yet.game.poker.engine.check
import ge.yet.game.poker.engine.checkDown
import ge.yet.game.poker.engine.deal
import ge.yet.game.poker.engine.fold
import ge.yet.game.poker.engine.h
import ge.yet.game.poker.engine.raise
import ge.yet.game.poker.engine.settle
import ge.yet.game.poker.savedRecord

/** You hold 7♠ 7♥; Kip K♦ Q♣; Mo 2♣ 3♦. The board runs K♥ 7♦ 9♣ T♠ 2♥. */
private val holes = mapOf(0 to "7s 7h", 1 to "Kd Qc", 2 to "2c 3d")
private const val BOARD = "Kh 7d 9c Ts 2h"

/** Three seats, 2 000 each, you on the button: everyone limps, Kip bets 40 on the flop, Mo folds, your turn. */
internal fun flopTable(): PokerTable =
    deal(listOf(2_000, 2_000, 2_000), button = 0, holes = holes, board = BOARD)
        .act(call, call, check).settle()
        .act(raise(40), fold)

/** The same three seats checked down to a showdown: your set of sevens wins. */
internal fun showdownTable(): PokerTable =
    deal(listOf(2_000, 2_000, 2_000), button = 0, holes = holes, board = BOARD).checkDown()

/** Six seats as on the canvas, the first hand just dealt (you on the button, Ada first to act). */
internal fun sixSeatTable(): PokerTable =
    deal(List(6) { 2_000 }, button = 0, holes = mapOf(0 to "7s 7h"))

/** A store state for rendering [table]: loaded, tutorial seen, the newest [event] not yet played. */
internal fun uiState(
    table: PokerTable = flopTable(),
    event: PokerVisualEvent? = null,
    transform: PokerStore.State.() -> PokerStore.State = { this },
): PokerStore.State = PokerStore.State(
    loading = false,
    record = savedRecord(table),
    tutorialSeen = true,
    event = event,
).transform()

/** "Mo folds": the last action of [flopTable]. */
internal fun moFolds(id: Long = 1): PokerVisualEvent = PokerVisualEvent.Acted(id, seat = 2, kind = ActionKind.FOLD, amount = 0, betTo = 0, allIn = false)

/** The showdown of [showdownTable], as the store emits it (an L tier: flecks and the large popup). */
internal fun handWon(table: PokerTable, id: Long = 2): PokerVisualEvent {
    val result = table.h.result!!
    val best = result.winners.mapNotNull { result.values[it] }.max()
    return PokerVisualEvent.HandWon(
        id = id,
        handNumber = 1,
        winnings = result.winnings,
        showdown = result.showdown,
        showOrder = result.showOrder,
        values = result.values,
        winningCards = best.cards.toList(),
        tier = PokerVisualEvent.Tier.L,
    )
}
