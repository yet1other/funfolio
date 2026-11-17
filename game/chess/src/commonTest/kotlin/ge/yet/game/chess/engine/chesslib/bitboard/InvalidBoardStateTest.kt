// Ported from https://github.com/cvb941/kchesslib at commit 06e174023e4bcbf5a5ebb4c1ad4a32c3093d1149
// (a Kotlin Multiplatform fork of bhlangonijr/chesslib), file src/commonTest/kotlin/com/github/bhlangonijr/chesslib/bitboard/InvalidBoardStateTest.kt.
// Licensed under the Apache License, Version 2.0; see LICENSE and NOTICE in this directory.
// Modified: package renamed, declarations made internal.
package ge.yet.game.chess.engine.chesslib.bitboard // Or ge.yet.game.chess.engine.chesslib.board if preferred

import ge.yet.game.chess.engine.chesslib.Bitboard
import ge.yet.game.chess.engine.chesslib.Board
import ge.yet.game.chess.engine.chesslib.Piece
import ge.yet.game.chess.engine.chesslib.Side
import ge.yet.game.chess.engine.chesslib.Square
import ge.yet.game.chess.engine.chesslib.move.Move
import ge.yet.game.chess.engine.chesslib.move.MoveGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse // Keep for checking initial king state
import kotlin.test.assertTrue
import kotlin.test.assertNotEquals // Useful for checking list isn't empty

/**
 * Tests specifically targeting scenarios involving invalid board states,
 * particularly missing kings, reflecting the custom rule that moves are
 * still allowed for existing pieces.
 * Style adapted from BitboardTest.
 */
class InvalidBoardStateTest {

    // --- FEN Strings for Testing ---
    private val fenWhiteKingMissingWhiteMove = "8/8/8/8/8/8/k7/8 w - - 0 1" // Black king at a2
    private val fenBlackKingMissingBlackMove = "K7/8/8/8/8/8/8/8 b - - 0 1" // White king at a8
    private val fenForIsMoveLegalTest = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"


    /**
     * Test high-level board status checks (isStaleMate, isMated, isDraw)
     * on boards where the current player's king is missing.
     * The primary goal is to ensure these calls do not crash. The actual
     * results of these status checks are undefined/meaningless in this custom state.
     */
    @Test
    fun testHighLevelStatusOnKinglessBoard_ShouldNotCrash() {
        val board = Board()

        // Scenario 1: White to move, White King missing
        board.loadFromFen(fenWhiteKingMissingWhiteMove)
        assertEquals(Side.WHITE, board.sideToMove)
        assertTrue(board.getPieceLocation(Piece.WHITE_KING).isEmpty(), "White King should be missing (Scenario 1)")

        // Check status functions - test fails if any of these crash
        board.isStaleMate
        board.isMated
        board.isDraw
        println("Checked White King missing scenario without crashing.") // Optional feedback

        // Scenario 2: Black to move, Black King missing
        board.loadFromFen(fenBlackKingMissingBlackMove)
        assertEquals(Side.BLACK, board.sideToMove)
        assertTrue(board.getPieceLocation(Piece.BLACK_KING).isEmpty(), "Black King should be missing (Scenario 2)")

        // Check status functions - test fails if any of these crash
        board.isStaleMate
        board.isMated
        board.isDraw
        println("Checked Black King missing scenario without crashing.") // Optional feedback
    }

    /**
     * Test move generation on boards where the current player's king is missing.
     * Should not crash and should return moves for the pieces that *are* present,
     * according to the custom rule allowing moves without a king.
     */
    @Test
    fun testGenerateLegalMovesOnKinglessBoard_ShouldNotCrashAndContainMoves() {
        val board = Board()

        // Scenario 1: White to move, White King missing, White Rook at A1
        board.loadFromFen(fenWhiteKingMissingWhiteMove)
        board.setPiece(Piece.WHITE_ROOK, Square.A1) // Add the rook from the example image
        assertEquals(Side.WHITE, board.sideToMove)
        assertTrue(board.getPieceLocation(Piece.WHITE_KING).isEmpty())

        val legalMovesWhite = MoveGenerator.generateLegalMoves(board) // Test fails if this crashes
        // NEW EXPECTATION: Moves *should* exist for the rook
        assertNotEquals(0, legalMovesWhite.size, "Legal moves should exist for White Rook when White King is missing")
        // Optionally check for specific rook moves
        assertTrue(legalMovesWhite.contains(Move(Square.A1, Square.A2)), "Should contain Ra1a2")
        assertTrue(legalMovesWhite.contains(Move(Square.A1, Square.B1)), "Should contain Ra1b1")
        assertTrue(legalMovesWhite.contains(Move(Square.A1, Square.H1)), "Should contain Ra1h1")


        // Scenario 2: Black to move, Black King missing, Black Rook at H8
        board.loadFromFen(fenBlackKingMissingBlackMove)
        board.setPiece(Piece.BLACK_ROOK, Square.H8) // Add a piece that could potentially move
        assertEquals(Side.BLACK, board.sideToMove)
        assertTrue(board.getPieceLocation(Piece.BLACK_KING).isEmpty())

        val legalMovesBlack = MoveGenerator.generateLegalMoves(board) // Test fails if this crashes
        // NEW EXPECTATION: Moves *should* exist for the rook
        assertNotEquals(0, legalMovesBlack.size, "Legal moves should exist for Black Rook when Black King is missing")
        assertTrue(legalMovesBlack.contains(Move(Square.H8, Square.H7)), "Should contain Rh8h7")
        assertTrue(legalMovesBlack.contains(Move(Square.H8, Square.G8)), "Should contain Rh8g8")
        assertTrue(legalMovesBlack.contains(Move(Square.H8, Square.A8)), "Should contain Rh8a8")
    }

    /**
     * Test isMoveLegal directly on boards where the current player's king is missing.
     * Should not crash and should return true for valid piece moves, according to the
     * custom rule allowing moves without a king.
     */
    @Test
    fun testIsMoveLegalOnKinglessBoard_ShouldNotCrashAndReturnTrue() {
        val board = Board()

        // --- White King Missing Scenario ---
        board.loadFromFen(fenForIsMoveLegalTest) // Start valid
        assertEquals(Side.WHITE, board.sideToMove)
        val whiteKingSquare = board.getKingSquare(Side.WHITE)
        assertFalse(whiteKingSquare == Square.NONE, "White king should exist initially")

        val pseudoMovesWhite = MoveGenerator.generatePseudoLegalMoves(board)
        val pawnMoveWhite = pseudoMovesWhite.find { it.from == Square.E2 && it.to == Square.E4 }
        assertTrue(pawnMoveWhite != null, "Could not find E2-E4 pseudo-legal move")

        // Remove king *after* getting a pseudo-legal move
        board.unsetPiece(Piece.WHITE_KING, whiteKingSquare)
        assertTrue(board.getKingSquare(Side.WHITE) == Square.NONE, "White king should be removed")

        // Test isMoveLegal - fails if it crashes
        val isLegalWhite = board.isMoveLegal(pawnMoveWhite!!, true)
        // NEW EXPECTATION: Move *should* be considered legal now
        assertTrue(isLegalWhite, "Move should be legal when White King is missing (custom rule)")

        // --- Black King Missing Scenario ---
        board.loadFromFen(fenForIsMoveLegalTest) // Reset to valid start
        board.doMove(Move(Square.E2, Square.E4)) // White moves first
        assertEquals(Side.BLACK, board.sideToMove)
        val blackKingSquare = board.getKingSquare(Side.BLACK)
        assertFalse(blackKingSquare == Square.NONE, "Black king should exist initially")

        val pseudoMovesBlack = MoveGenerator.generatePseudoLegalMoves(board)
        val pawnMoveBlack = pseudoMovesBlack.find { it.from == Square.E7 && it.to == Square.E5 }
        assertTrue(pawnMoveBlack != null, "Could not find E7-E5 pseudo-legal move")

        // Remove king
        board.unsetPiece(Piece.BLACK_KING, blackKingSquare)
        assertTrue(board.getKingSquare(Side.BLACK) == Square.NONE, "Black king should be removed")

        // Test isMoveLegal - fails if it crashes
        val isLegalBlack = board.isMoveLegal(pawnMoveBlack!!, true)
        // NEW EXPECTATION: Move *should* be considered legal now
        assertTrue(isLegalBlack, "Move should be legal when Black King is missing (custom rule)")
    }


    /**
     * Test direct calls to Bitboard attack generation functions with Square.NONE.
     * These should handle the invalid input gracefully and not crash, returning 0L.
     * (This test remains unchanged as it tests the low-level robustness).
     */
    @Test
    fun testBitboardAttacksWithSquareNone_ShouldNotCrashAndReturnZero() {
        val occupied = 0L // Occupancy doesn't matter for this test

        // Test functions - test fails if any call crashes
        assertEquals(0L, Bitboard.getRookAttacks(occupied, Square.NONE), "Rook attacks(NONE)")
        assertEquals(0L, Bitboard.getBishopAttacks(occupied, Square.NONE), "Bishop attacks(NONE)")
        assertEquals(0L, Bitboard.getQueenAttacks(occupied, Square.NONE), "Queen attacks(NONE)")
        assertEquals(0L, Bitboard.getKnightAttacks(Square.NONE, occupied), "Knight attacks(NONE)")
        assertEquals(0L, Bitboard.getKingAttacks(Square.NONE, occupied), "King attacks(NONE)")
        assertEquals(0L, Bitboard.getPawnAttacks(Side.WHITE, Square.NONE), "White Pawn attacks(NONE)")
        assertEquals(0L, Bitboard.getPawnAttacks(Side.BLACK, Square.NONE), "Black Pawn attacks(NONE)")
        // Assuming pawn moves/captures also have the Square.NONE check internally or are bypassed
        assertEquals(0L, Bitboard.getPawnCaptures(Side.WHITE, Square.NONE, occupied, Square.NONE), "White Pawn captures(NONE)")
        assertEquals(0L, Bitboard.getPawnMoves(Side.WHITE, Square.NONE, occupied), "White Pawn moves(NONE)")


        println("Checked direct Bitboard attacks with Square.NONE without crashing.") // Optional
    }
}
