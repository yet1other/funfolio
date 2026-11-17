package ge.yet.game.checkers.domain.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The brief's engine tests, through the adapter (Russian rules). */
class CheckersRulesTest {
    private fun sq(name: String) = requireNotNull(CheckersSquare.parse(name))
    private fun notations(rules: CheckersRules) = rules.legalMoves().map { it.notation }.toSet()

    @Test
    fun start_position_has_seven_steps_and_white_moves_first() {
        val rules = CheckersRules.standard()
        assertEquals(CheckersColor.WHITE, rules.sideToMove)
        assertEquals(7, rules.legalMoves().size)
        assertFalse(rules.mustCapture)
        assertEquals(CheckersPiece.WHITE_MAN, rules.pieceAt(sq("a1")))
        assertTrue(CheckersSquare.isDark(sq("a1")))
        assertNull(rules.outcome())
    }

    @Test
    fun capture_is_forced_and_marks_the_capturing_pieces() {
        val rules = CheckersRules.fromFen("w:d4,a1:c5")
        assertTrue(rules.mustCapture)
        assertEquals(setOf("d4:b6"), notations(rules))
        assertEquals(setOf(sq("d4")), rules.capturingPieces())
        assertTrue(rules.legalMovesFrom(sq("a1")).isEmpty(), "a step is illegal while a capture exists")
    }

    @Test
    fun men_capture_backwards() {
        assertEquals(setOf("d4:b2"), notations(CheckersRules.fromFen("w:d4:c3,h8")))
    }

    @Test
    fun any_capture_sequence_may_be_chosen_not_only_the_longest() {
        val rules = CheckersRules.fromFen("w:a1,h2:b2,d4,g3")
        assertEquals(setOf("a1:c3:e5", "h2:f4"), notations(rules))
        assertEquals(setOf(sq("a1"), sq("h2")), rules.capturingPieces())
    }

    @Test
    fun a_flying_king_captures_from_a_distance_with_several_landings() {
        val rules = CheckersRules.fromFen("w:Ka1:c3")
        assertEquals(setOf("a1:d4", "a1:e5", "a1:f6", "a1:g7", "a1:h8"), notations(rules))
        assertEquals(listOf(sq("d4"), sq("e5"), sq("f6"), sq("g7"), sq("h8")), rules.nextLandings(listOf(sq("a1"))))
    }

    @Test
    fun a_king_must_land_where_the_capture_continues() {
        val rules = CheckersRules.fromFen("w:Ka1:c3,f4")
        assertEquals(setOf("a1:e5:g3", "a1:e5:h2"), notations(rules))
        assertEquals(listOf(sq("e5")), rules.nextLandings(listOf(sq("a1"))))
        assertEquals(listOf(sq("h2"), sq("g3")), rules.nextLandings(listOf(sq("a1"), sq("e5"))), "in board order")
        assertEquals(2, rules.completions(listOf(sq("a1"), sq("e5"))).size)
        assertEquals(1, rules.completions(listOf(sq("a1"), sq("e5"), sq("g3"))).size)
    }

    @Test
    fun turkish_strike_blocks_and_no_piece_is_jumped_twice() {
        val rules = CheckersRules.fromFen("w:Ka1:b2,d4,f4,d6,f6")
        for (move in rules.legalMoves()) assertEquals(move.captured.size, move.captured.toSet().size, move.notation)
        // Two in a row cannot be jumped.
        assertTrue(CheckersRules.fromFen("w:Ka1:b2,c3").legalMoves().none { it.isCapture })
    }

    @Test
    fun promotion_during_a_capture_continues_as_a_king() {
        val rules = CheckersRules.fromFen("w:b6:c7,f6")
        assertEquals(setOf("b6:d8:g5", "b6:d8:h4"), notations(rules))
        val move = rules.legalMoves().first { it.notation == "b6:d8:h4" }
        assertTrue(move.promotes)
        assertTrue(rules.doMove(move))
        assertEquals(CheckersPiece.WHITE_KING, rules.pieceAt(sq("h4")))
        assertNull(rules.pieceAt(sq("c7")), "captured pieces are removed after the sequence")
        assertNull(rules.pieceAt(sq("f6")))
    }

    @Test
    fun a_man_reaching_the_last_row_is_crowned() {
        val rules = CheckersRules.fromFen("w:c7,a1:h2")
        val step = rules.legalMoves().first { it.notation == "c7-b8" }
        assertTrue(step.promotes)
        rules.doMove(step)
        assertEquals(CheckersPiece.WHITE_KING, rules.pieceAt(sq("b8")))
    }

    @Test
    fun no_legal_move_or_no_pieces_loses() {
        assertEquals(CheckersOutcome.Win(CheckersColor.WHITE, noPieces = false), CheckersRules.fromFen("b:b2,c1:a3").outcome())
        val last = CheckersRules.fromFen("w:c3:d4")
        last.doMove(last.legalMoves().single())
        assertEquals(CheckersOutcome.Win(CheckersColor.WHITE, noPieces = true), last.outcome())
        assertFalse(last.doMove(CheckersMove(listOf(sq("e5"), sq("f6")), emptyList(), false, "e5-f6")), "no move after the end")
    }

    @Test
    fun threefold_repetition_draws() {
        val rules = CheckersRules.fromFen("w:Kc1:Kh8")
        val dance = listOf("c1-d2", "h8-g7", "d2-c1", "g7-h8")
        var i = 0
        while (rules.outcome() == null && i < 12) {
            assertTrue(rules.doMove(requireNotNull(rules.parseMove(dance[i % 4]))))
            i++
        }
        assertEquals(CheckersOutcome.Draw(repetition = true), rules.outcome())
        assertEquals(8, rules.plyCount)
    }

    @Test
    fun fifteen_king_moves_each_without_capture_draw() {
        val slow = CheckersRules.fromMoves("w:Ka1,Kc1:Kh8,Kf8", emptyList(), quietPlies = 30)
        assertEquals(CheckersOutcome.Draw(repetition = false), slow.outcome())
        assertNull(CheckersRules.fromMoves("w:Ka1,Kc1:Kh8,Kf8", emptyList(), quietPlies = 29).outcome())
        val reset = CheckersRules.fromMoves("w:Ka1,c1:Kh8", emptyList(), quietPlies = 10)
        reset.doMove(requireNotNull(reset.parseMove("c1-d2")))
        assertEquals(0, reset.quietPlies, "a man move resets the count")
    }

    @Test
    fun moves_replay_from_notation_and_undo_restores_the_position() {
        val played = listOf("c3-d4", "f6-e5", "d4:f6")
        val rules = CheckersRules.fromMoves(CheckersRules.START_FEN, listOf("c3-d4", "f6-e5"))
        assertEquals(setOf("d4:f6"), notations(rules), "the capture is forced")
        rules.doMove(requireNotNull(rules.parseMove("d4:f6")))
        val replayed = CheckersRules.fromMoves(CheckersRules.START_FEN, played)
        assertEquals(rules.fen(), replayed.fen())
        assertEquals(played, replayed.moves.map { it.notation })
        assertTrue(replayed.undoMove())
        assertEquals(2, replayed.plyCount)
        assertFailsWith<IllegalArgumentException> { CheckersRules.fromMoves(CheckersRules.START_FEN, listOf("c3-d5")) }
        assertFailsWith<IllegalArgumentException> { CheckersRules.fromFen("w:b1:h8") }
    }

    @Test
    fun copies_are_independent() {
        val rules = CheckersRules.standard()
        val copy = rules.copy()
        copy.doMove(copy.legalMoves().first())
        assertEquals(0, rules.plyCount)
        assertEquals(1, copy.plyCount)
    }
}
