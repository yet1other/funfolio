// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/Square.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


/**
 * Square helpers. A square is an index 0..63: `index = row * 8 + column`, row 0 is rank 1
 * (White's side), column 0 is file a. Only dark squares are used; a1 is dark.
 *
 * Square numbers 1..32 follow the PDN numbering for Russian and Brazilian draughts used by
 * pydraughts: 1 = a1, 2 = c1, 3 = e1, 4 = g1, 5 = b2, ..., 32 = h8.
 */
internal object Square {
    fun row(square: Int): Int {
        return square shr 3
    }

    fun column(square: Int): Int {
        return square and 7
    }

    fun of(column: Int, row: Int): Int {
        if (column < 0 || column > 7 || row < 0 || row > 7) throw IllegalArgumentException("off board: $column,$row")
        return row * 8 + column
    }

    fun isValid(square: Int): Boolean {
        return square >= 0 && square < 64
    }

    fun isDark(square: Int): Boolean {
        return isValid(square) && (row(square) + column(square)) % 2 == 0
    }

    /** "a1".."h8". */
    fun name(square: Int): String {
        if (!isValid(square)) throw IllegalArgumentException("no such square: $square")
        return "" + ('a' + column(square)) + ('1' + row(square))
    }

    /** Parses "a1".."h8" or a square number "1".."32". Throws on anything else. */
    fun parse(text: String): Int {
        val sq = tryParse(text)
        if (sq < 0) throw IllegalArgumentException("not a square: $text")
        return sq
    }

    internal fun tryParse(text: String?): Int {
        var text = text ?: return -1
        text = text.trim { it <= ' ' }
        if (text.isEmpty()) return -1
        if (text[0].isDigit()) {
            try {
                val n = text.toInt()
                return if (n >= 1 && n <= 32) fromNumber(n) else -1
            } catch (e: NumberFormatException) {
                return -1
            }
        }
        if (text.length != 2) return -1
        val c = text[0].lowercaseChar() - 'a'
        val r = text[1] - '1'
        return if (c < 0 || c > 7 || r < 0 || r > 7) -1 else r * 8 + c
    }

    /** Square number 1..32 of a dark square. */
    fun number(square: Int): Int {
        if (!isDark(square)) throw IllegalArgumentException("not a dark square: $square")
        return row(square) * 4 + column(square) / 2 + 1
    }

    /** Square index of the dark square numbered 1..32. */
    fun fromNumber(number: Int): Int {
        if (number < 1 || number > 32) throw IllegalArgumentException("square number out of range: $number")
        val row = (number - 1) / 4
        val column = (number - 1) % 4 * 2 + (row and 1)
        return row * 8 + column
    }

    /** One diagonal step away, or -1 off the board. */
    internal fun step(square: Int, dRow: Int, dColumn: Int): Int {
        val r = row(square) + dRow
        val c = column(square) + dColumn
        return if (r < 0 || r > 7 || c < 0 || c > 7) -1 else r * 8 + c
    }
}
