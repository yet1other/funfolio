// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/Move.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


/**
 * A legal move produced by [Rules.legalMoves]: the path of the moving piece and the
 * pieces it captures. Two moves are equal when they start and end on the same squares, capture the
 * same set of pieces and agree on promotion; such moves lead to the same position.
 */
internal class Move internal constructor(
    private val path: IntArray,
    private val captured: IntArray,
    private val promotes: Boolean,
) {
    fun from(): Int {
        return path[0]
    }

    fun to(): Int {
        return path[path.size - 1]
    }

    /** Every square the piece stands on: start, each landing square of a capture, end. */
    fun path(): IntArray {
        return path.copyOf()
    }

    /** Squares of the captured pieces, in the order they were jumped. */
    fun captured(): IntArray {
        return captured.copyOf()
    }

    fun isCapture(): Boolean {
        return captured.size > 0
    }

    fun captureCount(): Int {
        return captured.size
    }

    /** True when the moving man becomes a king. */
    fun promotes(): Boolean {
        return promotes
    }

    /** Algebraic notation: "c3-d4" for a step, "c3:e5:g7" for a capture (every landing square). */
    override fun toString(): String {
        return join(false)
    }

    /** Numeric notation (1 = a1 ... 32 = h8): "10-14" for a step, "10x19x28" for a capture. */
    fun toNumeric(): String {
        return join(true)
    }

    private fun join(numeric: Boolean): String {
        val s = StringBuilder()
        for (i in path.indices) {
            if (i > 0) s.append(if (isCapture()) (if (numeric) 'x' else ':') else '-')
            s.append(if (numeric) Square.number(path[i]).toString() else Square.name(path[i]))
        }
        return s.toString()
    }

    private fun sortedCaptures(): IntArray {
        val c = captured.copyOf()
        c.sort()
        return c
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Move) return false
        val m = other
        return from() == m.from() && to() == m.to() && promotes == m.promotes &&
            sortedCaptures().contentEquals(m.sortedCaptures())
    }

    override fun hashCode(): Int {
        return ((from() * 64 + to()) * 31 + sortedCaptures().contentHashCode()) * 2 + (if (promotes) 1 else 0)
    }
}
