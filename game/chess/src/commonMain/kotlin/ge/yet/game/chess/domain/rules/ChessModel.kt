package ge.yet.game.chess.domain.rules

/** The two sides. White moves first. */
internal enum class ChessColor {
    WHITE, BLACK;

    val opposite: ChessColor get() = if (this == WHITE) BLACK else WHITE
}

/** Piece kinds with their SAN letter ("" for the pawn) and material value in centipawns. */
internal enum class ChessPieceType(val san: String, val value: Int) {
    PAWN("", 100),
    KNIGHT("N", 320),
    BISHOP("B", 330),
    ROOK("R", 500),
    QUEEN("Q", 900),
    KING("K", 0),
}

/** A piece of one side. */
internal enum class ChessPiece(val color: ChessColor, val type: ChessPieceType) {
    WHITE_PAWN(ChessColor.WHITE, ChessPieceType.PAWN),
    WHITE_KNIGHT(ChessColor.WHITE, ChessPieceType.KNIGHT),
    WHITE_BISHOP(ChessColor.WHITE, ChessPieceType.BISHOP),
    WHITE_ROOK(ChessColor.WHITE, ChessPieceType.ROOK),
    WHITE_QUEEN(ChessColor.WHITE, ChessPieceType.QUEEN),
    WHITE_KING(ChessColor.WHITE, ChessPieceType.KING),
    BLACK_PAWN(ChessColor.BLACK, ChessPieceType.PAWN),
    BLACK_KNIGHT(ChessColor.BLACK, ChessPieceType.KNIGHT),
    BLACK_BISHOP(ChessColor.BLACK, ChessPieceType.BISHOP),
    BLACK_ROOK(ChessColor.BLACK, ChessPieceType.ROOK),
    BLACK_QUEEN(ChessColor.BLACK, ChessPieceType.QUEEN),
    BLACK_KING(ChessColor.BLACK, ChessPieceType.KING);

    companion object {
        fun of(color: ChessColor, type: ChessPieceType): ChessPiece =
            entries[color.ordinal * 6 + type.ordinal]
    }
}

/**
 * Squares are indices 0..63: `rank * 8 + file`, a1 = 0, h1 = 7, a8 = 56.
 */
internal object ChessSquare {
    const val COUNT = 64

    fun of(file: Int, rank: Int): Int = rank * 8 + file
    fun file(square: Int): Int = square and 7
    fun rank(square: Int): Int = square shr 3
    fun isLight(square: Int): Boolean = (file(square) + rank(square)) % 2 == 1

    /** "a1".."h8". */
    fun name(square: Int): String = "${'a' + file(square)}${'1' + rank(square)}"

    /** Parses "a1".."h8"; null for anything else. */
    fun parse(text: String): Int? {
        if (text.length != 2) return null
        val file = text[0].lowercaseChar() - 'a'
        val rank = text[1] - '1'
        return if (file in 0..7 && rank in 0..7) of(file, rank) else null
    }
}

/** A move from one square to another; [promotion] is set only for a pawn reaching the last rank. */
internal data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: ChessPieceType? = null,
) {
    /** Long algebraic form such as "e2e4" or "e7e8q", for logs and tests. */
    override fun toString(): String =
        ChessSquare.name(from) + ChessSquare.name(to) + (promotion?.san?.lowercase() ?: "")
}

/** How a finished game ended. */
internal sealed interface ChessOutcome {
    data class Checkmate(val winner: ChessColor) : ChessOutcome
    data object Stalemate : ChessOutcome
    data object ThreefoldRepetition : ChessOutcome
    data object FiftyMoveRule : ChessOutcome
    data object InsufficientMaterial : ChessOutcome

    val isDraw: Boolean get() = this !is Checkmate
}
