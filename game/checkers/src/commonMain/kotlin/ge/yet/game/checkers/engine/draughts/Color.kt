// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/Color.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


/** The two sides. White starts and moves up the board (towards rank 8). */
internal enum class Color {
    WHITE, BLACK;

    /** The other side. */
    fun opposite(): Color {
        return if (this == WHITE) BLACK else WHITE
    }

    /** +1 for White, -1 for Black; used in the internal board encoding. */
    internal fun sign(): Int {
        return if (this == WHITE) 1 else -1
    }

    /** Row (0 = rank 1) where this side's men are promoted. */
    internal fun promotionRow(): Int {
        return if (this == WHITE) 7 else 0
    }

    companion object {
        internal fun ofSign(sign: Int): Color {
            return if (sign > 0) WHITE else BLACK
        }
    }
}
