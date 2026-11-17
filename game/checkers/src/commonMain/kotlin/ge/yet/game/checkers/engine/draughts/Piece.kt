// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/Piece.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


import kotlin.math.abs

/** A piece on the board: a man or a king of either colour. */
internal enum class Piece(private val color: Color, private val king: Boolean) {
    WHITE_MAN(Color.WHITE, false), WHITE_KING(Color.WHITE, true),
    BLACK_MAN(Color.BLACK, false), BLACK_KING(Color.BLACK, true);

    fun color(): Color {
        return color
    }

    fun isKing(): Boolean {
        return king
    }

    /** Internal code: +1 man, +2 king for White; negative for Black. */
    internal fun code(): Int {
        return color.sign() * (if (king) 2 else 1)
    }

    companion object {
        fun of(color: Color, king: Boolean): Piece {
            if (color == Color.WHITE) return if (king) WHITE_KING else WHITE_MAN
            return if (king) BLACK_KING else BLACK_MAN
        }

        internal fun ofCode(code: Int): Piece? {
            if (code == 0) return null
            return of(Color.ofSign(code), abs(code) == 2)
        }
    }
}
