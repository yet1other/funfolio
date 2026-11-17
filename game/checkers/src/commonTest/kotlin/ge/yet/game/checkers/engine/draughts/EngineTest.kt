// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/test/java/pl/aiadvisors/draughts/EngineTest.java.
// Licensed under the MIT License; see LICENSE beside the ported main sources.
// Modified: JUnit 5 to kotlin.test with the same assertions and data.
package ge.yet.game.checkers.engine.draughts


import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class EngineTest {
    @Test
    fun takesAForcedCapture() {
        val e = Engine(Rules.POLISH, Random(1))
        assertTrue(e.bestMove(Position.parse("b:a1,e3:f4,h8"), Engine.Level.INTERMEDIATE)!!.isCapture())
    }

    @Test
    fun strongLevelBeatsTheWeakestAndPlaysOnlyLegalMoves() {
        for (rules in Rules.entries) {
            val wins = IntArray(3)
            val seeds = Random(9)
            for (game in 0 until 6) {
                val g = Game(rules)
                val strong = if (game % 2 == 0) Color.WHITE else Color.BLACK
                val a = Engine(rules, Random(seeds.nextLong())).setTimeLimitMillis(300)
                val b = Engine(rules, Random(seeds.nextLong())).setTimeLimitMillis(300)
                var ply = 0
                while (ply < 200 && !g.result().isOver()) {
                    val strongToMove = g.sideToMove() == strong
                    val m = (if (strongToMove) a else b).bestMove(g, if (strongToMove) Engine.Level.ADVANCED else Engine.Level.BEGINNER)
                    assertNotNull(m)
                    g.play(m)
                    ply++
                }
                val r = g.result()
                wins[if (!r.isOver() || r.isDraw()) 1 else if (r.winner() == strong) 0 else 2]++
            }
            assertTrue(wins[0] >= 5, rules.toString() + " strong/draw/weak " + wins.contentToString())
        }
    }

    @Test
    fun respectsTheTimeLimit() {
        val e = Engine(Rules.POLISH, Random(2)).setTimeLimitMillis(500)
        val t0 = TimeSource.Monotonic.markNow()
        assertNotNull(e.bestMove(Position.start(), 30))
        val ms = t0.elapsedNow().inWholeMilliseconds
        assertTrue(ms < 1000, "took $ms ms")
        assertTrue(e.lastDepth() >= 4, "depth " + e.lastDepth())
    }

    /** The Java test cancels from a second thread; the port cancels from a coroutine on another dispatcher. */
    @Test
    fun cancelledEngineReturnsNothing() = runTest(timeout = 30.seconds) {
        val e = Engine(Rules.POLISH).setTimeLimitMillis(60_000)
        val canceller = launch(Dispatchers.Default) {
            delay(200)
            e.cancel()
        }
        val t0 = TimeSource.Monotonic.markNow()
        val move = withContext(Dispatchers.Default) { e.bestMove(Position.start(), 40) }
        assertNull(move)
        assertTrue(t0.elapsedNow().inWholeMilliseconds < 2000)
        canceller.join()
        assertNull(e.bestMove(Position.start(), Engine.Level.BEGINNER))
    }

    @Test
    fun noMoveWhenTheGameIsLost() {
        assertNull(Engine(Rules.POLISH).bestMove(Position.parse("b:b2,c1:a3"), Engine.Level.STRONG))
    }

    @Test
    fun evaluationIsSymmetric() {
        assertEquals(0, Engine.evaluate(Position.start()))
        assertEquals(Engine.evaluate(Position.parse("w:Kc3,e3:d6")), -Engine.evaluate(Position.parse("b:Kc3,e3:d6")))
    }
}
