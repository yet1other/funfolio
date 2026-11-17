package ge.yet.game.chess.ai

import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.chess.domain.rules.ChessSquare

/**
 * Static evaluation in centipawns from the side to move's point of view:
 * material, original piece-square tables, the bishop pair, passed pawns and,
 * in the middlegame, king safety (pawn shield and open files near the king).
 *
 * The tables are written for this module. They are indexed from White's side
 * (a1 = 0); Black reads them mirrored by rank.
 */
internal object ChessEvaluation {
    const val BISHOP_PAIR = 30
    private val PASSED_BY_RANK = intArrayOf(0, 5, 10, 18, 30, 50, 80, 0)
    private const val SHIELD_PAWN = 12
    private const val OPEN_FILE_NEAR_KING = 18

    /** Non-pawn material (both sides, kings excluded) at or below which the endgame king table applies. */
    private const val ENDGAME_MATERIAL = 1_300

    // Each table is listed from rank 8 down to rank 1 so it reads like a board; [pst] flips it.
    private val PAWN = board(
        0, 0, 0, 0, 0, 0, 0, 0,
        40, 40, 40, 44, 44, 40, 40, 40,
        12, 14, 18, 26, 26, 18, 14, 12,
        6, 8, 10, 20, 20, 10, 8, 6,
        2, 2, 6, 16, 16, 6, 2, 2,
        4, 0, -2, 4, 4, -2, 0, 4,
        4, 6, 6, -14, -14, 6, 6, 4,
        0, 0, 0, 0, 0, 0, 0, 0,
    )
    private val KNIGHT = board(
        -44, -30, -22, -20, -20, -22, -30, -44,
        -30, -14, 0, 4, 4, 0, -14, -30,
        -20, 4, 10, 14, 14, 10, 4, -20,
        -18, 6, 14, 20, 20, 14, 6, -18,
        -18, 2, 14, 18, 18, 14, 2, -18,
        -20, 4, 10, 12, 12, 10, 4, -20,
        -30, -14, 0, 4, 4, 0, -14, -30,
        -44, -24, -22, -20, -20, -22, -24, -44,
    )
    private val BISHOP = board(
        -18, -10, -10, -10, -10, -10, -10, -18,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -10, 0, 6, 10, 10, 6, 0, -10,
        -10, 4, 6, 10, 10, 6, 4, -10,
        -10, 0, 10, 10, 10, 10, 0, -10,
        -10, 10, 10, 8, 8, 10, 10, -10,
        -10, 6, 0, 2, 2, 0, 6, -10,
        -18, -10, -12, -10, -10, -12, -10, -18,
    )
    private val ROOK = board(
        0, 0, 2, 4, 4, 2, 0, 0,
        8, 12, 12, 12, 12, 12, 12, 8,
        -4, 0, 0, 0, 0, 0, 0, -4,
        -4, 0, 0, 0, 0, 0, 0, -4,
        -4, 0, 0, 0, 0, 0, 0, -4,
        -4, 0, 0, 0, 0, 0, 0, -4,
        -4, 0, 0, 0, 0, 0, 0, -4,
        0, 0, 2, 6, 6, 4, 0, 0,
    )
    private val QUEEN = board(
        -18, -10, -8, -4, -4, -8, -10, -18,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -8, 0, 4, 4, 4, 4, 0, -8,
        -4, 0, 4, 6, 6, 4, 0, -4,
        -4, 0, 4, 6, 6, 4, 0, -4,
        -8, 2, 4, 4, 4, 4, 0, -8,
        -10, 0, 2, 0, 0, 0, 0, -10,
        -18, -10, -8, -2, -4, -8, -10, -18,
    )
    private val KING_MIDDLE = board(
        -32, -40, -40, -48, -48, -40, -40, -32,
        -32, -40, -40, -48, -48, -40, -40, -32,
        -32, -40, -40, -48, -48, -40, -40, -32,
        -30, -38, -38, -46, -46, -38, -38, -30,
        -22, -30, -30, -38, -38, -30, -30, -22,
        -12, -20, -20, -22, -22, -20, -20, -12,
        16, 16, 0, -4, -4, 0, 16, 16,
        18, 28, 12, 0, 2, 8, 28, 18,
    )
    private val KING_END = board(
        -46, -34, -24, -16, -16, -24, -34, -46,
        -28, -14, -4, 2, 2, -4, -14, -28,
        -24, -4, 14, 22, 22, 14, -4, -24,
        -24, -4, 22, 30, 30, 22, -4, -24,
        -24, -4, 22, 30, 30, 22, -4, -24,
        -24, -4, 14, 22, 22, 14, -4, -24,
        -28, -24, 0, 0, 0, 0, -24, -28,
        -46, -30, -28, -28, -28, -28, -30, -46,
    )

    /** Board-shaped table (rank 8 first) to a1-first indexing. */
    private fun board(vararg rows: Int): IntArray {
        require(rows.size == 64)
        return IntArray(64) { square -> rows[(7 - ChessSquare.rank(square)) * 8 + ChessSquare.file(square)] }
    }

    private fun pst(table: IntArray, square: Int, color: ChessColor): Int =
        if (color == ChessColor.WHITE) table[square] else table[(7 - ChessSquare.rank(square)) * 8 + ChessSquare.file(square)]

    private val PIECES = ChessPiece.entries

    /** [scratch] is a 64-entry buffer the caller may reuse between calls on one thread. */
    fun evaluate(rules: ChessRules, scratch: IntArray = IntArray(64)): Int {
        rules.pieceCodes(scratch)
        var nonPawnMaterial = 0
        var whiteBishops = 0
        var blackBishops = 0
        // Per file, a bitmask of the ranks holding a pawn of that side.
        val whitePawnsByFile = IntArray(8)
        val blackPawnsByFile = IntArray(8)
        var whiteKing = -1
        var blackKing = -1
        for (square in 0 until 64) {
            val code = scratch[square]
            if (code == 0) continue
            val piece = PIECES[code - 1]
            val type = piece.type
            val white = piece.color == ChessColor.WHITE
            when (type) {
                ChessPieceType.PAWN -> {
                    val file = ChessSquare.file(square)
                    val bit = 1 shl ChessSquare.rank(square)
                    if (white) whitePawnsByFile[file] = whitePawnsByFile[file] or bit
                    else blackPawnsByFile[file] = blackPawnsByFile[file] or bit
                }
                ChessPieceType.KING -> if (white) whiteKing = square else blackKing = square
                ChessPieceType.BISHOP -> {
                    nonPawnMaterial += type.value
                    if (white) whiteBishops++ else blackBishops++
                }
                else -> nonPawnMaterial += type.value
            }
        }
        val endgame = nonPawnMaterial <= ENDGAME_MATERIAL
        var white = 0
        var black = 0
        for (square in 0 until 64) {
            val code = scratch[square]
            if (code == 0) continue
            val piece = PIECES[code - 1]
            val color = piece.color
            val table = when (piece.type) {
                ChessPieceType.PAWN -> PAWN
                ChessPieceType.KNIGHT -> KNIGHT
                ChessPieceType.BISHOP -> BISHOP
                ChessPieceType.ROOK -> ROOK
                ChessPieceType.QUEEN -> QUEEN
                ChessPieceType.KING -> if (endgame) KING_END else KING_MIDDLE
            }
            var score = piece.type.value + pst(table, square, color)
            if (piece.type == ChessPieceType.PAWN && isPassed(square, color, whitePawnsByFile, blackPawnsByFile)) {
                val ownRank = if (color == ChessColor.WHITE) ChessSquare.rank(square) else 7 - ChessSquare.rank(square)
                score += PASSED_BY_RANK[ownRank] * (if (endgame) 2 else 1)
            }
            if (color == ChessColor.WHITE) white += score else black += score
        }
        if (whiteBishops >= 2) white += BISHOP_PAIR
        if (blackBishops >= 2) black += BISHOP_PAIR
        if (!endgame) {
            if (whiteKing >= 0) white += kingSafety(whiteKing, ChessColor.WHITE, whitePawnsByFile, blackPawnsByFile)
            if (blackKing >= 0) black += kingSafety(blackKing, ChessColor.BLACK, blackPawnsByFile, whitePawnsByFile)
        }
        val fromWhite = white - black
        return if (rules.sideToMove == ChessColor.WHITE) fromWhite else -fromWhite
    }

    /** No enemy pawn ahead on this file or the two next to it. */
    private fun isPassed(square: Int, color: ChessColor, whiteByFile: IntArray, blackByFile: IntArray): Boolean {
        val file = ChessSquare.file(square)
        val rank = ChessSquare.rank(square)
        val enemy = if (color == ChessColor.WHITE) blackByFile else whiteByFile
        val ahead = if (color == ChessColor.WHITE) (0xFF shl (rank + 1)) and 0xFF else (1 shl rank) - 1
        for (f in (file - 1).coerceAtLeast(0)..(file + 1).coerceAtMost(7)) {
            if (enemy[f] and ahead != 0) return false
        }
        return true
    }

    /** Pawn shield in front of the king and a penalty for open files next to it. */
    private fun kingSafety(king: Int, color: ChessColor, ownByFile: IntArray, enemyByFile: IntArray): Int {
        val file = ChessSquare.file(king)
        val rank = ChessSquare.rank(king)
        val forward = if (color == ChessColor.WHITE) 1 else -1
        var score = 0
        for (f in (file - 1).coerceAtLeast(0)..(file + 1).coerceAtMost(7)) {
            val r1 = rank + forward
            val r2 = rank + 2 * forward
            val pawns = ownByFile[f]
            if (r1 in 0..7 && pawns and (1 shl r1) != 0) {
                score += SHIELD_PAWN
            } else if (r2 in 0..7 && pawns and (1 shl r2) != 0) {
                score += SHIELD_PAWN / 2
            }
            if (pawns == 0) score -= OPEN_FILE_NEAR_KING
            if (pawns == 0 && enemyByFile[f] == 0) score -= OPEN_FILE_NEAR_KING / 2
        }
        return score
    }
}
