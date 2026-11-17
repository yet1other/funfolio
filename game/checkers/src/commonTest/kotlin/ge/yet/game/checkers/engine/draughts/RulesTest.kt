// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/test/java/pl/aiadvisors/draughts/RulesTest.java.
// Licensed under the MIT License; see LICENSE beside the ported main sources.
// Modified: JUnit 5 to kotlin.test with the same assertions and data.
package ge.yet.game.checkers.engine.draughts


import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The rules spelled out one by one. The bulk check against pydraughts is [OracleTest]. */
class RulesTest {
    @Test
    fun startingPosition() {
        val start = Position.start()
        assertEquals(12, start.count(Color.WHITE))
        assertEquals(12, start.count(Color.BLACK))
        assertEquals(Color.WHITE, start.sideToMove())
        assertEquals(7, Rules.POLISH.legalMoves(start).size)
        assertEquals(Position.START, start.toShort())
        for (i in 0 until 64) if (start.pieceAt(i) != null) assertTrue(Square.isDark(i))
        assertTrue(Square.isDark(Square.parse("a1")))
        assertFalse(Square.isDark(Square.parse("b1")))
        assertSame(Rules.BRAZILIAN, Rules.POLISH)
    }

    @Test
    fun menStepForwardOnly() {
        assertEquals(set("d4-c5", "d4-e5"), moves("w:d4:h8"))
        assertEquals(set("e5-d4", "e5-f4"), moves("b:a1:e5"))
    }

    @Test
    fun captureIsCompulsoryAndMenCaptureBackwards() {
        assertEquals(set("d4:b6"), moves("w:d4,a1:c5"))
        assertEquals(set("d4:b2"), moves("w:d4:c3,h8"))
    }

    @Test
    fun longestCaptureIsCompulsoryCountingPiecesNotKings() {
        assertEquals(set("a1:c3:e5"), moves("w:a1,h2:b2,d4,g3"))
        assertEquals(set("c1:a3", "h2:f4"), moves("w:c1,h2:Kb2,g3"))
    }

    @Test
    fun flyingKings() {
        assertEquals(set("a1:d4", "a1:e5", "a1:f6", "a1:g7", "a1:h8"), moves("w:Ka1:c3"))
        assertEquals(6, moves("w:Ka1:h8").size)
        assertTrue(moves("w:Ka1:b2,c3").isEmpty(), "two in a row cannot be jumped")
        assertEquals(set("g1-f2", "g1-h2"), moves("w:Ka1,g1:b2,c3"))
    }

    @Test
    fun kingMustLandWhereTheCaptureContinues() {
        for (r in Rules.entries) assertEquals(set("a1:e5:g3", "a1:e5:h2"), moves(r, "w:Ka1:c3,f4"), r.name)
    }

    @Test
    fun turkishStrike() {
        for (m in Rules.POLISH.legalMoves(Position.parse("w:Ka1:b2,d4,f4,d6,f6"))) {
            val c: MutableSet<Int> = HashSet()
            for (x in m.captured()) assertTrue(c.add(x), "never jump the same piece twice $m")
        }
    }

    @Test
    fun manPassingTheLastRowStaysAMan() {
        val p = Position.parse("w:b6,a1:c7,e7,h2")
        val l = Rules.POLISH.legalMoves(p)
        assertEquals("b6:d8:f6", l[0].toString())
        assertFalse(l[0].promotes())
        assertEquals(Piece.WHITE_MAN, p.play(l[0]).pieceAt("f6"))
        val crown = Position.parse("w:c5,a1:b6,h2")
        assertEquals(Piece.WHITE_MAN, crown.play(Rules.POLISH.legalMoves(crown)[0]).pieceAt("a7"))
    }

    @Test
    fun promotion() {
        val end = Position.parse("w:b6,a1:c7,h2")
        val m = Rules.POLISH.parseMove(end, "b6:d8")
        assertTrue(m.promotes())
        assertEquals(Piece.WHITE_KING, end.play(m).pieceAt("d8"))
        val step = Position.parse("w:c7,a1:h2")
        assertEquals(Piece.WHITE_KING, step.play(Rules.POLISH.parseMove(step, "c7-b8")).pieceAt("b8"))
        val black = Position.parse("b:h8:b2")
        assertEquals(Piece.BLACK_KING, black.play(Rules.POLISH.parseMove(black, "b2-a1")).pieceAt("a1"))
    }

    @Test
    fun russianPromotesDuringCaptureAndContinuesAsKing() {
        assertEquals(set("b6:d8"), moves(Rules.BRAZILIAN, "w:b6:c7,f6"))
        assertEquals(set("b6:d8:g5", "b6:d8:h4"), moves(Rules.RUSSIAN, "w:b6:c7,f6"))
        val p = Position.parse("w:b6:c7,f6")
        val m = Rules.RUSSIAN.parseMove(p, "b6:d8:h4")
        assertTrue(m.promotes())
        assertEquals(Piece.WHITE_KING, p.play(m).pieceAt("h4"))
    }

    @Test
    fun russianHasNoMaximumCaptureRule() {
        assertEquals(set("a1:c3:e5"), moves(Rules.BRAZILIAN, "w:a1,h2:b2,d4,g3"))
        assertEquals(set("a1:c3:e5", "h2:f4"), moves(Rules.RUSSIAN, "w:a1,h2:b2,d4,g3"))
    }

    @Test
    fun winsAndLosses() {
        val blocked = Game(Rules.POLISH, Position.parse("b:b2,c1:a3"))
        assertEquals(Color.WHITE, blocked.result().winner())
        assertEquals(GameResult.Reason.NO_MOVES, blocked.result().reason())
        val last = Game(Rules.POLISH, Position.parse("w:c3:d4"))
        last.play("c3:e5")
        assertEquals(Color.WHITE, last.result().winner())
        assertEquals(GameResult.Reason.NO_PIECES, last.result().reason())
        assertFalse(Game().result().isOver())
        assertSame(GameResult.ONGOING, Game().result())
        assertFailsWith<IllegalStateException> { last.play("e5-f6") }
    }

    @Test
    fun threefoldRepetition() {
        val g = Game(Rules.POLISH, Position.parse("w:Kc1:Kh8"))
        val dance = arrayOf("c1-d2", "h8-g7", "d2-c1", "g7-h8")
        var i = 0
        while (i < 8 && !g.result().isOver()) {
            g.play(dance[i % 4])
            i++
        }
        assertTrue(g.result().isDraw())
        assertEquals(GameResult.Reason.THREEFOLD_REPETITION, g.result().reason())
        assertEquals(8, g.moves().size)
    }

    @Test
    fun kingMoveLimit() {
        val slow = Position.parse("w:Ka1,Kc1:Kh8,Kf8").withQuietPlies(50)
        assertEquals(GameResult.Reason.KING_MOVES_LIMIT, Game(Rules.POLISH, slow).result().reason())
        assertFalse(Game(Rules.POLISH, slow.withQuietPlies(49)).result().isOver())
        assertEquals(GameResult.Reason.KING_MOVES_LIMIT, Game(Rules.RUSSIAN, slow.withQuietPlies(30)).result().reason())
        val reset = Position.parse("w:Ka1,c1:Kh8").withQuietPlies(10)
        assertEquals(0, reset.play(Rules.POLISH.parseMove(reset, "c1-d2")).quietPlies())
        assertEquals(11, reset.play(Rules.POLISH.parseMove(reset, "a1-b2")).quietPlies())
    }

    @Test
    fun gamesReplayFromText() {
        for (rules in Rules.entries) {
            val g = Game(rules)
            val r = Random(4)
            val played: MutableList<String> = ArrayList()
            var i = 0
            while (i < 80 && !g.result().isOver()) {
                val l = g.legalMoves()
                val m = l[r.nextInt(l.size)]
                played.add(if (i % 2 == 0) m.toString() else m.toNumeric())
                g.play(m)
                i++
            }
            val replay = Game(rules)
            for (s in played) replay.play(s)
            assertEquals(g.position(), replay.position())
            assertTrue(replay.undo())
            assertEquals(g.positions()[g.positions().size - 2], replay.position())
        }
    }

    @Test
    fun illegalInputIsRejected() {
        assertFailsWith<IllegalArgumentException>("light square") { Position.parse("w:b1:h8") }
        assertFailsWith<IllegalArgumentException>("twice") { Position.parse("w:a1,a1:h8") }
        assertFailsWith<IllegalArgumentException> { Position.parse("x:a1:h8") }
        assertFailsWith<IllegalArgumentException> { Game().play("a3-a4") }
        assertFailsWith<IllegalArgumentException> { Game().play("c3-d5") }
        assertFailsWith<IllegalArgumentException> { Game().play("hello") }
    }

    companion object {
        internal fun moves(rules: Rules, position: String): Set<String> {
            val s: MutableSet<String> = LinkedHashSet()
            for (m in rules.legalMoves(Position.parse(position))) s.add(m.toString())
            return s
        }

        internal fun moves(position: String): Set<String> {
            return moves(Rules.POLISH, position)
        }

        internal fun set(vararg t: String): Set<String> {
            return linkedSetOf(*t)
        }
    }
}
