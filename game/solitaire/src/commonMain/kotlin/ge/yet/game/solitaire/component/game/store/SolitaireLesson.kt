package ge.yet.game.solitaire.component.game.store

import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.Column
import ge.yet.game.solitaire.domain.model.Deal
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.engine.SolitaireRng
import ge.yet.game.solitaire.engine.SolitaireRules

/**
 * The first deal's wordless tutorial: a scripted [table] shown instead of the deal, and the
 * [step] the player has reached. Only the step's own move plays; the deal underneath is untouched.
 */
internal data class SolitaireLesson(val step: Int, val table: SolitaireState) {
    val expected: Move? get() = steps.getOrNull(step)

    companion object {
        /** 6♠ onto 7♥, the Ace it uncovers to its foundation, a turn of the stock. */
        val steps: List<Move> = listOf(Move.ColumnToColumn(from = 2, count = 1, to = 1), Move.ColumnToFoundation(2), Move.Draw)

        fun start(mode: DrawMode): SolitaireLesson {
            // The canvas's first table: the tops of the seven columns, with an Ace under the 6♠.
            val tops = listOf(
                Card(Suit.CLUBS, 13), Card(Suit.HEARTS, 7), Card(Suit.SPADES, 6), Card(Suit.HEARTS, 6),
                Card(Suit.CLUBS, 9), Card(Suit.SPADES, 7), Card(Suit.DIAMONDS, 2),
            )
            val ace = Card(Suit.HEARTS, Card.ACE)
            val rest = ArrayDeque(SolitaireRng.shuffle(Card.DECK - tops.toSet() - ace, seed = 7))
            val columns = tops.mapIndexed { column, top ->
                val down = List(column) { index -> if (column == 2 && index == 1) ace else rest.removeFirst() }
                Column(faceDown = down, faceUp = listOf(top))
            }
            return SolitaireLesson(0, SolitaireRules.start(Deal(seed = 0, mode = mode, columns = columns, stock = rest.toList())))
        }
    }
}
