// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// files src/deck.rs, src/state.rs, src/convert.rs (their `mod tests`) and tests/midgame.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in the main source set's lonelybot directory.
// Modified: translated from Rust to common Kotlin; `default_shuffle` (a rand-crate shuffle) is
// replaced by `ks_shuffle` with the same seeds, `SmallRng` by kotlin.random.Random, and the
// midgame test checks the piles directly instead of the Solvitaire JSON (no serde here).
// `shuffle_hidden` is not ported because Hidden.shuffle is not ported (see NOTICE).

package ge.yet.game.solitaire.engine.lonelybot

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LonelybotUpstreamTest {
    private fun deckCards(seed: Int): List<Card> = ksShuffle(seed).take(N_DECK_CARDS)

    private fun movesOf(game: Solitaire): List<Move> {
        val list = ArrayList<Move>()
        game.genMoves(false).iterMoves { list.add(it); false }
        return list
    }

    // ---- deck.rs ----

    @Test
    fun testDraw() {
        val rng = Random(14)
        for (i in 0 until 100) {
            val drawStep = rng.nextInt(1, 5)
            val deck = Deck.new(deckCards(12 + i), drawStep)
            while (!deck.isEmpty()) {
                var cur = deck.getOffset()
                for (n in 0 until N_DECK_CARDS) {
                    assertEquals(cur, deck.offset(n))
                    cur = deck.offsetOnce(cur)
                }
                val step = rng.nextInt(1, 100)
                val offset = deck.offset(step)
                repeat(step) { deck.dealOnce() }
                assertEquals(offset, deck.getOffset())

                for (entry in deck.iterAll()) assertEquals(deck.peek(entry.pos), entry.card)
                for (filter in listOf(false, true)) {
                    deck.iterCallback(filter) { pos, card ->
                        assertEquals(deck.peek(pos), card)
                        false
                    }
                }
                if (deck.getOffset() > 0 && rng.nextBoolean()) deck.popNext()
            }
        }
    }

    @Test
    fun testDecode() {
        for (i in 0 until 100) {
            val deck = Deck.new(deckCards(12 + i), 1)
            val fullEncode = deck.encode()
            var smallEncode = fullEncode
            for (n in 1 until N_DECK_CARDS) {
                deck.decode(smallEncode)
                deck.draw(0)
                smallEncode = deck.encode()

                deck.decode(smallEncode)
                assertEquals(smallEncode, deck.encode())

                deck.decode(fullEncode)
                assertEquals(fullEncode, deck.encode())
                assertEquals(N_DECK_CARDS, deck.len())
            }
        }
    }

    @Test
    fun testFromMidgameRoundtrip() {
        val cards = deckCards(12)
        val deck = Deck.new(cards, 3)
        assertTrue(deck.isPure())
        deck.dealOnce()
        deck.dealOnce()
        deck.popNext()
        deck.popNext()

        val rebuilt = Deck.fromMidgame(deck.cards(), deck.getOffset(), deck.drawStep, cards)
        assertTrue(rebuilt.equivalentTo(deck))
        assertEquals(deck.encode(), rebuilt.encode())
    }

    @Test
    fun testFromMidgameRejectsUnorderedInput() {
        val cards = deckCards(13)
        val error = assertFailsWith<IllegalArgumentException> { Deck.fromMidgame(cards.reversed(), 0, 1, cards) }
        assertTrue("must preserve the deck template order" in error.message.orEmpty())
    }

    @Test
    fun testFromMidgameRejectsInvalidDrawCur() {
        val cards = deckCards(14)
        val error = assertFailsWith<IllegalArgumentException> { Deck.fromMidgame(cards, N_DECK_CARDS + 1, 1, cards) }
        assertTrue("larger than the supplied deck" in error.message.orEmpty())
    }

    @Test
    fun testFromMidgameRejectsDuplicatedTemplate() {
        val cards = deckCards(15).toMutableList()
        cards[N_DECK_CARDS - 1] = cards[0]
        val error = assertFailsWith<IllegalArgumentException> { Deck.fromMidgame(listOf(cards[0]), 0, 1, cards) }
        assertTrue("Duplicate card in deck template" in error.message.orEmpty())
    }

    // ---- state.rs ----

    @Test
    fun testDrawUnrolling() {
        val rng = Random(14)
        for (i in 0 until 100) {
            val game = Solitaire.new(ksShuffle(12 + i), 3)
            for (step in 0 until 100) {
                var stackMask = 0L
                for (suit in 0 until N_SUITS) {
                    val rank = game.getStack().get(suit)
                    stackMask = stackMask or Card.of(rank, suit).mask
                }
                assertEquals(game.getStack().mask(), stackMask)

                val truth = game.getDeck().iterAll()
                    .filter { it.drawable != Drawable.None }
                    .map { it.pos to it.card }
                    .sortedBy { it.first }
                val test = ArrayList<Pair<Int, Card>>()
                game.getDeck().iterCallback(false) { pos, card -> test.add(pos to card); false }
                assertEquals(truth, test.sortedBy { it.first })

                val moves = movesOf(game)
                if (moves.isEmpty()) break
                game.doMove(moves.random(rng))
            }
        }
    }

    @Test
    fun testUndoing() {
        val rng = Random(14)
        for (i in 0 until 1000) {
            val game = Solitaire.new(ksShuffle(12 + i), 3)
            for (step in 0 until 100) {
                val moves = movesOf(game)
                if (moves.isEmpty()) break

                val state = game.encode()
                game.decode(state)
                assertTrue(game.isValid())

                val gg = game.copy()
                gg.hiddenClear()
                assertTrue(gg.isValid())
                assertEquals(state, game.encode())

                val ids = game.getDeck().iterAll()
                val m = moves.random(rng)
                val undo = undoInfoOf(game.doMove(m))
                val nextState = game.encode()
                assertNotEquals(state, nextState)
                game.undoMove(m, undo)
                assertEquals(ids, game.getDeck().iterAll())
                assertEquals(state, game.encode())
                game.decode(state)
                assertEquals(state, game.encode())
                assertTrue(game.equivalentTo(gg))

                game.doMove(m)
                assertEquals(nextState, game.encode())
            }
        }
    }

    @Test
    fun testDeepUndoing() {
        val rng = Random(14)
        val nStep = 100
        for (i in 0 until 1000) {
            val game = Solitaire.new(ksShuffle(12 + i), 3)
            val history = ArrayList<Pair<Move, Int>>()
            val enc = ArrayList<Encode>()
            val states = ArrayList<Solitaire>()

            assertTrue(game.isValid())
            for (step in 0 until nStep) {
                val moves = movesOf(game)
                if (moves.isEmpty()) break
                assertTrue(game.isValid())
                enc.add(game.encode())
                states.add(game.copy())
                val m = moves.random(rng)
                history.add(m to undoInfoOf(game.doMove(m)))
            }

            val newEnc = enc.toList()
            while (history.isNotEmpty()) {
                val (m, undo) = history.removeAt(history.lastIndex)
                game.undoMove(m, undo)
                assertEquals(enc.removeAt(enc.lastIndex), game.encode())
            }
            for ((e, state) in newEnc.zip(states)) {
                val g = game.copy()
                g.decode(e)
                assertTrue(g.isValid())
                assertTrue(g.equivalentTo(state))
            }
        }
    }

    // ---- convert.rs ----

    private fun doTestConvert(seed: Int) {
        val drawStep = 3
        val cards = ksShuffle(seed)
        val game = StandardSolitaire.new(cards, drawStep)

        val res1 = solve(Solitaire.from(game))
        val res2 = solve(Solitaire.new(cards, drawStep))
        assertEquals(res1.first, res2.first)
        assertEquals(res1.second, res2.second)
        val moves = res1.second ?: return

        val his = ArrayList<StandardMove>()
        val gameX = Solitaire.from(game)
        for (pos in moves.indices) {
            his.clear()
            assertTrue(convertMove(game, moves[pos], his))
            for (m in his) assertTrue(game.doMove(m))

            gameX.doMove(moves[pos])
            val gameC = Solitaire.from(game)
            assertTrue(gameC.isValid())
            assertTrue(gameX.equivalentTo(gameC))

            val gameCC = StandardSolitaire.from(gameC)
            for (m in moves.subList(pos + 1, moves.size)) gameC.doMove(m)
            assertNotNull(convertMoves(gameCC, moves.subList(pos + 1, moves.size)))
            assertTrue(gameC.isWin())
            assertTrue(gameCC.isWin())
        }
    }

    @Test
    fun testConvert() {
        for (seed in 12 until 20) doTestConvert(seed)
    }

    // ---- tests/midgame.rs ----

    @Test
    fun testFromCustomPilesInitialization() {
        val hiddenPiles = List(N_PILES) { if (it == 6) listOf(Card.of(12, 3)) else emptyList() }
        val openPiles = List(N_PILES) { if (it == 6) listOf(Card.of(11, 3)) else emptyList() }
        val template = (12 downTo 0).map { Card.of(it, 2) } + (12 downTo 2).map { Card.of(it, 1) }
        val deck = Deck.fromMidgame(listOf(Card.of(12, 2), Card.of(11, 2)), 0, 1, template)
        val game = StandardSolitaire.fromMidgame(hiddenPiles, openPiles, intArrayOf(13, 13, 11, 11), deck, true)

        // What the upstream test reads from the Solvitaire JSON: tableau, stock, waste, foundation.
        assertEquals(listOf(Card.of(12, 3)), game.getHidden()[6])
        assertEquals(listOf(Card.of(11, 3)), game.getPiles()[6])
        assertTrue((0 until 6).all { game.getHidden()[it].isEmpty() && game.getPiles()[it].isEmpty() })
        assertEquals(listOf(Card.of(12, 2), Card.of(11, 2)), game.getDeck().stock())
        assertTrue(game.getDeck().waste().isEmpty())
        assertEquals(listOf(13, 13, 11, 11), (0 until N_SUITS).map { game.getStack().get(it) })

        val (result, _) = solve(Solitaire.from(game))
        assertEquals(SearchResult.Solved, result)
    }
}
