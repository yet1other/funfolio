package ge.yet.game.backgammon.domain.model

/** The two sides. White moves 24 → 1 and bears off below point 1; Black uses the mirror numbering. */
internal enum class BackgammonSide {
    WHITE,
    BLACK,
    ;

    val opponent: BackgammonSide get() = if (this == WHITE) BLACK else WHITE

    /** The absolute point (White's numbering, 1..24) of this side's own point [own] (1..24). */
    fun absolutePoint(own: Int): Int = if (this == WHITE) own else 25 - own

    /** This side's own number (1..24) of the absolute point [absolute] (1..24). */
    fun ownPoint(absolute: Int): Int = if (this == WHITE) absolute else 25 - absolute
}

/**
 * The absolute board: 15 checkers per side over 26 slots each, counted in that
 * side's own numbering. Slot [OFF] (0) is borne off, 1..24 are points, [BAR] (25) is the bar.
 */
internal data class BackgammonBoard(
    val white: List<Int>,
    val black: List<Int>,
) {
    init {
        require(white.size == SLOTS && black.size == SLOTS) { "A board has $SLOTS slots per side" }
        require(white.all { it >= 0 } && black.all { it >= 0 }) { "Slot counts are never negative" }
        require(white.sum() == CHECKERS && black.sum() == CHECKERS) { "Each side has $CHECKERS checkers" }
        for (own in 1..24) {
            require(white[own] == 0 || black[25 - own] == 0) { "Point $own holds both sides" }
        }
    }

    fun slots(side: BackgammonSide): List<Int> = if (side == BackgammonSide.WHITE) white else black

    fun bar(side: BackgammonSide): Int = slots(side)[BAR]
    fun off(side: BackgammonSide): Int = slots(side)[OFF]

    /** The checkers on the absolute point [absolute] (1..24): the owner and the count, or null when empty. */
    fun at(absolute: Int): Pair<BackgammonSide, Int>? {
        require(absolute in 1..24)
        val white = white[absolute]
        if (white > 0) return BackgammonSide.WHITE to white
        val black = black[25 - absolute]
        if (black > 0) return BackgammonSide.BLACK to black
        return null
    }

    companion object {
        const val SLOTS = 26
        const val OFF = 0
        const val BAR = 25
        const val CHECKERS = 15

        /** 2 on 24, 5 on 13, 3 on 8 and 5 on 6 for each side, in its own numbering. */
        val STARTING: BackgammonBoard = run {
            val side = List(SLOTS) { slot ->
                when (slot) {
                    24 -> 2
                    13 -> 5
                    8 -> 3
                    6 -> 5
                    else -> 0
                }
            }
            BackgammonBoard(side, side)
        }
    }
}

/** A roll of two dice; a double plays four times. */
internal data class BackgammonDice(val first: Int, val second: Int) {
    init {
        require(first in 1..6 && second in 1..6) { "A die shows 1..6" }
    }

    val isDouble: Boolean get() = first == second

    /** The die values this roll may play: four for a double, otherwise both. */
    val values: List<Int> get() = if (isDouble) List(4) { first } else listOf(first, second)
}

/**
 * One checker moved by one die, in the mover's own numbering: [from] is 25 for
 * the bar, [to] is 0 for borne off. [hit] is true when it sent a blot to the bar.
 */
internal data class CheckerMove(
    val side: BackgammonSide,
    val from: Int,
    val to: Int,
    val die: Int,
    val hit: Boolean,
) {
    val fromBar: Boolean get() = from == BackgammonBoard.BAR
    val bearsOff: Boolean get() = to == BackgammonBoard.OFF

    /** The absolute point it left, null from the bar. */
    val fromPoint: Int? get() = if (fromBar) null else side.absolutePoint(from)

    /** The absolute point it landed on, null when borne off. */
    val toPoint: Int? get() = if (bearsOff) null else side.absolutePoint(to)
}

/** A whole turn's checker moves, in the order they are played, and the board it leads to. */
internal data class BackgammonPlay(
    val moves: List<CheckerMove>,
    val result: BackgammonBoard,
)

internal enum class BackgammonWinKind(val points: Int) {
    SINGLE(1),
    GAMMON(2),
    BACKGAMMON(3),
}

/** The end of a game: who won, how, and the points it is worth. */
internal data class BackgammonResult(
    val winner: BackgammonSide,
    val kind: BackgammonWinKind,
    val resigned: Boolean = false,
) {
    val points: Int get() = kind.points
}
