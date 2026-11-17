// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/Position.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


import kotlin.math.abs

/**
 * An immutable board position: pieces, side to move and the number of consecutive quiet plies
 * (king moves without a capture), which the draw rule needs.
 *
 * Two text formats are read and written:
 * - FEN as used by pydraughts and lidraughts: `W:Wa1,Kc3:Bb6` (side, White pieces,
 *   Black pieces, K marks a king). Square numbers (`W:W1,2,K10:B21-24`) are accepted too.
 * - Short notation: `w:a1,Kc3:b6`.
 *
 * A man standing on its promotion row is read as a king.
 *
 * [equals] compares pieces and side to move only, not the quiet-ply counter.
 */
internal class Position internal constructor(
    internal val board: IntArray,
    internal val side: Color,
    internal val quietPlies: Int,
) {
    /** FEN with algebraic squares, e.g. `W:Wa1,c1:Bb6`; squares in index order (a1, c1, ..., h8). */
    fun toFen(): String {
        return (if (side == Color.WHITE) "W" else "B") + ":W" + list(1, false) + ":B" + list(-1, false)
    }

    /** FEN with square numbers, e.g. `W:W1,2,K10:B21`. */
    fun toNumericFen(): String {
        return (if (side == Color.WHITE) "W" else "B") + ":W" + list(1, true) + ":B" + list(-1, true)
    }

    /** Short notation, e.g. `w:a1,Kc3:b6`. */
    fun toShort(): String {
        return (if (side == Color.WHITE) "w" else "b") + ":" + list(1, false) + ":" + list(-1, false)
    }

    private fun list(sign: Int, numeric: Boolean): String {
        val s = StringBuilder()
        for (i in 0 until 64) {
            if (board[i] * sign <= 0) continue
            if (s.length > 0) s.append(',')
            if (abs(board[i]) == 2) s.append('K')
            s.append(if (numeric) Square.number(i).toString() else Square.name(i))
        }
        return s.toString()
    }

    fun sideToMove(): Color {
        return side
    }

    /** Consecutive plies in which only kings moved and nothing was captured. */
    fun quietPlies(): Int {
        return quietPlies
    }

    /** The same pieces and side to move with a different quiet-ply counter (for restoring saved games). */
    fun withQuietPlies(plies: Int): Position {
        if (plies < 0) throw IllegalArgumentException("negative quiet plies")
        return Position(board, side, plies)
    }

    /** The piece on a square, or null when it is empty. */
    fun pieceAt(square: Int): Piece? {
        return Piece.ofCode(board[square])
    }

    fun pieceAt(square: String): Piece? {
        return pieceAt(Square.parse(square))
    }

    /** Number of pieces (men and kings) of one colour. */
    fun count(color: Color): Int {
        var n = 0
        for (v in board) if (v * color.sign() > 0) n++
        return n
    }

    fun count(piece: Piece): Int {
        var n = 0
        val code = piece.code()
        for (v in board) if (v == code) n++
        return n
    }

    /** Squares holding a piece of the given colour, in index order. */
    fun squares(color: Color): List<Int> {
        val out: MutableList<Int> = ArrayList()
        for (i in 0 until 64) if (board[i] * color.sign() > 0) out.add(i)
        return out
    }

    /**
     * Plays a move returned by [Rules.legalMoves] for this position and returns the
     * new position. The move is not re-validated; use [Rules.isLegal] or [Game] for that.
     */
    fun play(m: Move): Position {
        val b = board.copyOf()
        val v = b[m.from()]
        if (v * side.sign() <= 0) throw IllegalArgumentException("no piece of the side to move on " + Square.name(m.from()))
        val man = abs(v) == 1
        b[m.from()] = 0
        for (c in m.captured()) b[c] = 0
        b[m.to()] = if (man && m.promotes()) v * 2 else v
        val quiet = if (man || m.isCapture()) 0 else quietPlies + 1
        return Position(b, side.opposite(), quiet)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Position) return false
        val p = other
        return side == p.side && board.contentEquals(p.board)
    }

    override fun hashCode(): Int {
        return board.contentHashCode() * 2 + side.ordinal
    }

    override fun toString(): String {
        return toFen()
    }

    /** Diagram with White at the bottom: w/b men, W/B kings, '.' dark empty square. */
    fun toDiagram(): String {
        val s = StringBuilder()
        for (r in 7 downTo 0) {
            s.append(r + 1).append(' ')
            for (c in 0 until 8) {
                val sq = r * 8 + c
                val v = board[sq]
                val ch = if (!Square.isDark(sq)) ' ' else if (v == 0) '.' else if (v == 1) 'w' else if (v == 2) 'W' else if (v == -1) 'b' else 'B'
                s.append(ch).append(if (c < 7) " " else "")
            }
            s.append('\n')
        }
        return s.append("  a b c d e f g h\n").toString()
    }

    /** Builds a position piece by piece. */
    class Builder {
        private val board = IntArray(64)
        private var side = Color.WHITE
        private var quiet = 0

        fun sideToMove(color: Color): Builder {
            side = color
            return this
        }

        fun quietPlies(plies: Int): Builder {
            quiet = plies
            return this
        }

        fun put(square: String, piece: Piece): Builder {
            return put(Square.parse(square), piece, square)
        }

        fun put(square: Int, piece: Piece): Builder {
            return put(square, piece, square.toString())
        }

        internal fun put(square: Int, piece: Piece, source: String): Builder {
            if (!Square.isDark(square)) throw bad(source, if (Square.isValid(square)) Square.name(square) + " is a light square" else "off board")
            if (board[square] != 0) throw bad(source, Square.name(square) + " is occupied twice")
            val king = piece.isKing() || Square.row(square) == piece.color().promotionRow()
            board[square] = Piece.of(piece.color(), king).code()
            return this
        }

        fun build(): Position {
            return Position(board.copyOf(), side, quiet)
        }
    }

    companion object {
        /** The standard starting position in short notation. */
        const val START = "w:a1,c1,e1,g1,b2,d2,f2,h2,a3,c3,e3,g3:b6,d6,f6,h6,a7,c7,e7,g7,b8,d8,f8,h8"

        fun start(): Position {
            return fromShort(START)
        }

        /** An empty board with the given pieces placed; see [Builder]. */
        fun builder(): Builder {
            return Builder()
        }

        /** Reads either FEN (`W:Wa1:Bb6`) or short notation (`w:a1:b6`). */
        fun parse(text: String): Position {
            val t = text.trim { it <= ' ' }
            if (t.startsWith("W") || t.startsWith("B")) return fromFen(t)
            return fromShort(t)
        }

        /** Reads pydraughts/lidraughts FEN, e.g. `W:Wa1,c1,Kd4:Bb6,d8`. Unknown extra fields are ignored. */
        fun fromFen(fen: String): Position {
            val part = fen.trim { it <= ' ' }.split(":")
            if (part.size < 1 || !(part[0] == "W" || part[0] == "B")) throw bad(fen, "side must be W or B")
            val b = Builder().sideToMove(if (part[0] == "W") Color.WHITE else Color.BLACK)
            for (i in 1 until part.size) {
                val field = part[i].trim { it <= ' ' }
                if (field.isEmpty()) continue
                val tag = field[0]
                if (tag != 'W' && tag != 'B') continue
                addAll(b, if (tag == 'W') Color.WHITE else Color.BLACK, field.substring(1), fen)
            }
            return b.build()
        }

        /** Reads short notation, e.g. `w:a1,Kd4:b6,d8`. */
        fun fromShort(text: String): Position {
            val part = text.trim { it <= ' ' }.split(":")
            if (part.size != 3 || !(part[0] == "w" || part[0] == "b")) throw bad(text, "expected side:white:black")
            val b = Builder().sideToMove(if (part[0] == "w") Color.WHITE else Color.BLACK)
            addAll(b, Color.WHITE, part[1], text)
            addAll(b, Color.BLACK, part[2], text)
            return b.build()
        }

        private fun addAll(b: Builder, color: Color, list: String, source: String) {
            for (token in javaSplit(list, ',')) {
                var t = token.trim { it <= ' ' }
                if (t.isEmpty()) continue
                val king = t.startsWith("K")
                if (king) t = t.substring(1)
                val dash = t.indexOf('-')
                if (dash > 0 && t[0].isDigit()) {
                    val from: Int
                    val to: Int
                    try {
                        from = t.substring(0, dash).toInt()
                        to = t.substring(dash + 1).toInt()
                    } catch (e: NumberFormatException) {
                        throw bad(source, "bad range $token")
                    }
                    if (from < 1 || to > 32 || from > to) throw bad(source, "bad range $token")
                    for (n in from..to) b.put(Square.fromNumber(n), Piece.of(color, king), source)
                } else {
                    val sq = Square.tryParse(t)
                    if (sq < 0) throw bad(source, "bad square $token")
                    b.put(sq, Piece.of(color, king), source)
                }
            }
        }

        private fun bad(text: String, why: String): IllegalArgumentException {
            return IllegalArgumentException("bad position \"$text\": $why")
        }
    }
}

/**
 * `String.split(char)` with Java's semantics (trailing empty strings removed), so the
 * translation reads tokens exactly as the original did.
 */
internal fun javaSplit(text: String, delimiter: Char): List<String> =
    text.split(delimiter).dropLastWhile { it.isEmpty() }
