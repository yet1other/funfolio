package ge.yet.game.checkers.domain.rules

/** The two sides. White moves first (Russian rules). */
internal enum class CheckersColor {
    WHITE, BLACK;

    val opposite: CheckersColor get() = if (this == WHITE) BLACK else WHITE
}

/** A man or a king of one side. */
internal enum class CheckersPiece(val color: CheckersColor, val king: Boolean) {
    WHITE_MAN(CheckersColor.WHITE, false),
    WHITE_KING(CheckersColor.WHITE, true),
    BLACK_MAN(CheckersColor.BLACK, false),
    BLACK_KING(CheckersColor.BLACK, true),
}

/** Squares are 0..63, `row * 8 + column`, a1 = 0; only dark squares ((row + column) even) are used. */
internal object CheckersSquare {
    fun row(square: Int): Int = square shr 3
    fun column(square: Int): Int = square and 7
    fun of(column: Int, row: Int): Int = row * 8 + column
    fun isDark(square: Int): Boolean = square in 0..63 && (row(square) + column(square)) % 2 == 0
    fun name(square: Int): String = "${'a' + column(square)}${'1' + row(square)}"
    fun parse(text: String): Int? {
        if (text.length != 2) return null
        val c = text[0].lowercaseChar() - 'a'
        val r = text[1] - '1'
        return if (c in 0..7 && r in 0..7) of(c, r) else null
    }
}

/**
 * A legal move: [path] lists every square the piece stands on (start, each landing, end),
 * [captured] the jumped pieces in jump order. [notation] is algebraic: `c3-d4` or `c3:e5:g7`.
 */
internal data class CheckersMove(
    val path: List<Int>,
    val captured: List<Int>,
    val promotes: Boolean,
    val notation: String,
) {
    val from: Int get() = path.first()
    val to: Int get() = path.last()
    val isCapture: Boolean get() = captured.isNotEmpty()
    override fun toString(): String = notation
}

/** How a finished game ended. */
internal sealed interface CheckersOutcome {
    /** The loser, to move, has no pieces ([noPieces]) or no legal move. */
    data class Win(val winner: CheckersColor, val noPieces: Boolean) : CheckersOutcome

    /** Threefold repetition, or 15 moves each with only kings moving and nothing captured. */
    data class Draw(val repetition: Boolean) : CheckersOutcome
}
