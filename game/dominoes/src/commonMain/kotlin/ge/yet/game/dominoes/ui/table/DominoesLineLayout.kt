package ge.yet.game.dominoes.ui.table

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.Placement
import ge.yet.game.dominoes.domain.model.Tile
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

/** One table tile as laid on the mat, in mat-local dp. [first] is the top (upright) or left (lying) half. */
@Immutable
internal data class LaidTile(
    val placement: Placement,
    val rect: Rect,
    val upright: Boolean,
    val first: Int,
    val second: Int,
)

/** An open end: its pip [value] and the 6 dp static dot just past the outer edge of its tile. */
@Immutable
internal data class OpenEnd(val end: LineEnd, val value: Int, val dot: Offset)

/**
 * The line of play laid out on the mat (brief "Line of play"), in mat-local dp:
 * lanes 2 × [half] tall with a 4 dp gap, the lead at the centre of the middle
 * lane, the right end growing right and turning down, the left end growing left
 * and turning up, each turn tile upright inside the 8 dp inner margin.
 */
@Immutable
internal class LineLayout internal constructor(
    val half: Float,
    val tiles: List<LaidTile>,
    val ends: List<OpenEnd>,
    val matWidth: Float,
    val matHeight: Float,
    /** False only when even the smallest step did not hold the line (never for a real 28-tile set on a phone mat). */
    val fits: Boolean,
    private val lanes: Lanes,
    private val leadLane: Int,
    private val branches: Map<LineEnd, Branch>,
) {
    /** The rectangle [tile] would take when played at [end]: the size of its footprint (the legal-end outline). */
    fun slot(end: LineEnd, tile: Tile): Rect {
        if (branches.isEmpty()) return lanes.leadRect(tile.isDouble, leadLane)
        val branch = branches.getValue(end).copy()
        val value = ends.first { it.end == end }.value
        val outer = if (tile.has(value)) tile.other(value) else tile.high
        return branch.place(tile.isDouble, inner = value, outer = outer, lanes = lanes, strict = false)!!.rect
    }

    /** The touch target of [end] for [tile]: its slot grown to at least 44 × 44 dp, centred on it. */
    fun hitArea(end: LineEnd, tile: Tile): Rect = slot(end, tile).atLeast(MIN_TARGET_DP)

    /** The end whose hit area for [tile] contains [point] (mat-local dp), the nearest when two overlap. */
    fun endAt(point: Offset, tile: Tile, ends: Collection<LineEnd>): LineEnd? =
        ends.filter { hitArea(it, tile).contains(point) }.minByOrNull { (hitArea(it, tile).center - point).getDistanceSquared() }

    /**
     * The end a [tile] dropped at [finger] (mat-local dp) goes to, or null when the drop cancels. Everything nearer
     * the mat than the [hand] is the drop area, and the nearest [legal] end takes the tile, so a drop needs no aim.
     * A tile that matches no end goes to the nearest one, where the store refuses it.
     */
    fun dropEnd(finger: Offset, tile: Tile, legal: Collection<LineEnd>, hand: Rect): LineEnd? {
        val mat = Rect(0f, 0f, matWidth, matHeight)
        if (hand.distanceSquared(finger) <= mat.distanceSquared(finger)) return null
        // Half-way between the finger and the tile lifted above it: aiming with either one works.
        val point = mat.nearest(finger - Offset(0f, DRAG_LIFT_DP / 2f))
        return legal.ifEmpty { ends.map { it.end } }
            .minByOrNull { (slot(it, tile).center - point).getDistanceSquared() }
    }

    /** Every rectangle the layout draws: the tiles and the end dots. */
    fun drawnBounds(): List<Rect> = tiles.map { it.rect } + ends.map { Rect(it.dot, END_DOT_DP / 2f) }

    companion object {
        const val MARGIN_DP = 8f
        const val LANE_GAP_DP = 4f
        const val FULL_HALF_DP = 22f
        const val MIN_HALF_DP = 20f
        const val END_DOT_DP = 6f

        /** The dot's centre sits this far past the tile's outer edge (2 dp clear, 6 dp across). */
        const val DOT_OFFSET_DP = 5f
        const val MIN_TARGET_DP = 44f

        /** The dragged tile is drawn this far above the finger, so the finger does not cover it. */
        const val DRAG_LIFT_DP = 40f
    }
}

/** The vertical lanes of one tile size. */
internal data class Lanes(val half: Float, val count: Int, val top: Float, val matWidth: Float, val left: Float, val right: Float) {
    val pitch: Float get() = 2 * half + LineLayout.LANE_GAP_DP

    fun center(lane: Int): Float = top + lane * pitch + half

    fun leadRect(double: Boolean, lane: Int): Rect {
        val cx = matWidth / 2f
        val cy = center(lane)
        return if (double) Rect(cx - half / 2f, cy - half, cx + half / 2f, cy + half) else Rect(cx - half, cy - half / 2f, cx + half, cy + half / 2f)
    }
}

/**
 * One end's growth: its [lane], horizontal [dir] (+1 right, −1 left), the attach edge [x]
 * and [vertical], the way it turns (+1 down for the right end, −1 up for the left end).
 */
internal data class Branch(var lane: Int, var dir: Int, var x: Float, val vertical: Int, var dot: Offset) {
    data class Placed(val rect: Rect, val upright: Boolean, val first: Int, val second: Int)

    /**
     * Places one tile; returns null when [strict] and the turn would leave the lanes. A tile
     * goes on in its lane while it leaves room for an upright turn tile before the margin;
     * otherwise it is the turn tile, upright at the end of the lane, dropping into the next.
     */
    fun place(double: Boolean, inner: Int, outer: Int, lanes: Lanes, strict: Boolean): Placed? {
        val s = lanes.half
        val width = if (double) s else 2 * s
        val c = lanes.center(lane)
        val fitsInLane = if (dir > 0) x + width + s <= lanes.right + EPS else x - width - s >= lanes.left - EPS
        if (fitsInLane) {
            val height = if (double) 2 * s else s
            val left = if (dir > 0) x else x - width
            val rect = Rect(left, c - height / 2f, left + width, c + height / 2f)
            x += dir * width
            dot = Offset(x + dir * LineLayout.DOT_OFFSET_DP, c)
            return if (double) {
                Placed(rect, upright = true, first = inner, second = outer)
            } else {
                Placed(rect, upright = false, first = if (dir > 0) inner else outer, second = if (dir > 0) outer else inner)
            }
        }
        val next = lane + vertical
        if (strict && next !in 0 until lanes.count) return null
        val left = if (dir > 0) x else x - s
        val top = if (vertical > 0) c + TURN_DROP_DP else c - TURN_DROP_DP - 2 * s
        val rect = Rect(left, top, left + s, top + 2 * s)
        lane = next
        dir = -dir
        // The cursor stays on the turn tile's inner side; the next tile grows from there in the new direction.
        val outerCenter = if (vertical > 0) rect.bottom - s / 2f else rect.top + s / 2f
        dot = Offset(x + dir * LineLayout.DOT_OFFSET_DP, outerCenter)
        return Placed(rect, upright = true, first = if (vertical > 0) inner else outer, second = if (vertical > 0) outer else inner)
    }

    companion object {
        /** A turn tile starts 2 dp past the lane's centre line, so it reaches half into the next lane. */
        const val TURN_DROP_DP = 2f
        private const val EPS = 0.01f
    }
}

/** Lays the line of play on a mat of [matWidth] × [matHeight] dp (pure; see [LineLayout]). */
internal object DominoesLineLayout {
    fun layout(line: LineOfPlay, matWidth: Float, matHeight: Float): LineLayout {
        // The brief's one step (44 × 22 → 40 × 20) with the lead in the middle lane …
        for (half in listOf(LineLayout.FULL_HALF_DP, LineLayout.MIN_HALF_DP)) {
            val lanes = lanesOf(half, matWidth, matHeight) ?: continue
            attempt(line, lanes, middle(lanes.count), matWidth, matHeight)?.let { return it }
        }
        // … then, only when that cannot hold the line, other lead lanes and smaller steps,
        // so the line never leaves the mat.
        var half = LineLayout.MIN_HALF_DP
        while (half >= SMALLEST_HALF_DP) {
            val lanes = lanesOf(half, matWidth, matHeight)
            if (lanes != null) {
                val mid = middle(lanes.count)
                for (lane in (0 until lanes.count).sortedBy { abs(it - mid) }) {
                    attempt(line, lanes, lane, matWidth, matHeight)?.let { return it }
                }
            }
            half -= 1f
        }
        val minimum = 2 * LineLayout.MARGIN_DP + 4 * SMALLEST_HALF_DP
        val lanes = lanesOf(SMALLEST_HALF_DP, max(matWidth, minimum), max(matHeight, minimum))!!
        return attempt(line, lanes, middle(lanes.count), matWidth, matHeight, strict = false)!!
    }

    private fun middle(count: Int): Int = (count - 1) / 2

    private fun lanesOf(half: Float, width: Float, height: Float): Lanes? {
        val pitch = 2 * half + LineLayout.LANE_GAP_DP
        val count = floor((height - 2 * LineLayout.MARGIN_DP + LineLayout.LANE_GAP_DP) / pitch).toInt()
        if (count < 1 || width - 2 * LineLayout.MARGIN_DP < 4 * half) return null
        val block = count * pitch - LineLayout.LANE_GAP_DP
        return Lanes(half, count, (height - block) / 2f, width, LineLayout.MARGIN_DP, width - LineLayout.MARGIN_DP)
    }

    private fun attempt(
        line: LineOfPlay,
        lanes: Lanes,
        lead: Int,
        matWidth: Float,
        matHeight: Float,
        strict: Boolean = true,
    ): LineLayout? {
        val s = lanes.half
        val first = line.lead
            ?: return LineLayout(s, emptyList(), emptyList(), matWidth, matHeight, strict, lanes, lead, emptyMap())
        val leadRect = lanes.leadRect(first.tile.isDouble, lead)
        val c = lanes.center(lead)
        val tiles = ArrayList<LaidTile>(line.size)
        tiles += LaidTile(
            placement = first,
            rect = leadRect,
            upright = first.tile.isDouble,
            first = first.leftPips,
            second = first.rightPips,
        )
        val right = Branch(lead, +1, leadRect.right, +1, Offset(leadRect.right + LineLayout.DOT_OFFSET_DP, c))
        val left = Branch(lead, -1, leadRect.left, -1, Offset(leadRect.left - LineLayout.DOT_OFFSET_DP, c))
        for (placement in line.placements.drop(1)) {
            val branch = if (placement.end == LineEnd.RIGHT) right else left
            val placed = branch.place(placement.tile.isDouble, placement.inner, placement.outer, lanes, strict) ?: return null
            tiles += LaidTile(placement, placed.rect, placed.upright, placed.first, placed.second)
        }
        val ends = listOf(
            OpenEnd(LineEnd.LEFT, line.leftEnd!!, left.dot),
            OpenEnd(LineEnd.RIGHT, line.rightEnd!!, right.dot),
        )
        return LineLayout(
            half = s,
            tiles = tiles,
            ends = ends,
            matWidth = matWidth,
            matHeight = matHeight,
            fits = strict,
            lanes = lanes,
            leadLane = lead,
            branches = mapOf(LineEnd.LEFT to left, LineEnd.RIGHT to right),
        )
    }

    /** Below 10 dp halves the line is no longer worth drawing; the mat is then smaller than any phone gives. */
    private const val SMALLEST_HALF_DP = 10f
}

private fun Rect.atLeast(size: Float): Rect {
    val w = max(width, size)
    val h = max(height, size)
    return Rect(center.x - w / 2f, center.y - h / 2f, center.x + w / 2f, center.y + h / 2f)
}

private fun Rect.nearest(point: Offset): Offset = Offset(point.x.coerceIn(left, right), point.y.coerceIn(top, bottom))

private fun Rect.distanceSquared(point: Offset): Float = (nearest(point) - point).getDistanceSquared()
