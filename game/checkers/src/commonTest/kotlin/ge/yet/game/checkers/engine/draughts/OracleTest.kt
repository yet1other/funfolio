// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/test/java/pl/aiadvisors/draughts/OracleTest.java.
// Licensed under the MIT License; see LICENSE beside the ported main sources.
// Modified: JUnit 5 to kotlin.test with the same assertions and data.
package ge.yet.game.checkers.engine.draughts


import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Compares move generation with pydraughts 0.6.7 on positions from `tools/oracle.py`: for each
 * position, the set of successor positions must be identical and no two of our moves may lead to the
 * same position. The fixtures are the upstream `oracle-brazilian.txt` and `oracle-russian.txt`
 * (the sample of about 600 positions per variant that the upstream repository ships), embedded
 * as Kotlin text because common tests cannot read JVM resources.
 */
class OracleTest {
    @Test
    fun brazilianMatchesPydraughts() {
        check(Rules.BRAZILIAN, "oracle-brazilian.txt", OracleBrazilianFixture.text())
    }

    @Test
    fun russianMatchesPydraughts() {
        check(Rules.RUSSIAN, "oracle-russian.txt", OracleRussianFixture.text())
    }

    companion object {
        internal fun norm(fen: String): String {
            val s = fen.split(":")
            return s[0] + ":W" + sort(s[1].substring(1)) + ":B" + sort(s[2].substring(1))
        }

        internal fun sort(list: String): String {
            if (list.isEmpty()) return ""
            val t = javaSplit(list, ',').toTypedArray()
            t.sort()
            return t.joinToString(",")
        }

        internal fun check(rules: Rules, resource: String, text: String) {
            var lines = 0
            var bad = 0
            var captures = 0
            var kings = 0
            val report = StringBuilder()
            for (line in text.lineSequence()) {
                if (line.isEmpty()) continue
                lines++
                val part = line.split("|")
                val want: Set<String> = javaSplit(part[1], ';').toSortedSetCompat()
                val p = Position.fromFen(part[0])
                assertEquals(norm(part[0]), norm(p.toFen()), "FEN round trip")
                val moves = rules.legalMoves(p)
                val got: MutableSet<String> = LinkedHashSet()
                for (m in moves) got.add(norm(p.play(m).toFen()))
                if (moves.isNotEmpty() && moves[0].isCapture()) captures++
                if (part[0].contains("K")) kings++
                if (got != want || got.size != moves.size) {
                    if (++bad <= 5) {
                        val onlyTheirs = want - got
                        val onlyOurs = got - want
                        report.append("\n").append(part[0]).append("\n  only pydraughts: ").append(onlyTheirs)
                            .append("\n  only ours: ").append(onlyOurs).append(" moves=").append(moves)
                    }
                }
            }
            println("$rules ($resource): $lines positions ($captures with captures, $kings with kings), mismatches: $bad")
            assertTrue(lines > 0, "no positions read")
            assertEquals(0, bad, "move generation differs from pydraughts:$report")
        }

        private fun List<String>.toSortedSetCompat(): Set<String> = sorted().toCollection(LinkedHashSet())
    }
}
