package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.FoldStats
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerHand
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.domain.model.TableSeat

/** "As Kd" → two cards. */
internal fun cards(text: String): List<Card> = Card.parseList(text)

internal fun card(text: String): Card = Card.parse(text)

/** A table before its first hand: [stacks] by seat (0 means out), the button at [button]. */
internal fun table(stacks: List<Int>, button: Int = 0, seed: Long = 1): PokerTable = PokerTable(
    seats = stacks.map { TableSeat(it, out = it == 0) },
    button = button,
    rngState = PokerRng.seed(seed),
    handsPlayed = 0,
    hand = null,
    foldStats = List(stacks.size) { FoldStats() },
)

/**
 * A deck that deals [holes] (by seat, "As Kd") and then the [board] (up to five cards), for
 * the first hand of [table]: the hole cards go one at a time clockwise from the small blind.
 * Seats without hole cards given, and the rest of the deck, get the remaining cards in order.
 */
internal fun riggedDeck(table: PokerTable, holes: Map<Int, String>, board: String = ""): List<Card> {
    val seats = table.seats.map { if (it.stack == 0) it.copy(out = true) else it }
    val active = seats.indices.filter { !seats[it].out }
    val button = table.button
    val smallBlind = if (active.size == 2) button else (1..seats.size).map { (button + it) % seats.size }.first { !seats[it].out }
    val order = PokerRules.dealOrder(seats, smallBlind)
    val slots = arrayOfNulls<Card>(Card.DECK_SIZE)
    holes.forEach { (seat, text) ->
        val hole = cards(text)
        val index = order.indexOf(seat)
        require(index >= 0) { "seat $seat is not in the hand" }
        slots[index] = hole[0]
        slots[index + order.size] = hole[1]
    }
    cards(board).forEachIndexed { index, card -> slots[order.size * 2 + index] = card }
    val used = slots.filterNotNull()
    require(used.toSet().size == used.size) { "a card twice" }
    val rest = Card.DECK.filter { it !in used }.iterator()
    return slots.map { it ?: rest.next() }
}

/** The first hand of a table with [stacks], the button at [button], the given cards. */
internal fun deal(stacks: List<Int>, button: Int = 0, holes: Map<Int, String> = emptyMap(), board: String = ""): PokerTable {
    val start = table(stacks, button)
    return PokerRules.startHand(start, riggedDeck(start, holes, board))
}

internal val PokerTable.h: PokerHand get() = hand!!

internal fun PokerTable.act(vararg actions: PokerAction): PokerTable = actions.fold(this) { table, action -> PokerRules.apply(table, action) }

internal fun PokerTable.advance(): PokerTable = PokerRules.advance(this)

/** Advances through every [HandPhase.STREET_END] until someone must act or the hand is complete. */
internal fun PokerTable.settle(): PokerTable {
    var table = this
    while (table.h.phase == HandPhase.STREET_END) table = PokerRules.advance(table)
    return table
}

/** Checks or calls until the hand is complete. */
internal fun PokerTable.checkDown(): PokerTable {
    var table = settle()
    while (!table.h.isComplete) {
        val options = PokerRules.options(table.h)!!
        table = PokerRules.apply(table, if (options.canCheck) PokerAction.Check else PokerAction.Call).settle()
    }
    return table
}

internal val fold = PokerAction.Fold
internal val check = PokerAction.Check
internal val call = PokerAction.Call
internal fun raise(to: Int): PokerAction = PokerAction.RaiseTo(to)
