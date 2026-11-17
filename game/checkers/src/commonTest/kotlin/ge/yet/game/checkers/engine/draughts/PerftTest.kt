// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/test/java/pl/aiadvisors/draughts/PerftTest.java.
// Licensed under the MIT License; see LICENSE beside the ported main sources.
// Modified: JUnit 5 to kotlin.test with the same assertions and data.
package ge.yet.game.checkers.engine.draughts


import kotlin.test.Test
import kotlin.test.assertEquals

/** Leaf counts from the starting position; reference numbers from pydraughts 0.6.7 (`tools/perft.py`). */
class PerftTest {
    @Test
    fun brazilian() {
        for (d in 1 until BRAZILIAN.size) assertEquals(BRAZILIAN[d], perft(Rules.BRAZILIAN, Position.start(), d), "depth $d")
    }

    @Test
    fun russian() {
        for (d in 1 until RUSSIAN.size) assertEquals(RUSSIAN[d], perft(Rules.RUSSIAN, Position.start(), d), "depth $d")
    }

    companion object {
        internal val BRAZILIAN = longArrayOf(1, 7, 49, 302, 1469, 7473, 37628, 187302)
        internal val RUSSIAN = longArrayOf(1, 7, 49, 302, 1469, 7482, 37986, 190146)

        internal fun perft(rules: Rules, p: Position, depth: Int): Long {
            if (depth == 0) return 1
            var n: Long = 0
            for (m in rules.legalMoves(p)) n += if (depth == 1) 1 else perft(rules, p.play(m), depth - 1)
            return n
        }
    }
}
