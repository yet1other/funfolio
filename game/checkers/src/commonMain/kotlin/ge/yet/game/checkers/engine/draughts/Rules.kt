// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/Rules.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


import kotlin.math.abs
import kotlin.math.max

/**
 * Rule sets for 8 × 8 draughts. Shared by both variants: White starts, play on the dark squares
 * (a1 is dark), men step one square forward and capture forwards and backwards, capturing is
 * compulsory and a capture sequence must be completed, kings fly along diagonals and may land on
 * any free square behind the captured piece, and captured pieces are removed only after the whole
 * sequence (Turkish strike: a piece cannot be jumped twice and still blocks the path).
 *
 * - [BRAZILIAN] (also [POLISH]): the sequence capturing the most pieces is
 *   compulsory (kings count like men); a man that only passes the last row during a capture
 *   stays a man.
 * - [RUSSIAN]: any capture sequence may be chosen; a man reaching the last row during a
 *   capture becomes a king at once and continues capturing as a king.
 *
 * Draw rules here are a simplification of the federations' rules: threefold repetition, or
 * [kingMovesDrawLimit] moves by each side with only kings moving and nothing captured.
 */
internal enum class Rules(
    private val maximumCapture: Boolean,
    private val promoteDuringCapture: Boolean,
    private val kingMovesDrawLimit: Int,
) {
    /** Brazilian draughts = Polish draughts on 8 × 8: international rules on the small board. */
    BRAZILIAN(true, false, 25),

    /** Russian draughts (shashki). */
    RUSSIAN(false, true, 15);

    /** True when only the sequences capturing the most pieces are legal. */
    fun maximumCapture(): Boolean {
        return maximumCapture
    }

    /** True when a man reaching the last row in the middle of a capture is crowned at once. */
    fun promoteDuringCapture(): Boolean {
        return promoteDuringCapture
    }

    /** Moves per side with only kings moving and no capture after which the game is drawn. */
    fun kingMovesDrawLimit(): Int {
        return kingMovesDrawLimit
    }

    // ---- move generation ----

    /** Every legal move for the side to move. If any capture exists, only captures are returned. */
    fun legalMoves(p: Position): List<Move> {
        val caps = captures(p.board.copyOf(), p.side.sign())
        return if (caps.isEmpty()) steps(p.board, p.side.sign()) else caps
    }

    /** True when the side to move has no legal move (and so has lost). */
    fun hasNoMoves(p: Position): Boolean {
        return legalMoves(p).isEmpty()
    }

    fun isLegal(p: Position, m: Move): Boolean {
        return legalMoves(p).contains(m)
    }

    /** Capture sequences for `color`; the board is modified temporarily and restored. */
    private fun captures(b: IntArray, color: Int): List<Move> {
        val all: MutableList<Move> = ArrayList()
        val path = IntArray(16)
        val caps = IntArray(12)
        for (sq in 0 until 64) {
            val v = b[sq]
            if (v * color <= 0) continue
            b[sq] = 0
            path[0] = sq
            val king = abs(v) == 2
            jump(b, sq, king, !king, false, color, path, 1, caps, 0, all)
            b[sq] = v
        }
        if (all.isEmpty()) return all
        var best = 0
        for (m in all) best = max(best, m.captureCount())
        val unique = LinkedHashSet<Move>()
        for (m in all) if (!maximumCapture || m.captureCount() == best) unique.add(m)
        return ArrayList(unique)
    }

    /**
     * Extends a capture sequence. A sequence ends only when no further capture is possible; when a
     * king has a choice of landing squares and some of them allow the capture to continue, it must
     * land on one of those.
     */
    private fun jump(
        b: IntArray, at: Int, king: Boolean, wasMan: Boolean, crowned: Boolean, color: Int,
        path: IntArray, depth: Int, caps: IntArray, n: Int, out: MutableList<Move>,
    ) {
        var extended = false
        val promotionRow = if (color > 0) 7 else 0
        val lands = IntArray(7)
        val continues = BooleanArray(7)
        for (d in DIRS) {
            val over = victim(b, at, king, color, d, caps, n)
            if (over < 0) continue
            caps[n] = over
            var count = 0
            var anyContinues = false
            var land = Square.step(over, d[0], d[1])
            while (land >= 0 && b[land] == 0) {
                val k = king || (promoteDuringCapture && Square.row(land) == promotionRow)
                lands[count] = land
                continues[count] = canCapture(b, land, k, color, caps, n + 1)
                anyContinues = anyContinues or continues[count]
                count++
                if (!king) break
                land = Square.step(land, d[0], d[1])
            }
            for (i in 0 until count) {
                if (anyContinues && !continues[i]) continue
                val landing = lands[i]
                val nowKing = king || (promoteDuringCapture && Square.row(landing) == promotionRow)
                path[depth] = landing
                caps[n] = over
                extended = true
                jump(b, landing, nowKing, wasMan, crowned || (nowKing && !king), color, path, depth + 1, caps, n + 1, out)
            }
        }
        if (!extended && n > 0) {
            val promotes = wasMan && (crowned || Square.row(at) == promotionRow)
            out.add(Move(path.copyOf(depth), caps.copyOf(n), promotes))
        }
    }

    // ---- reading moves ----

    /**
     * Finds the legal move written as text. Accepts algebraic (`c3-d4`, `c3:e5:g7`,
     * `c3xe5`) and numeric (`10-14`, `10x19x28`) notation. A capture may be given
     * by its start and end square only (`c3:g7`) when that is unambiguous.
     *
     * @throws IllegalArgumentException when the text is not a legal move or is ambiguous
     */
    fun parseMove(p: Position, text: String): Move {
        // Java's String.split drops trailing empty strings; keep that behaviour.
        val tokens = text.trim { it <= ' ' }.split(SEPARATORS).dropLastWhile { it.isEmpty() }
        val squares = IntArray(tokens.size)
        for (i in tokens.indices) {
            squares[i] = Square.tryParse(tokens[i])
            if (squares[i] < 0) throw IllegalArgumentException("not a move: $text")
        }
        if (squares.size < 2) throw IllegalArgumentException("not a move: $text")
        val legal = legalMoves(p)
        for (m in legal) if (m.path().contentEquals(squares)) return m
        var found: Move? = null
        for (m in legal) {
            if (m.from() != squares[0] || m.to() != squares[squares.size - 1] || !contains(m.path(), squares)) continue
            if (found != null && found != m) throw IllegalArgumentException("ambiguous move $text: $found or $m")
            found = m
        }
        if (found == null) throw IllegalArgumentException("illegal move " + text + " in " + p.toFen())
        return found
    }

    companion object {
        /** Polish 8 × 8 draughts ("warcaby") use exactly the Brazilian rules. */
        val POLISH: Rules get() = BRAZILIAN

        private val DIRS = arrayOf(intArrayOf(1, -1), intArrayOf(1, 1), intArrayOf(-1, -1), intArrayOf(-1, 1))
        private val SEPARATORS = Regex("[-:xX]")

        private fun steps(b: IntArray, color: Int): List<Move> {
            val out: MutableList<Move> = ArrayList()
            for (sq in 0 until 64) {
                val v = b[sq]
                if (v * color <= 0) continue
                val man = abs(v) == 1
                val promotionRow = if (color > 0) 7 else 0
                for (d in DIRS) {
                    if (man && d[0] != color) continue
                    var to = Square.step(sq, d[0], d[1])
                    while (to >= 0 && b[to] == 0) {
                        out.add(Move(intArrayOf(sq, to), NONE, man && Square.row(to) == promotionRow))
                        if (man) break
                        to = Square.step(to, d[0], d[1])
                    }
                }
            }
            return out
        }

        private val NONE = IntArray(0)

        private fun taken(caps: IntArray, n: Int, sq: Int): Boolean {
            for (i in 0 until n) if (caps[i] == sq) return true
            return false
        }

        /** Square of an enemy piece this piece can capture in direction d, or -1. */
        private fun victim(b: IntArray, at: Int, king: Boolean, color: Int, d: IntArray, caps: IntArray, n: Int): Int {
            var over = Square.step(at, d[0], d[1])
            if (king) while (over >= 0 && b[over] == 0) over = Square.step(over, d[0], d[1])
            if (over < 0 || b[over] * color >= 0 || taken(caps, n, over)) return -1
            val land = Square.step(over, d[0], d[1])
            return if (land >= 0 && b[land] == 0) over else -1
        }

        private fun canCapture(b: IntArray, at: Int, king: Boolean, color: Int, caps: IntArray, n: Int): Boolean {
            for (d in DIRS) if (victim(b, at, king, color, d, caps, n) >= 0) return true
            return false
        }

        /** True when `part` is a subsequence of `path`. */
        private fun contains(path: IntArray, part: IntArray): Boolean {
            var j = 0
            var i = 0
            while (i < path.size && j < part.size) {
                if (path[i] == part[j]) j++
                i++
            }
            return j == part.size
        }
    }
}
