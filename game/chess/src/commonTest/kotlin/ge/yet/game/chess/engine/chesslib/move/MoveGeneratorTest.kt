// Ported from https://github.com/cvb941/kchesslib at commit 06e174023e4bcbf5a5ebb4c1ad4a32c3093d1149
// (a Kotlin Multiplatform fork of bhlangonijr/chesslib), file src/commonTest/kotlin/com/github/bhlangonijr/chesslib/move/MoveGeneratorTest.kt.
// Licensed under the Apache License, Version 2.0; see LICENSE and NOTICE in this directory.
// Modified: package renamed, declarations made internal.
package ge.yet.game.chess.engine.chesslib.move

import ge.yet.game.chess.engine.chesslib.Bitboard.bbToSquareList
import ge.yet.game.chess.engine.chesslib.Board
import ge.yet.game.chess.engine.chesslib.Constants
import ge.yet.game.chess.engine.chesslib.Piece.Companion.make
import ge.yet.game.chess.engine.chesslib.PieceType
import ge.yet.game.chess.engine.chesslib.Side
import ge.yet.game.chess.engine.chesslib.Square
import ge.yet.game.chess.engine.chesslib.move.MoveGenerator.generateLegalMoves
import ge.yet.game.chess.engine.chesslib.move.MoveGenerator.generatePseudoLegalCaptures
import ge.yet.game.chess.engine.chesslib.move.MoveGeneratorException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue
/**
 * The type Move generator test.
 */
class MoveGeneratorTest {
    /**
     * Test b bto square.
     */
    @Test
    fun testBBtoSquare() {
        assertEquals(make(Side.BLACK, PieceType.PAWN).value(), "BLACK_PAWN")
        val pieces = (1L shl 10) or (1L shl 63) or (1L shl 45)

        val sqs = bbToSquareList(pieces)
        assertEquals(
            sqs.size.toLong(),
            listOf(Square.C2, Square.F6, Square.H8).size.toLong()
        )
    }

    /**
     * Test all move generation.
     *
     * @throws MoveGeneratorException the move generator exception
     */
    @Test
    @Throws(MoveGeneratorException::class)
    fun testAllMoveGeneration() {
        val board = Board()

        assertEquals("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", board.fen)
        var moves = generateLegalMoves(board)
        assertEquals(moves.size.toLong(), 20)

        var fen = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 0"
        board.loadFromFen(fen)
        assertEquals(
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 0",
            board.fen
        )
        moves = generateLegalMoves(board)
        assertEquals(moves.size.toLong(), 48)

        fen = "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 0"
        board.loadFromFen(fen)
        assertEquals("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 0", board.fen)
        moves = generateLegalMoves(board)
        assertEquals(moves.size.toLong(), 14)
    }

    @Test
    fun testAllCapturesGeneration() {
        val board = Board()
        board.loadFromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 0")

        var moves: List<Move?> = generatePseudoLegalCaptures(board)

        assertTrue(moves.contains(Move("g2h3", Side.WHITE)))
        assertTrue(moves.contains(Move("d5e6", Side.WHITE)))
        assertTrue(moves.contains(Move("e5g6", Side.WHITE)))
        assertTrue(moves.contains(Move("e5d7", Side.WHITE)))
        assertTrue(moves.contains(Move("e5f7", Side.WHITE)))
        assertTrue(moves.contains(Move("e2a6", Side.WHITE)))
        assertTrue(moves.contains(Move("f3h3", Side.WHITE)))
        assertTrue(moves.contains(Move("f3f6", Side.WHITE)))
        assertEquals(8, moves.size.toLong())

        board.loadFromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 0")

        moves = generatePseudoLegalCaptures(board)

        assertTrue(moves.contains(Move("b4f4", Side.WHITE)))
        assertEquals(1, moves.size.toLong())

        board.loadFromFen(Constants.startStandardFENPosition)

        moves = generatePseudoLegalCaptures(board)

        assertEquals(0, moves.size.toLong())
    }

    @Test
    @Throws(MoveGeneratorException::class)
    fun testIlegalEnPassant() {
        val board = Board()

        board.loadFromFen("8/1pp3p1/4pq1p/PP1bp3/1Q2pPk1/4P1P1/2B5/6K1 b - f3 0 34")

        val moves = generateLegalMoves(board)
        assertEquals(25, moves.size.toLong())
        assertFalse(
            moves.contains(Move(Square.E4, Square.F3)),
            "Illegal move generated",
        )
    }

    @Test
    fun testEmptyBoard() {
        val board = Board()

        board.loadFromFen("8/8/8/8/8/8/8/8 w KQkq - 0 0")

        val moves = generateLegalMoves(board)
        assertEquals(0, moves.size.toLong())
    }
}
