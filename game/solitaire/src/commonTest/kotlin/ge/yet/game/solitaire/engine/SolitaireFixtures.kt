package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.Column
import ge.yet.game.solitaire.domain.model.Deal
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Played
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit

/** Short card names for tests: "7H", "TS", "KC", "AD". */
internal fun card(name: String): Card {
    val rank = "A23456789TJQK".indexOf(name[0]) + 1
    val suit = when (name[1]) {
        'S' -> Suit.SPADES
        'H' -> Suit.HEARTS
        'D' -> Suit.DIAMONDS
        else -> Suit.CLUBS
    }
    return Card(suit, rank)
}

internal fun cards(names: String): List<Card> = names.split(' ').filter { it.isNotBlank() }.map(::card)

/** A column from "down | up" card names, for example `col("3H 9C | 7S 6H")`. */
internal fun col(spec: String): Column {
    val parts = spec.split('|')
    return if (parts.size == 1) Column(faceUp = cards(parts[0])) else Column(cards(parts[0]), cards(parts[1]))
}

/**
 * A hand-made position. The rules do not need the other cards to be anywhere; the deal's stock
 * (the solver's template) is the waste then the stock.
 */
internal fun position(
    columns: List<Column> = List(7) { Column() },
    stock: List<Card> = emptyList(),
    waste: List<Card> = emptyList(),
    foundations: Map<Suit, Int> = emptyMap(),
    mode: DrawMode = DrawMode.DRAW_1,
    score: Int = 0,
    history: List<Played> = emptyList(),
): SolitaireState {
    val padded = columns + List(7 - columns.size) { Column() }
    return SolitaireState(
        deal = Deal(0, mode, padded, waste + stock),
        stock = stock,
        waste = waste,
        foundations = Suit.entries.map { foundations[it] ?: 0 },
        columns = padded,
        score = score,
        history = history,
    )
}
