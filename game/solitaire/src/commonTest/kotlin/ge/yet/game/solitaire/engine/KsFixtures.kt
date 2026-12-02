package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.Column
import ge.yet.game.solitaire.domain.model.Deal
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.engine.lonelybot.ksShuffle

/** Klondike-Solver fixtures (TestDeals.txt at commit 40c8bf93, MIT; see lonelybot/FIXTURES-LICENSE). */
internal object KsFixtures {
    /** Winnable: Draw 1 in 125 moves, Draw 3 in 109 (Klondike-Solver's own results). */
    const val WINNABLE_DECK =
        "042041044124023073111012123081104093031052051121094074061091083102043071132134113114131022103013062032101011014034054021112064092082133033072053084063024122"

    /** Impossible in Draw 1 and Draw 3 (Klondike-Solver's own result). */
    const val IMPOSSIBLE_DECK =
        "041023134124133071102114063072031033121092131043082044122083084064061051093094054073042013091104032101113062022103052034021132012074112111123011053024081014"

    /** Winnable game numbers: 37547 (Draw 1 and 3) and 6330 (Draw 1, 191 moves). */
    const val GAME_37547 = 37547
    const val GAME_6330 = 6330

    /**
     * A Klondike-Solver deck string: three characters a card (two rank digits, then the suit:
     * 1 clubs, 2 diamonds, 3 hearts, 4 spades), dealt in layers: card 0 face up on column 1,
     * then one face down on each later column, and so on. Cards 28..51 are the stock, card 28
     * turning first.
     */
    fun deckString(text: String, mode: DrawMode): Deal {
        require(text.length >= 156)
        val deck = List(52) { i ->
            val rank = text.substring(i * 3, i * 3 + 2).toInt()
            val suit = when (text[i * 3 + 2]) {
                '1' -> Suit.CLUBS
                '2' -> Suit.DIAMONDS
                '3' -> Suit.HEARTS
                else -> Suit.SPADES
            }
            Card(suit, rank)
        }
        val piles = List(7) { ArrayList<Card>() }
        var i = 0
        for (layer in 0 until 7) for (column in layer until 7) piles[column].add(deck[i++])
        val columns = piles.map { Column(faceDown = it.dropLast(1), faceUp = listOf(it.last())) }
        return Deal(0, mode, columns, deck.subList(28, 52))
    }

    /** A Klondike-Solver game number, through lonelybot's port of its shuffle (`ks_shuffle`). */
    fun game(number: Int, mode: DrawMode): Deal {
        val cards = ksShuffle(number).map(SolitaireSolver::fromLonely)
        val columns = List(7) { k ->
            val pile = cards.subList(k * (k + 1) / 2, (k + 1) * (k + 2) / 2)
            Column(faceDown = pile.dropLast(1), faceUp = listOf(pile.last()))
        }
        return Deal(number.toLong(), mode, columns, cards.subList(28, 52))
    }
}
