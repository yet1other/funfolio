package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.Column
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolitaireRulesTest {
    // ---- the deal ----

    @Test
    fun dealLayout() {
        val deal = SolitaireRules.deal(seed = 42, mode = DrawMode.DRAW_3)
        assertEquals(7, deal.columns.size)
        deal.columns.forEachIndexed { k, column ->
            assertEquals(k, column.faceDown.size, "column ${k + 1} face-down")
            assertEquals(1, column.faceUp.size, "column ${k + 1} face-up")
        }
        assertEquals(24, deal.stock.size)
        val all = deal.columns.flatMap { it.faceDown + it.faceUp } + deal.stock
        assertEquals(Card.DECK.toSet(), all.toSet())
        assertEquals(52, all.size)

        val state = SolitaireRules.start(deal)
        assertEquals(0, state.score)
        assertEquals(0, state.moveCount)
        assertTrue(state.waste.isEmpty())
        assertEquals(0, state.foundationCount)
    }

    @Test
    fun seedDeterminism() {
        // The same seed gives the same deal; pinned so that Android and iOS (and every later
        // build) deal the same cards for a saved seed.
        val a = SolitaireRules.deal(7, DrawMode.DRAW_1)
        val b = SolitaireRules.deal(7, DrawMode.DRAW_1)
        assertEquals(a, b)
        assertNotEquals(a.stock, SolitaireRules.deal(8, DrawMode.DRAW_1).stock)
        val firstUp = a.columns.map { it.faceUp.single().toString() }
        assertEquals(PINNED_SEED_7_UP, firstUp.joinToString(" "))
        assertEquals(PINNED_SEED_7_STOCK, a.stock.take(5).joinToString(" "))
    }

    // ---- each move rule ----

    @Test
    fun tableauBuildsDownInAlternatingColours() {
        val state = position(columns = listOf(col("7H"), col("6S"), col("6D"), col("5S")))
        assertTrue(SolitaireRules.isLegal(state, Move.ColumnToColumn(1, 1, 0)), "black 6 on red 7")
        assertFalse(SolitaireRules.isLegal(state, Move.ColumnToColumn(2, 1, 0)), "red 6 on red 7")
        assertFalse(SolitaireRules.isLegal(state, Move.ColumnToColumn(3, 1, 0)), "5 on 7")
        assertFalse(SolitaireRules.isLegal(state, Move.ColumnToColumn(0, 1, 1)), "7 on 6")
    }

    @Test
    fun aFaceUpRunMovesAsAUnit() {
        val state = position(columns = listOf(col("8C"), col("2D | 7H 6S 5H")))
        val move = Move.ColumnToColumn(1, 3, 0)
        assertTrue(SolitaireRules.isLegal(state, move))
        assertFalse(SolitaireRules.isLegal(state, Move.ColumnToColumn(1, 2, 0)), "6S does not go on 8C")
        val after = SolitaireRules.apply(state, move)
        assertEquals(cards("8C 7H 6S 5H"), after.columns[0].faceUp)
        assertEquals(cards("2D"), after.columns[1].faceUp, "the face-down card turned over")
        assertTrue(after.columns[1].faceDown.isEmpty())
    }

    @Test
    fun onlyAKingOrKingRunFillsAnEmptyColumn() {
        val state = position(columns = listOf(col(""), col("3C | KD QS"), col("QH")), waste = cards("KS"))
        assertTrue(SolitaireRules.isLegal(state, Move.ColumnToColumn(1, 2, 0)), "a King run")
        assertTrue(SolitaireRules.isLegal(state, Move.WasteToColumn(0)), "a King from the waste")
        assertFalse(SolitaireRules.isLegal(state, Move.ColumnToColumn(2, 1, 0)), "a Queen")
        assertFalse(SolitaireRules.isLegal(state, Move.ColumnToColumn(1, 1, 0)), "a run headed by a Queen")
    }

    @Test
    fun aWholeKingColumnDoesNotMoveToAnotherEmptyColumn() {
        val state = position(columns = listOf(col(""), col("KD QS")))
        assertFalse(SolitaireRules.isLegal(state, Move.ColumnToColumn(1, 2, 0)))
    }

    @Test
    fun foundationsBuildUpBySuitFromAce() {
        val state = position(columns = listOf(col("AS"), col("2S"), col("2H")), foundations = mapOf(Suit.HEARTS to 0))
        assertTrue(SolitaireRules.isLegal(state, Move.ColumnToFoundation(0)))
        assertFalse(SolitaireRules.isLegal(state, Move.ColumnToFoundation(1)), "2 before Ace")
        val after = SolitaireRules.apply(state, Move.ColumnToFoundation(0))
        assertEquals(1, after.foundations[Suit.SPADES.ordinal])
        assertTrue(SolitaireRules.isLegal(after, Move.ColumnToFoundation(1)))
        assertFalse(SolitaireRules.isLegal(after, Move.ColumnToFoundation(2)), "2 of hearts on no Ace of hearts")
    }

    @Test
    fun theTopFoundationCardMayComeBack() {
        val state = position(columns = listOf(col("8C"), col("")), foundations = mapOf(Suit.HEARTS to 7, Suit.SPADES to 13))
        assertTrue(SolitaireRules.isLegal(state, Move.FoundationToColumn(Suit.HEARTS, 0)), "7H on 8C")
        assertFalse(SolitaireRules.isLegal(state, Move.FoundationToColumn(Suit.HEARTS, 1)), "7H to an empty column")
        assertTrue(SolitaireRules.isLegal(state, Move.FoundationToColumn(Suit.SPADES, 1)), "KS to an empty column")
        assertFalse(SolitaireRules.isLegal(state, Move.FoundationToColumn(Suit.CLUBS, 0)), "an empty foundation")
        val after = SolitaireRules.apply(state, Move.FoundationToColumn(Suit.HEARTS, 0))
        assertEquals(cards("8C 7H"), after.columns[0].faceUp)
        assertEquals(6, after.foundations[Suit.HEARTS.ordinal])
    }

    @Test
    fun aFaceDownCardTurnsUpWhenItBecomesTheTop() {
        val state = position(columns = listOf(col("4D 9C | AH"), col("")))
        val after = SolitaireRules.apply(state, Move.ColumnToFoundation(0))
        assertEquals(cards("9C"), after.columns[0].faceUp)
        assertEquals(cards("4D"), after.columns[0].faceDown)
        assertTrue(after.history.last().revealed)
    }

    @Test
    fun drawOneTurnsOneCard() {
        val state = position(stock = cards("2C 3C 4C"))
        val after = SolitaireRules.apply(state, Move.Draw)
        assertEquals(cards("2C"), after.waste)
        assertEquals(cards("3C 4C"), after.stock)
    }

    @Test
    fun drawThreeWasteAccess() {
        val state = position(columns = listOf(col("5D")), stock = cards("2C 3C 4C 9H 8H"), mode = DrawMode.DRAW_3)
        val one = SolitaireRules.apply(state, Move.Draw)
        assertEquals(cards("2C 3C 4C"), one.waste, "three cards turned, the third on top")
        // Only the top waste card plays: 4C goes on 5D, then 3C is the next playable card.
        assertTrue(SolitaireRules.isLegal(one, Move.WasteToColumn(0)))
        val played = SolitaireRules.apply(one, Move.WasteToColumn(0))
        assertEquals(cards("2C 3C"), played.waste)
        assertEquals(card("3C"), SolitaireRules.cardAt(played, CardSource.Waste))
        // The last turn takes what is left (two cards).
        val two = SolitaireRules.apply(played, Move.Draw)
        assertEquals(cards("2C 3C 9H 8H"), two.waste)
        assertTrue(two.stock.isEmpty())
        assertFalse(SolitaireRules.isLegal(two, Move.Draw))
    }

    @Test
    fun recyclingTurnsTheWasteOverWithNoPassLimit() {
        var state = position(stock = cards("2C 3C"), mode = DrawMode.DRAW_1)
        assertFalse(SolitaireRules.isLegal(state, Move.Recycle), "the stock is not empty")
        repeat(5) {
            state = SolitaireRules.apply(state, Move.Draw)
            state = SolitaireRules.apply(state, Move.Draw)
            assertTrue(SolitaireRules.isLegal(state, Move.Recycle))
            assertEquals(Move.Recycle, SolitaireRules.stockTap(state))
            state = SolitaireRules.apply(state, Move.Recycle)
            assertEquals(cards("2C 3C"), state.stock, "the stock comes back in its order")
            assertTrue(state.waste.isEmpty())
        }
        assertNull(SolitaireRules.stockTap(position()), "no stock and no waste")
    }

    // ---- every score row ----

    @Test
    fun wasteToTableauScoresFive() =
        assertScore(position(columns = listOf(col("8C")), waste = cards("7H")), Move.WasteToColumn(0), 5)

    @Test
    fun wasteToFoundationScoresTen() =
        assertScore(position(waste = cards("AH")), Move.WasteToFoundation, 10)

    @Test
    fun tableauToFoundationScoresTen() =
        assertScore(position(columns = listOf(col("AH"))), Move.ColumnToFoundation(0), 10)

    @Test
    fun turningOverATableauCardScoresFive() =
        assertScore(position(columns = listOf(col("8C"), col("4D | 7H"))), Move.ColumnToColumn(1, 1, 0), 5)

    @Test
    fun tableauToFoundationWithATurnOverScoresFifteen() =
        assertScore(position(columns = listOf(col("4D | AH"))), Move.ColumnToFoundation(0), 15)

    @Test
    fun tableauToTableauScoresNothing() =
        assertScore(position(columns = listOf(col("8C"), col("7H"))), Move.ColumnToColumn(1, 1, 0), 0)

    @Test
    fun foundationToTableauCostsFifteen() =
        assertScore(position(columns = listOf(col("8C")), foundations = mapOf(Suit.HEARTS to 7), score = 40), Move.FoundationToColumn(Suit.HEARTS, 0), -15)

    @Test
    fun recycleCostsHundredInDrawOne() =
        assertScore(position(waste = cards("2C"), mode = DrawMode.DRAW_1, score = 250), Move.Recycle, -100)

    @Test
    fun recycleCostsTwentyInDrawThree() =
        assertScore(position(waste = cards("2C"), mode = DrawMode.DRAW_3, score = 250), Move.Recycle, -20)

    @Test
    fun theScoreNeverGoesBelowZero() {
        val state = position(waste = cards("2C"), mode = DrawMode.DRAW_1, score = 30)
        val after = SolitaireRules.apply(state, Move.Recycle)
        assertEquals(0, after.score)
        val back = SolitaireRules.undo(after)
        assertEquals(30, back.score, "undo restores the score before the clamp")
    }

    // ---- undo ----

    @Test
    fun undoRestoresEveryMoveKind() {
        val start = position(
            columns = listOf(col("8C"), col("4D 9S | 7H 6S"), col("3H | AH"), col(""), col("KC")),
            stock = cards("2C 3C 4C KD"),
            waste = cards("QH"),
            foundations = mapOf(Suit.DIAMONDS to 5),
            mode = DrawMode.DRAW_3,
            score = 7,
        )
        val moves = listOf(
            Move.ColumnToColumn(1, 2, 0),
            Move.ColumnToFoundation(2),
            Move.WasteToColumn(4),
            Move.Draw,
            Move.Draw,
            Move.WasteToColumn(3),
            Move.FoundationToColumn(Suit.DIAMONDS, 0),
            Move.Recycle,
        )
        val states = ArrayList<SolitaireState>()
        var state = start
        for (move in moves) {
            states.add(state)
            assertTrue(SolitaireRules.isLegal(state, move), "$move in $state")
            state = SolitaireRules.apply(state, move)
        }
        for (expected in states.asReversed()) {
            state = SolitaireRules.undo(state)
            assertEquals(expected, state)
        }
        assertFalse(SolitaireRules.canUndo(state))
    }

    @Test
    fun anIllegalMoveIsRejected() {
        val state = position(columns = listOf(col("8C"), col("7C")))
        assertFailsWith<IllegalArgumentException> { SolitaireRules.apply(state, Move.ColumnToColumn(1, 1, 0)) }
    }

    // ---- automatic finish and the win ----

    @Test
    fun autoFinishCondition() {
        val ready = position(columns = listOf(col("KH QS"), col("2H"), col("AS")), foundations = mapOf(Suit.HEARTS to 1))
        assertTrue(SolitaireRules.canAutoFinish(ready))
        assertFalse(SolitaireRules.canAutoFinish(ready.copy(stock = cards("2C"))), "a stock card")
        assertFalse(SolitaireRules.canAutoFinish(ready.copy(waste = cards("2C"))), "a waste card")
        assertFalse(SolitaireRules.canAutoFinish(position(columns = listOf(col("3C | 2H")))), "a face-down card")
    }

    @Test
    fun autoFinishGoesInRankOrderToTheWin() {
        val rest = Suit.entries.associateWith { 10 }
        // Jacks, Queens and Kings left in three columns; the finish plays every Jack first.
        val state = position(
            columns = listOf(col("KS QH JS"), col("KH QS JH"), col("KD QC JD"), col("KC QD JC")),
            foundations = rest,
        )
        var current = state
        val ranks = ArrayList<Int>()
        while (true) {
            val move = SolitaireRules.nextFinishMove(current) ?: break
            ranks.add(current.columns[move.column].top!!.rank)
            current = SolitaireRules.apply(current, move)
        }
        assertEquals(List(4) { 11 } + List(4) { 12 } + List(4) { 13 }, ranks)
        assertTrue(current.isWon)
        assertEquals(12 * 10, current.score)
        assertFalse(SolitaireRules.canAutoFinish(current), "a won deal does not finish again")
        assertTrue(SolitaireRules.legalMoves(current).isEmpty(), "no move after the win")
    }

    // ---- tap-to-move and targets ----

    @Test
    fun tapToMovePrefersTheFoundation() {
        val state = position(columns = listOf(col("AH"), col("2S")), foundations = emptyMap())
        assertEquals(Move.ColumnToFoundation(0), SolitaireRules.tapMove(state, CardSource.Column(0, 0)))
    }

    @Test
    fun tapToMovePicksATableauCardBeforeAnEmptyColumn() {
        val state = position(columns = listOf(col(""), col("4D | QH"), col("KS")), waste = cards("KC"))
        // QH: onto KS (column 3) only.
        assertEquals(Move.ColumnToColumn(1, 1, 2), SolitaireRules.tapMove(state, CardSource.Column(1, 0)))
        // KC from the waste: only the empty column.
        assertEquals(Move.WasteToColumn(0), SolitaireRules.tapMove(state, CardSource.Waste))
        assertEquals(CardTarget.Column(0), SolitaireRules.legalTargets(state, CardSource.Waste).first())
    }

    @Test
    fun tapToMoveOrder() {
        val state = position(columns = listOf(col("9C"), col(""), col("9S"), col("2D | 8H")), foundations = mapOf(Suit.HEARTS to 7))
        // 8H: the foundation first, then the two black nines left to right (all reveal the 2D).
        assertEquals(
            listOf(CardTarget.Foundation(Suit.HEARTS), CardTarget.Column(0), CardTarget.Column(2)),
            SolitaireRules.legalTargets(state, CardSource.Column(3, 0)),
        )
        assertEquals(Move.ColumnToFoundation(3), SolitaireRules.tapMove(state, CardSource.Column(3, 0)))
    }

    @Test
    fun aCardWithNoTargetIsRefused() {
        val state = position(columns = listOf(col("9C"), col("5D")))
        assertNull(SolitaireRules.tapMove(state, CardSource.Column(1, 0)))
        assertNull(SolitaireRules.tapMove(state, CardSource.Waste), "no waste card")
    }

    @Test
    fun aRunGoesToNoFoundation() {
        val state = position(columns = listOf(col("2H AS")), foundations = mapOf(Suit.HEARTS to 1))
        assertNull(SolitaireRules.moveTo(state, CardSource.Column(0, 0), CardTarget.Foundation(Suit.HEARTS)))
        assertNull(SolitaireRules.moveTo(state, CardSource.Column(0, 1), CardTarget.Foundation(Suit.HEARTS)), "the wrong suit")
        assertEquals(Move.ColumnToFoundation(0), SolitaireRules.moveTo(state, CardSource.Column(0, 1), CardTarget.Foundation(Suit.SPADES)))
    }

    @Test
    fun theSafeMove() {
        assertEquals(Move.ColumnToFoundation(1), SolitaireRules.safeMove(position(columns = listOf(col("2S"), col("AH")))))
        assertEquals(
            Move.ColumnToColumn(1, 1, 0),
            SolitaireRules.safeMove(position(columns = listOf(col("8C"), col("4D | 7H")))),
        )
        assertEquals(Move.Draw, SolitaireRules.safeMove(position(columns = listOf(col("8C")), stock = cards("2D"))))
        assertNull(SolitaireRules.safeMove(position(columns = listOf(col("8C"), col("8D")))))
    }

    @Test
    fun replayEqualsApply() {
        val deal = SolitaireRules.deal(3, DrawMode.DRAW_1)
        var state = SolitaireRules.start(deal)
        repeat(30) {
            val move = SolitaireRules.safeMove(state) ?: return@repeat
            state = SolitaireRules.apply(state, move)
        }
        assertEquals(state, SolitaireRules.replay(deal, state.history.map { it.move }))
    }

    private fun assertScore(state: SolitaireState, move: Move, delta: Int) {
        val after = SolitaireRules.apply(state, move)
        assertEquals(maxOf(0, state.score + delta), after.score, "$move")
        assertEquals(state.moveCount + 1, after.moveCount)
        assertEquals(state, SolitaireRules.undo(after), "undo of $move")
    }

    @Suppress("unused")
    private fun Column.names() = (faceDown + faceUp).joinToString(" ")

    private companion object {
        // Recorded from the first run of this test; a change means saved seeds deal other cards.
        const val PINNED_SEED_7_UP = "3S AD 9S 2D TS JS QD"
        const val PINNED_SEED_7_STOCK = "TC 7H KS QH 6C"
    }
}
