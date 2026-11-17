package ge.yet.game.chess.domain.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChessRulesTest {
    private fun sq(name: String): Int = requireNotNull(ChessSquare.parse(name))
    private fun move(from: String, to: String, promotion: ChessPieceType? = null) = ChessMove(sq(from), sq(to), promotion)

    private fun ChessRules.play(vararg sans: String): ChessRules {
        for (san in sans) {
            val move = requireNotNull(parseSan(san)) { "cannot parse $san in ${fen()}" }
            assertTrue(doMove(move), san)
        }
        return this
    }

    private fun ChessRules.perft(depth: Int): Long {
        if (depth == 0) return 1
        var nodes = 0L
        for (m in legalMoves()) {
            playUnchecked(m)
            nodes += perft(depth - 1)
            undoMove()
        }
        return nodes
    }

    // ---- setup, FEN ----

    @Test
    fun start_position_has_twenty_moves_and_white_to_move() {
        val rules = ChessRules.standard()
        assertEquals(ChessColor.WHITE, rules.sideToMove)
        assertEquals(20, rules.legalMoves().size)
        assertEquals(ChessPiece.WHITE_QUEEN, rules.pieceAt(sq("d1")))
        assertEquals(ChessPiece.BLACK_QUEEN, rules.pieceAt(sq("d8")))
        assertFalse(ChessSquare.isLight(sq("a1")), "a1 is a dark cell")
        assertNull(rules.outcome())
    }

    @Test
    fun fen_round_trips_through_the_adapter() {
        val fens = listOf(
            ChessRules.START_FEN,
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1",
            "rnbqkbnr/ppp1p1pp/8/3pPp2/8/8/PPPP1PPP/RNBQKBNR w KQkq f6 0 3",
        )
        for (fen in fens) assertEquals(fen, ChessRules.fromFen(fen).fen(), fen)
    }

    @Test
    fun unreadable_fen_is_rejected() {
        assertFailsWith<IllegalArgumentException> { ChessRules.fromFen("not a fen") }
        assertFailsWith<IllegalArgumentException> { ChessRules.fromFen("8/8/8/8/8/8/8/8 w - - 0 1") }
    }

    @Test
    fun perft_through_the_adapter_matches_published_counts() {
        assertEquals(8_902L, ChessRules.standard().perft(3))
        // "Kiwipete", published perft position 2.
        assertEquals(2_039L, ChessRules.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1").perft(2))
        // Published perft position 3.
        assertEquals(2_812L, ChessRules.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1").perft(3))
    }

    @Test
    fun undo_restores_the_exact_position() {
        val rules = ChessRules.standard().play("e4", "e5", "Nf3", "Nc6", "Bb5")
        val before = rules.fen()
        val key = rules.zobristKey
        rules.play("a6")
        rules.undoMove()
        assertEquals(before, rules.fen())
        assertEquals(key, rules.zobristKey)
        repeat(5) { rules.undoMove() }
        assertEquals(ChessRules.START_FEN, rules.fen())
        assertNull(rules.undoMove())
    }

    // ---- special moves ----

    @Test
    fun castling_both_sides_for_both_colours() {
        val fen = "r3k2r/pppppppp/8/8/8/8/PPPPPPPP/R3K2R w KQkq - 0 1"
        ChessRules.fromFen(fen).run {
            val oo = move("e1", "g1")
            assertTrue(isCastle(oo))
            assertEquals("O-O", toSan(oo))
            doMove(oo)
            assertEquals(ChessPiece.WHITE_KING, pieceAt(sq("g1")))
            assertEquals(ChessPiece.WHITE_ROOK, pieceAt(sq("f1")))
            assertNull(pieceAt(sq("h1")))
            assertEquals("O-O-O", toSan(move("e8", "c8")))
            doMove(move("e8", "c8"))
            assertEquals(ChessPiece.BLACK_KING, pieceAt(sq("c8")))
            assertEquals(ChessPiece.BLACK_ROOK, pieceAt(sq("d8")))
        }
        ChessRules.fromFen(fen).run {
            assertTrue(doMove(move("e1", "c1")))
            assertEquals(ChessPiece.WHITE_ROOK, pieceAt(sq("d1")))
            assertTrue(doMove(move("e8", "g8")))
            assertEquals(ChessPiece.BLACK_ROOK, pieceAt(sq("f8")))
        }
    }

    @Test
    fun castling_is_illegal_out_of_through_or_into_check_and_after_moving() {
        // In check from the e-file rook.
        assertFalse(ChessRules.fromFen("4r1k1/8/8/8/8/8/8/R3K2R w KQ - 0 1").isLegal(move("e1", "g1")))
        // f1 attacked: cannot cross it.
        assertFalse(ChessRules.fromFen("5rk1/8/8/8/8/8/8/R3K2R w KQ - 0 1").isLegal(move("e1", "g1")))
        // g1 attacked: cannot land on it.
        assertFalse(ChessRules.fromFen("6rk/8/8/8/8/8/8/R3K2R w KQ - 0 1").isLegal(move("e1", "g1")))
        // b1 attacked does not stop O-O-O (the king does not cross b1).
        assertTrue(ChessRules.fromFen("1r4k1/8/8/8/8/8/8/R3K2R w KQ - 0 1").isLegal(move("e1", "c1")))
        // A piece in between.
        assertFalse(ChessRules.fromFen("6k1/8/8/8/8/8/8/R3KB1R w KQ - 0 1").isLegal(move("e1", "g1")))
        // The king moved and came back: rights are gone.
        val rules = ChessRules.fromFen("4k3/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        rules.play("Ke2", "Kd8", "Ke1", "Ke8")
        assertFalse(rules.isLegal(move("e1", "g1")))
        assertFalse(rules.isLegal(move("e1", "c1")))
        // The h-rook moved: only O-O-O remains.
        val rook = ChessRules.fromFen("4k3/8/8/8/8/8/8/R3K2R w KQ - 0 1").play("Rh2", "Kd8", "Rh1", "Ke8")
        assertFalse(rook.isLegal(move("e1", "g1")))
        assertTrue(rook.isLegal(move("e1", "c1")))
    }

    @Test
    fun en_passant_only_on_the_next_ply() {
        val rules = ChessRules.standard().play("e4", "a6", "e5", "d5")
        val ep = move("e5", "d6")
        assertTrue(rules.isLegal(ep))
        assertTrue(rules.isEnPassant(ep))
        assertTrue(rules.isCapture(ep))
        assertEquals(ChessPiece.BLACK_PAWN, rules.capturedBy(ep))
        assertEquals("exd6", rules.toSan(ep))
        assertEquals(ep, rules.parseSan("exd6"))
        rules.doMove(ep)
        assertNull(rules.pieceAt(sq("d5")), "the captured pawn leaves d5")
        assertEquals(ChessPiece.WHITE_PAWN, rules.pieceAt(sq("d6")))

        val late = ChessRules.standard().play("e4", "a6", "e5", "d5", "Nf3", "h6")
        assertFalse(late.isLegal(move("e5", "d6")), "the right expires after one ply")
    }

    @Test
    fun en_passant_that_exposes_the_king_is_illegal() {
        // After ...d5 the e5 pawn is pinned along the fifth rank by the h5 rook.
        val rules = ChessRules.fromFen("8/3p4/8/K3P2r/8/8/8/7k b - - 0 1").play("d5")
        assertFalse(rules.isLegal(move("e5", "d6")))
    }

    @Test
    fun promotion_offers_all_four_pieces_and_writes_san() {
        val rules = ChessRules.fromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1")
        val promotions = rules.legalMovesFrom(sq("a7")).map { it.promotion }.toSet()
        assertEquals(
            setOf(ChessPieceType.QUEEN, ChessPieceType.ROOK, ChessPieceType.BISHOP, ChessPieceType.KNIGHT),
            promotions,
        )
        assertEquals("a8=Q", rules.toSan(move("a7", "a8", ChessPieceType.QUEEN)))
        assertEquals("a8=N", rules.toSan(move("a7", "a8", ChessPieceType.KNIGHT)))
        rules.doMove(move("a7", "a8", ChessPieceType.KNIGHT))
        assertEquals(ChessPiece.WHITE_KNIGHT, rules.pieceAt(sq("a8")))
        assertFalse(rules.isLegal(move("a1", "a2", ChessPieceType.QUEEN)), "only pawns promote")
    }

    @Test
    fun black_promotes_with_capture_and_check() {
        val rules = ChessRules.fromFen("7k/8/8/8/8/8/1p6/R3K3 b - - 0 1")
        val m = move("b2", "a1", ChessPieceType.QUEEN)
        assertEquals("bxa1=Q+", rules.toSan(m))
        rules.doMove(m)
        assertEquals(ChessPiece.BLACK_QUEEN, rules.pieceAt(sq("a1")))
        assertTrue(rules.isCheck)
    }

    @Test
    fun pinned_piece_cannot_leave_the_line() {
        // The e4 knight is pinned by the e8 rook to the e1 king.
        val rules = ChessRules.fromFen("4r1k1/8/8/8/4N3/8/8/4K3 w - - 0 1")
        assertTrue(rules.legalMovesFrom(sq("e4")).isEmpty())
        // A pinned rook may still slide along the pin.
        val rook = ChessRules.fromFen("4r1k1/8/8/8/4R3/8/8/4K3 w - - 0 1")
        assertEquals(setOf("e2", "e3", "e5", "e6", "e7", "e8"), rook.legalMovesFrom(sq("e4")).map { ChessSquare.name(it.to) }.toSet())
    }

    @Test
    fun in_check_only_moves_that_resolve_it_are_legal() {
        val rules = ChessRules.fromFen("4k3/8/8/8/8/8/3q4/4K3 w - - 0 1")
        assertTrue(rules.isCheck)
        assertEquals(setOf(move("e1", "d2"), move("e1", "f1")), rules.legalMoves().toSet())
        assertFalse(rules.isLegal(move("e1", "e2")), "e2 stays attacked")
    }

    // ---- SAN ----

    @Test
    fun san_disambiguates_by_file_then_rank_then_both() {
        assertEquals("Nbd2", ChessRules.fromFen("4k3/8/8/8/8/5N2/8/1N2K3 w - - 0 1").toSan(move("b1", "d2")))
        assertEquals("R1a3", ChessRules.fromFen("R7/8/8/8/8/8/7k/R3K3 w - - 0 1").toSan(move("a1", "a3")))
        assertEquals("Qh4e1", ChessRules.fromFen("6k1/8/8/8/4Q2Q/8/8/K6Q w - - 0 1").toSan(move("h4", "e1")))
        assertEquals("Nf3", ChessRules.standard().toSan(move("g1", "f3")))
        assertEquals("e4", ChessRules.standard().toSan(move("e2", "e4")))
    }

    @Test
    fun san_marks_captures_checks_and_mate() {
        val rules = ChessRules.standard().play("e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6")
        assertEquals("Qxf7#", rules.toSan(move("h5", "f7")))
        assertEquals("Bxf7+", rules.toSan(move("c4", "f7")))
        assertEquals("Qxe5+", rules.toSan(move("h5", "e5")))
    }

    @Test
    fun san_round_trips_for_every_legal_move_of_a_played_game() {
        val rules = ChessRules.standard()
        val random = kotlin.random.Random(7)
        repeat(120) {
            val legal = rules.legalMoves()
            if (legal.isEmpty() || rules.outcome() != null) return@repeat
            for (m in legal) assertEquals(m, rules.parseSan(rules.toSan(m)), "${rules.fen()} $m")
            rules.playUnchecked(legal[random.nextInt(legal.size)])
        }
    }

    @Test
    fun replay_from_san_restores_the_same_position() {
        val sans = listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "a6")
        val replayed = ChessRules.fromSan(ChessRules.START_FEN, sans)
        assertEquals(ChessRules.standard().play(*sans.toTypedArray()).fen(), replayed.fen())
        assertEquals(10, replayed.plyCount)
        assertFailsWith<IllegalArgumentException> { ChessRules.fromSan(ChessRules.START_FEN, listOf("e4", "e4")) }
    }

    // ---- game end ----

    @Test
    fun checkmate_wins_for_the_checking_side() {
        val rules = ChessRules.standard().play("f3", "e5", "g4", "Qh4")
        assertTrue(rules.isCheckmate)
        assertEquals(ChessOutcome.Checkmate(ChessColor.BLACK), rules.outcome())
        assertTrue(rules.legalMoves().isEmpty())
    }

    @Test
    fun stalemate_is_a_draw() {
        val rules = ChessRules.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertFalse(rules.isCheck)
        assertTrue(rules.isStalemate)
        assertEquals(ChessOutcome.Stalemate, rules.outcome())
    }

    @Test
    fun threefold_repetition_is_applied_on_the_third_occurrence() {
        val rules = ChessRules.standard()
        rules.play("Nf3", "Nf6", "Ng1", "Ng8")
        assertEquals(2, rules.repetitionCount())
        assertNull(rules.outcome())
        rules.play("Nf3", "Nf6", "Ng1")
        assertNull(rules.outcome())
        rules.play("Ng8")
        assertEquals(3, rules.repetitionCount())
        assertEquals(ChessOutcome.ThreefoldRepetition, rules.outcome())
    }

    @Test
    fun repetition_needs_the_same_castling_rights() {
        // The first occurrence still has castling rights; after the rooks shuffle they are gone.
        val rules = ChessRules.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        rules.play("Rh2", "Rh7", "Rh1", "Rh8")
        rules.play("Rh2", "Rh7", "Rh1", "Rh8")
        assertEquals(2, rules.repetitionCount(), "the start position had rights and does not count")
        assertNull(rules.outcome())
        rules.play("Rh2", "Rh7", "Rh1", "Rh8")
        assertEquals(ChessOutcome.ThreefoldRepetition, rules.outcome())
    }

    @Test
    fun fifty_move_rule_draws_at_one_hundred_quiet_plies() {
        val rules = ChessRules.fromFen("8/8/8/4k3/8/8/8/R3K3 w - - 98 80")
        rules.play("Ra2")
        assertNull(rules.outcome())
        rules.play("Kd5")
        assertTrue(rules.isFiftyMoveRule)
        assertEquals(ChessOutcome.FiftyMoveRule, rules.outcome())
        // A pawn move resets the clock.
        val pawn = ChessRules.fromFen("8/8/8/4k3/8/8/P7/4K3 w - - 99 80").play("a3")
        assertEquals(0, pawn.halfMoveClock)
    }

    @Test
    fun checkmate_on_the_hundredth_ply_beats_the_fifty_move_rule() {
        val rules = ChessRules.fromFen("6k1/5ppp/8/8/8/8/8/R5K1 w - - 99 80").play("Ra8")
        assertEquals(ChessOutcome.Checkmate(ChessColor.WHITE), rules.outcome())
    }

    @Test
    fun insufficient_material_is_exactly_the_brief_list() {
        fun dead(fen: String) = ChessRules.fromFen(fen).isInsufficientMaterial
        assertTrue(dead("8/8/8/4k3/8/8/8/4K3 w - - 0 1"), "K v K")
        assertTrue(dead("8/8/8/4k3/8/8/8/2B1K3 w - - 0 1"), "K+B v K")
        assertTrue(dead("8/8/8/4k3/8/8/8/1N2K3 b - - 0 1"), "K+N v K")
        assertTrue(dead("8/8/8/2b1k3/8/8/8/2B1K3 w - - 0 1"), "K+B v K+B, both bishops on dark cells")
        assertFalse(dead("8/8/8/3bk3/8/8/8/2B1K3 w - - 0 1"), "K+B v K+B on different colours")
        assertFalse(dead("8/8/8/3nk3/8/8/8/2B1K3 w - - 0 1"), "K+B v K+N")
        assertFalse(dead("8/8/8/4k3/8/8/8/1NN1K3 w - - 0 1"), "K+N+N v K")
        assertFalse(dead("8/8/8/4k3/8/8/P7/4K3 w - - 0 1"), "a pawn")
        assertFalse(dead("8/8/8/4k3/8/8/8/R3K3 w - - 0 1"), "a rook")
        assertEquals(ChessOutcome.InsufficientMaterial, ChessRules.fromFen("8/8/8/4k3/8/8/8/4K3 w - - 0 1").outcome())
    }

    @Test
    fun capture_into_bare_kings_ends_the_game() {
        val rules = ChessRules.fromFen("8/8/8/4k3/8/8/3rn3/4K3 w - - 0 1")
        assertNull(rules.outcome())
        rules.play("Kxd2")
        assertEquals(ChessOutcome.InsufficientMaterial, rules.outcome(), "K v K+N after the rook is taken")
    }

    @Test
    fun capturing_the_last_piece_leaves_bare_kings() {
        val rules = ChessRules.fromFen("8/8/8/4k3/8/8/4n3/4K3 w - - 0 1").play("Kxe2")
        assertEquals(ChessOutcome.InsufficientMaterial, rules.outcome())
    }

    @Test
    fun zobrist_key_matches_for_transposed_move_orders_and_copies_are_independent() {
        val a = ChessRules.standard().play("Nf3", "Nf6", "Nc3", "Nc6")
        val b = ChessRules.standard().play("Nc3", "Nc6", "Nf3", "Nf6")
        assertEquals(a.zobristKey, b.zobristKey)
        assertNotEquals(a.zobristKey, ChessRules.standard().zobristKey)
        val copy = a.copy()
        copy.play("e4")
        assertNotEquals(copy.fen(), a.fen())
        assertEquals(4, a.plyCount)
        assertEquals(5, copy.plyCount)
    }

    @Test
    fun legal_captures_include_en_passant_and_capturing_promotions_only() {
        val rules = ChessRules.fromFen("1n5k/P7/8/3pP3/8/8/8/K7 w - d6 0 1")
        val captures = rules.legalCaptures().map { it.toString() }.toSet()
        assertTrue("e5d6" in captures)
        assertTrue(captures.any { it.startsWith("a7b8") })
        assertTrue(captures.none { it.startsWith("a7a8") })
    }
}
