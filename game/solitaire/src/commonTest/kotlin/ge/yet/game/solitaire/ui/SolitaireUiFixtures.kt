package ge.yet.game.solitaire.ui

import ge.yet.game.solitaire.component.game.store.SolitaireStore
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.Column
import ge.yet.game.solitaire.domain.model.Deal
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.Played
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.engine.cards

/**
 * A position for rendering. [columns] are "face-down count | face-up cards" ("3 | 6H"); the face-down
 * cards and the stock are the cards that lie nowhere else.
 */
internal fun uiGame(
    columns: List<String>,
    waste: String = "",
    foundations: List<Int> = listOf(0, 0, 0, 0),
    stock: Int = 12,
    moves: Int = 31,
    score: Int = 245,
    last: Played? = null,
): SolitaireState {
    val up = columns.map { cards(it.substringAfter('|')) }
    val home = Suit.entries.flatMap { suit -> (1..foundations[suit.ordinal]).map { Card(suit, it) } }
    val rest = ArrayDeque(Card.DECK - up.flatten().toSet() - cards(waste).toSet() - home.toSet())
    val table = columns.mapIndexed { i, spec -> Column(List(spec.substringBefore('|').trim().toInt()) { rest.removeFirst() }, up[i]) }
    val pile = List(minOf(stock, rest.size)) { rest.removeFirst() }
    val turned = Played(Move.Draw, revealed = false, scoreBefore = 0, drawn = 3)
    return SolitaireState(
        deal = Deal(1, DrawMode.DRAW_3, table, pile),
        stock = pile,
        waste = cards(waste),
        foundations = foundations,
        columns = table,
        score = score,
        history = List(moves - (if (last == null) 0 else 1)) { turned } + listOfNotNull(last),
    )
}

/** The canvas's "turn" table. */
internal val TurnColumns = listOf("0 | KS QH JC", "1 | 9H", "2 | 8C 7D", "3 | 6H", "3 | 5S", "5 | TS", "6 | KD QS JD TC 9D 8S")

/** The canvas's "select" table: the 9 of hearts goes on either black 10. */
internal val SelectColumns = listOf("0 | KS QH JC", "1 | 9H", "2 | 8C 7D", "3 | TC", "3 | 5S", "5 | TS", "6 | KD QS JD TH 9S 8D")

internal fun uiState(
    game: SolitaireState = uiGame(TurnColumns, waste = "2C JH 4D", foundations = listOf(3, 2, 0, 1)),
    transform: SolitaireStore.State.() -> SolitaireStore.State = { this },
): SolitaireStore.State = SolitaireStore.State(loading = false, game = game, tutorialSeen = true).transform()

/** Selects [source] with its legal targets, as a long-press does. */
internal fun SolitaireStore.State.selecting(source: CardSource): SolitaireStore.State =
    copy(selected = source, targets = SolitaireRules.legalTargets(game!!, source))
