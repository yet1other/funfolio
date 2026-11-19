package ge.yet.game.dominoes.domain.model

/** The two open ends of the line of play. */
internal enum class LineEnd { LEFT, RIGHT }

/** How a tile lies on the table. A double lies crosswise and is still one end (no spinner). */
internal enum class TileOrientation { HORIZONTAL, CROSSWISE }

/**
 * Where a seat sits at the table, seen from the player. Seat 0 is always [YOU]; the others
 * follow clockwise: 2 players you and Top; 3 players you, Left, Right; 4 players you, Left, Top, Right.
 */
internal enum class SeatPosition {
    YOU, LEFT, TOP, RIGHT;

    companion object {
        fun of(playerCount: Int): List<SeatPosition> = when (playerCount) {
            2 -> listOf(YOU, TOP)
            3 -> listOf(YOU, LEFT, RIGHT)
            4 -> listOf(YOU, LEFT, TOP, RIGHT)
            else -> throw IllegalArgumentException("players $playerCount")
        }
    }
}

/**
 * One tile on the table. [end] is the end it went to (null for the lead); [outer] is the pip
 * value it left open there. The domain gives only the order and the end; lanes, turns and
 * tile size are the UI's layout.
 */
internal data class Placement(val tile: Tile, val seat: Int, val end: LineEnd?, val outer: Int) {
    init {
        require(tile.has(outer)) { "$tile cannot leave $outer open" }
    }

    /** The half that touches the line (the lead has no touching half: its low half by convention). */
    val inner: Int get() = if (end == null) tile.low else tile.other(outer)

    val orientation: TileOrientation get() = if (tile.isDouble) TileOrientation.CROSSWISE else TileOrientation.HORIZONTAL

    /** The pip value of the half on the left as the line is read left to right. */
    val leftPips: Int get() = when (end) {
        null -> tile.low
        LineEnd.LEFT -> outer
        LineEnd.RIGHT -> inner
    }

    /** The pip value of the half on the right as the line is read left to right. */
    val rightPips: Int get() = when (end) {
        null -> tile.high
        LineEnd.LEFT -> inner
        LineEnd.RIGHT -> outer
    }
}

/**
 * The line of play: [placements] in the order they were played and the two open ends.
 * Build it only through [EMPTY] and [place], which check the match.
 */
internal class LineOfPlay private constructor(
    val placements: List<Placement>,
    val leftEnd: Int?,
    val rightEnd: Int?,
) {
    val isEmpty: Boolean get() = placements.isEmpty()
    val size: Int get() = placements.size
    val last: Placement? get() = placements.lastOrNull()
    val lead: Placement? get() = placements.firstOrNull()

    /** The open pip value at [end], or null on an empty line. */
    fun end(end: LineEnd): Int? = if (end == LineEnd.LEFT) leftEnd else rightEnd

    /** The placements read from the left end to the right end. */
    fun ordered(): List<Placement> =
        placements.filter { it.end == LineEnd.LEFT }.asReversed() + placements.filter { it.end != LineEnd.LEFT }

    fun contains(tile: Tile): Boolean = placements.any { it.tile == tile }

    /** True when [tile] can go at [end]: any end on an empty line, otherwise a half matching that end. */
    fun accepts(tile: Tile, end: LineEnd): Boolean {
        if (isEmpty) return true
        return tile.has(end(end)!!)
    }

    /** The line with [tile] played by [seat] at [end]; throws if it does not match. */
    fun place(tile: Tile, seat: Int, end: LineEnd): LineOfPlay {
        require(!contains(tile)) { "$tile is already on the table" }
        if (isEmpty) {
            return LineOfPlay(listOf(Placement(tile, seat, null, tile.high)), tile.low, tile.high)
        }
        val open = end(end)!!
        require(tile.has(open)) { "$tile does not match $open at $end" }
        val outer = tile.other(open)
        val placement = Placement(tile, seat, end, outer)
        return when (end) {
            LineEnd.LEFT -> LineOfPlay(placements + placement, outer, rightEnd)
            LineEnd.RIGHT -> LineOfPlay(placements + placement, leftEnd, outer)
        }
    }

    override fun equals(other: Any?): Boolean = other is LineOfPlay && other.placements == placements
    override fun hashCode(): Int = placements.hashCode()
    override fun toString(): String = ordered().joinToString(" ") { "[${it.leftPips}|${it.rightPips}]" }

    companion object {
        val EMPTY: LineOfPlay = LineOfPlay(emptyList(), null, null)
    }
}

/** A seat's turn action. */
internal sealed interface DominoesMove {
    /** Plays [tile] at [end]; on an empty line either end means the lead. */
    data class Play(val tile: Tile, val end: LineEnd) : DominoesMove

    /** Draws one tile from the boneyard (only when the seat cannot play). */
    data object Draw : DominoesMove

    /** Passes (only when the seat cannot play and the boneyard is empty). */
    data object Pass : DominoesMove
}

internal enum class RoundEndKind { DOMINO, BLOCK }

/**
 * How a round ended. [winner] is null after a tied block (no score). [pipsLeft] is each
 * seat's pip total at the end, in seat order.
 */
internal data class RoundResult(
    val kind: RoundEndKind,
    val winner: Int?,
    val points: Int,
    val pipsLeft: List<Int>,
)

/**
 * One round: each seat's [hands], the [boneyard] in draw order (the first tile is drawn next),
 * the [line], the seat [toAct], and what the table knows about each seat ([voids]: the suits a
 * seat showed it could not play, kept until it next draws an unseen tile). A seat that draws a
 * playable tile holds it, against its voids, only until it plays it on the same turn.
 */
internal data class DominoesRound(
    val number: Int,
    val leader: Int,
    val hands: List<List<Tile>>,
    val boneyard: List<Tile>,
    val line: LineOfPlay,
    val toAct: Int,
    val voids: List<Set<Int>>,
    /** Passes since the last play or draw. */
    val passesInRow: Int = 0,
    /** Round 1: the tile the leader must lead (the highest double, else the highest tile). */
    val requiredLead: Tile? = null,
    val result: RoundResult? = null,
) {
    val playerCount: Int get() = hands.size
    val isOver: Boolean get() = result != null
    fun handCounts(): List<Int> = hands.map { it.size }
    fun nextSeat(seat: Int): Int = (seat + 1) % playerCount
}

/** The match winner and the final scores. */
internal data class MatchResult(val winner: Int, val scores: List<Int>)

/**
 * A match to [target]: the running [scores], the current [round] and the seeded shuffle's
 * state ([rngState]) that deals every later round.
 */
internal data class DominoesMatch(
    val playerCount: Int,
    val scores: List<Int>,
    val round: DominoesRound,
    val rngState: Long,
    val target: Int,
    val result: MatchResult? = null,
) {
    val isOver: Boolean get() = result != null
}
