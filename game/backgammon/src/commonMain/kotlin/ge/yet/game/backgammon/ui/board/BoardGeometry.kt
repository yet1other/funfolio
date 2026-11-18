package ge.yet.game.backgammon.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import ge.yet.game.backgammon.component.game.BackgammonTarget
import ge.yet.game.backgammon.domain.model.BackgammonSide
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The brief's size formulas, in dp, for a viewport of [widthDp] × [heightDp].
 *
 * Portrait: `B = W − 12`, `p = clamp(floor((H − 178 − 28) / 12), 28, 40)`,
 * `d = p − 2`, `floor((B / 2) / d)` checkers per point. The board is
 * `12 × p + 28` tall, with a 20 dp tray row above and below.
 *
 * Landscape (the fit rule, not a second design): the standard horizontal
 * board, `H − 12` tall and `round(height × 1.25)` wide.
 */
internal data class TableMetrics(
    val landscape: Boolean,
    val widthDp: Float,
    val heightDp: Float,
) {
    /** Portrait point row height p, in dp. */
    val rowDp: Int = (floor((heightDp - FIXED_ROWS_DP - BAR_DP) / 12f).toInt()).coerceIn(28, 40)

    /** Portrait: the board composable, including both tray rows and the hit overhang. */
    val boardWidthDp: Float get() = if (landscape) landscapeBoardWidthDp + 12f else widthDp
    val boardHeightDp: Float
        get() = if (landscape) heightDp else OVERHANG_DP * 2 + TRAY_ROW_DP * 2 + fieldHeightDp

    /** Portrait field height: 12 rows and the bar. */
    val fieldHeightDp: Float get() = 12f * rowDp + BAR_DP

    /**
     * `H − 12`, unless that would leave the panel narrower than [PANEL_MIN_DP]
     * (a wide-and-short viewport such as an open foldable); then the board
     * shrinks to keep the panel's buttons usable.
     */
    val landscapeBoardHeightDp: Float
        get() = max(0f, min(heightDp - 12f, floor((widthDp - PANEL_MIN_DP - PANEL_GAP_DP - SIDE_DP - 12f) / 1.25f)))
    val landscapeBoardWidthDp: Float get() = (landscapeBoardHeightDp * 1.25f).roundToInt().toFloat()

    companion object {
        /** Opponent 34 + trays 20 + 20 + player 52 + action 52. */
        const val FIXED_ROWS_DP = 178f
        const val BAR_DP = 28f
        const val TRAY_ROW_DP = 20f
        const val TRAY_DP = 18f

        /** The tray hit area grows 12 dp outward, into the row beside it (44 dp in all). */
        const val OVERHANG_DP = 12f
        const val SIDE_DP = 6f

        /** The landscape panel never gets narrower than this, and sits [PANEL_GAP_DP] from the board. */
        const val PANEL_MIN_DP = 220f
        const val PANEL_GAP_DP = 6f

        fun of(widthDp: Float, heightDp: Float): TableMetrics =
            TableMetrics(landscape = widthDp > heightDp, widthDp = widthDp, heightDp = heightDp)
    }
}

/**
 * Pixel geometry of the table inside the board composable: the points, the bar,
 * both trays, every checker slot and the hit areas. [bottom] is the side whose
 * home board is at the bottom right (the player against the AI; White between
 * two players). All positions are board-local pixels.
 */
internal class BoardGeometry(
    val metrics: TableMetrics,
    val density: Float,
    val bottom: BackgammonSide,
) {
    val landscape: Boolean = metrics.landscape
    private fun dp(value: Float) = value * density

    val width: Float = dp(metrics.boardWidthDp)
    val height: Float = dp(metrics.boardHeightDp)

    /** The board field (points and bar), without the trays. */
    val fieldRect: Rect
    val bar: Rect
    private val trayTop: Rect
    private val trayBottom: Rect

    /** Checker diameter d, and the bar checkers' diameter. */
    val checker: Float
    val barChecker: Float

    /** Checkers drawn per point before the last one shows the count. */
    val perPoint: Int

    /** Portrait: the half-board column width; landscape: one point's width. */
    private val pointSpan: Float
    private val rowHeight: Float
    private val barThickness: Float

    init {
        val side = dp(TableMetrics.SIDE_DP)
        if (!landscape) {
            val boardWidth = width - side * 2
            rowHeight = dp(metrics.rowDp.toFloat())
            barThickness = dp(TableMetrics.BAR_DP)
            pointSpan = boardWidth / 2f
            val top = dp(TableMetrics.OVERHANG_DP)
            trayTop = Rect(side, top, side + boardWidth, top + dp(TableMetrics.TRAY_DP))
            val fieldTop = top + dp(TableMetrics.TRAY_ROW_DP)
            fieldRect = Rect(side, fieldTop, side + boardWidth, fieldTop + rowHeight * 12 + barThickness)
            bar = Rect(side, fieldTop + rowHeight * 6, side + boardWidth, fieldTop + rowHeight * 6 + barThickness)
            val trayY = fieldRect.bottom + dp(TableMetrics.TRAY_ROW_DP - TableMetrics.TRAY_DP)
            trayBottom = Rect(side, trayY, side + boardWidth, trayY + dp(TableMetrics.TRAY_DP))
            checker = rowHeight - dp(2f)
            barChecker = barThickness - dp(2f)
            perPoint = max(1, floor(pointSpan / checker).toInt())
        } else {
            val boardHeight = dp(metrics.landscapeBoardHeightDp)
            val boardWidth = dp(metrics.landscapeBoardWidthDp)
            barThickness = dp(LANDSCAPE_BAR_DP)
            val trayWidth = dp(LANDSCAPE_TRAY_DP)
            pointSpan = (boardWidth - barThickness - trayWidth) / 12f
            rowHeight = boardHeight / 2f - dp(8f)
            fieldRect = Rect(side, side, side + boardWidth - trayWidth, side + boardHeight)
            bar = Rect(side + pointSpan * 6, side, side + pointSpan * 6 + barThickness, side + boardHeight)
            val trayX = fieldRect.right
            trayTop = Rect(trayX, side, trayX + trayWidth, side + boardHeight / 2f - dp(1f))
            trayBottom = Rect(trayX, side + boardHeight / 2f + dp(1f), trayX + trayWidth, side + boardHeight)
            checker = floor(pointSpan / density) * density - dp(2f)
            barChecker = min(checker, barThickness - dp(1f))
            perPoint = max(1, floor(rowHeight / checker).toInt())
        }
    }

    /** The whole board outline the popups stay inside: the field and, in landscape, the tray column. */
    val boardRect: Rect get() = Rect(fieldRect.left, if (landscape) fieldRect.top else trayTop.top, if (landscape) trayTop.right else fieldRect.right, if (landscape) fieldRect.bottom else trayBottom.bottom)

    fun tray(side: BackgammonSide): Rect = if (side == bottom) trayBottom else trayTop

    /** The bottom side's own number of the absolute [point]. */
    private fun own(point: Int): Int = bottom.ownPoint(point)

    /** Portrait: column (0 left, 1 right) and row 0..11. Landscape: index 0..11 and row (0 top, 1 bottom). */
    private fun place(point: Int): Pair<Int, Int> {
        val q = own(point)
        return if (!landscape) {
            when {
                q in 13..18 -> 0 to (q - 13)
                q >= 19 -> 0 to (6 + q - 19)
                q >= 7 -> 1 to (12 - q)
                else -> 1 to (12 - q)
            }
        } else {
            if (q >= 13) (q - 13) to 0 else (12 - q) to 1
        }
    }

    /** True for the lighter point colour A. */
    fun isPointA(point: Int): Boolean {
        val (a, b) = place(point)
        return if (!landscape) (b + a) % 2 == 0 else (a + b) % 2 == 0
    }

    private fun rowTop(row: Int): Float = fieldRect.top + row * rowHeight + if (row >= 6) barThickness else 0f

    private fun columnLeft(index: Int): Float = fieldRect.left + index * pointSpan + if (index >= 6) barThickness else 0f

    /** A point's whole hit row (portrait `B / 2 × p`) or column (landscape). */
    fun pointRect(point: Int): Rect {
        val (a, b) = place(point)
        return if (!landscape) {
            val left = if (a == 0) fieldRect.left else fieldRect.left + pointSpan
            Rect(left, rowTop(b), left + pointSpan, rowTop(b) + rowHeight)
        } else {
            val left = columnLeft(a)
            val half = fieldRect.height / 2f
            val top = if (b == 0) fieldRect.top else fieldRect.top + half
            Rect(left, top, left + pointSpan, top + half)
        }
    }

    /** The folded triangle: base on the board edge, apex toward the centre. */
    fun triangle(point: Int): Triangle {
        val (a, b) = place(point)
        return if (!landscape) {
            val top = rowTop(b)
            val apexInset = dp(4f)
            if (a == 0) {
                Triangle(Offset(fieldRect.left, top), Offset(fieldRect.left, top + rowHeight), Offset(fieldRect.left + pointSpan - apexInset, top + rowHeight / 2f))
            } else {
                Triangle(Offset(fieldRect.right, top), Offset(fieldRect.right, top + rowHeight), Offset(fieldRect.right - pointSpan + apexInset, top + rowHeight / 2f))
            }
        } else {
            val left = columnLeft(a)
            if (b == 0) {
                Triangle(Offset(left, fieldRect.top), Offset(left + pointSpan, fieldRect.top), Offset(left + pointSpan / 2f, fieldRect.top + rowHeight))
            } else {
                Triangle(Offset(left, fieldRect.bottom), Offset(left + pointSpan, fieldRect.bottom), Offset(left + pointSpan / 2f, fieldRect.bottom - rowHeight))
            }
        }
    }

    /** The centre of checker [k] (0 at the board edge) on [point]. */
    fun slot(point: Int, k: Int): Offset {
        val (a, b) = place(point)
        val index = k.coerceIn(0, perPoint - 1)
        return if (!landscape) {
            val y = rowTop(b) + rowHeight / 2f
            if (a == 0) Offset(fieldRect.left + checker / 2f + index * checker, y) else Offset(fieldRect.right - checker / 2f - index * checker, y)
        } else {
            val x = columnLeft(a) + pointSpan / 2f
            if (b == 0) Offset(x, fieldRect.top + checker / 2f + dp(1f) + index * checker) else Offset(x, fieldRect.bottom - checker / 2f - dp(1f) - index * checker)
        }
    }

    /**
     * Bar checker [k] of [side]: portrait, the bottom side in the right half
     * and the top side in the left half; landscape, the bottom side below the
     * centre and the top side above it.
     */
    fun barSlot(side: BackgammonSide, k: Int): Offset {
        val n = min(k, barPerSide - 1)
        val c = bar.center
        return if (!landscape) {
            val dx = barChecker / 2f + dp(1f) + n * barChecker
            if (side == bottom) Offset(c.x + dx, c.y) else Offset(c.x - dx, c.y)
        } else {
            val dy = barChecker / 2f + dp(1f) + n * barChecker
            if (side == bottom) Offset(c.x, c.y + dy) else Offset(c.x, c.y - dy)
        }
    }

    val barPerSide: Int get() = max(1, floor((if (!landscape) bar.width else bar.height) / 2f / barChecker).toInt())

    /** The borne-off slab [i] of [side]: 6 × 16 dp, packed 2 dp apart. */
    fun slab(side: BackgammonSide, i: Int): Rect {
        val tray = tray(side)
        return if (!landscape) {
            val x = tray.left + dp(6f) + i * dp(SLAB_STEP_DP)
            Rect(x, tray.top + dp(1f), x + dp(SLAB_THIN_DP), tray.top + dp(1f + SLAB_LONG_DP))
        } else {
            val step = min(dp(SLAB_STEP_DP), (tray.height - dp(4f)) / 15f)
            val cx = tray.center.x
            if (side == bottom) {
                val bottomY = tray.bottom - dp(2f) - i * step
                Rect(cx - dp(SLAB_LONG_DP / 2f), bottomY - min(dp(SLAB_THIN_DP), step - dp(1f)), cx + dp(SLAB_LONG_DP / 2f), bottomY)
            } else {
                val topY = tray.top + dp(2f) + i * step
                Rect(cx - dp(SLAB_LONG_DP / 2f), topY, cx + dp(SLAB_LONG_DP / 2f), topY + min(dp(SLAB_THIN_DP), step - dp(1f)))
            }
        }
    }

    /** The bear-off target ring: a rounded rectangle 2 dp outside the tray. */
    fun trayRing(side: BackgammonSide): Rect = tray(side).inflate(dp(2f))

    /** 44 dp hit areas: the tray grows 12 dp outward and inward, the bar 8 dp each way. */
    fun trayHit(side: BackgammonSide): Rect =
        if (!landscape) tray(side).inflate(dp(13f)).let { Rect(it.left - dp(6f), it.top, it.right + dp(6f), it.bottom) } else tray(side).inflate(dp(6f))

    fun barHit(): Rect = if (!landscape) {
        Rect(bar.left, bar.top - dp(8f), bar.right, bar.bottom + dp(8f))
    } else {
        Rect(bar.left - dp(12f), bar.top, bar.right + dp(12f), bar.bottom)
    }

    /**
     * What a tap at [at] means. The tray wins inside its hit area while it is
     * a bear-off target ([trayFor]), the bar while it holds the mover's
     * checkers ([barActive]); anywhere else on the field resolves to the
     * nearest point centre.
     */
    fun targetAt(at: Offset, trayFor: BackgammonSide?, barActive: Boolean): BackgammonTarget? {
        if (trayFor != null && trayHit(trayFor).contains(at)) return BackgammonTarget.Tray
        if (barActive && barHit().contains(at)) return BackgammonTarget.Bar
        val area = fieldRect.inflate(dp(2f))
        if (!area.contains(at)) return null
        var best = 1
        var bestDistance = Float.MAX_VALUE
        for (point in 1..24) {
            val c = pointRect(point).center
            val dx = c.x - at.x
            val dy = c.y - at.y
            val distance = dx * dx + dy * dy
            if (distance < bestDistance) {
                bestDistance = distance
                best = point
            }
        }
        return BackgammonTarget.Point(best)
    }

    override fun equals(other: Any?): Boolean =
        other is BoardGeometry && other.metrics == metrics && other.density == density && other.bottom == bottom

    override fun hashCode(): Int = (metrics.hashCode() * 31 + density.hashCode()) * 31 + bottom.hashCode()

    private companion object {
        const val LANDSCAPE_BAR_DP = 20f
        const val LANDSCAPE_TRAY_DP = 20f
        const val SLAB_THIN_DP = 6f
        const val SLAB_LONG_DP = 16f
        const val SLAB_STEP_DP = 8f
    }
}

/** A folded point: base corners [baseA] and [baseB], and the [apex] toward the centre. */
internal data class Triangle(val baseA: Offset, val baseB: Offset, val apex: Offset) {
    val baseMid: Offset get() = Offset((baseA.x + baseB.x) / 2f, (baseA.y + baseB.y) / 2f)
}
