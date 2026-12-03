package ge.yet.game.solitaire.ui.table

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.uikit.game.cards.CardGeometry
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * The brief's size formulas for one table, in dp with the table's own top-left corner as the
 * origin. Portrait: `w = floor((W − 12 − 6 × 3) / 7)`. Landscape (the fit rule):
 * `h = floor((H − 60) / 4.4)`, `w = round(h / 1.4)`, never wider than the portrait rule allows.
 *
 * A squarish portrait window (a tablet pane) would make cards too tall for a full column, so
 * the width also shrinks until the longest column (6 face down, 13 face up) fits.
 */
@Immutable
internal data class TableGeometry(val width: Float, val height: Float, val landscape: Boolean) {
    val cardWidth: Float = cardWidthFor(width, height, landscape)
    val cardHeight: Float = CardGeometry.heightOf(cardWidth)

    /** The columns' left edge: the seven columns are centred, whatever is left goes to both margins. */
    val left: Float = (width - SolitaireRules.COLUMNS * cardWidth - (SolitaireRules.COLUMNS - 1) * GAP) / 2f
    val top: Float = topInset(landscape)
    val tableauTop: Float = top + cardHeight + rowGap(landscape)
    val tableauBottom: Float = height - bottomInset(landscape)

    /** The Draw 3 fan: 12 dp at the minimum card size, wider for the full face's index column. */
    val wasteStep: Float = max(12f, round(cardWidth * 0.3f))

    val stock: Rect = cardAt(columnX(0), top)
    val waste: Rect = cardAt(columnX(1), top)

    fun columnX(column: Int): Float = left + column * (cardWidth + GAP)

    fun foundation(suit: Suit): Rect = cardAt(columnX(FIRST_FOUNDATION + suit.ordinal), top)

    fun emptyColumn(column: Int): Rect = cardAt(columnX(column), tableauTop)

    fun cardAt(x: Float, y: Float): Rect = Rect(x, y, x + cardWidth, y + cardHeight)

    companion object {
        const val GAP = 3f
        const val SIDE = 6f

        /** The smallest touch target of the stock and of an empty column. */
        const val MIN_TARGET = 44f
        private const val FIRST_FOUNDATION = 3
        private const val MIN_CARD = 12f

        private fun topInset(landscape: Boolean) = if (landscape) 6f else 8f
        private fun rowGap(landscape: Boolean) = if (landscape) 6f else 12f
        private fun bottomInset(landscape: Boolean) = if (landscape) 8f else 4f

        private fun cardWidthFor(width: Float, height: Float, landscape: Boolean): Float {
            val byWidth = floor((width - 2 * SIDE - (SolitaireRules.COLUMNS - 1) * GAP) / SolitaireRules.COLUMNS)
            if (landscape) return max(MIN_CARD, min(byWidth, round(floor((height - 60f) / 4.4f) / 1.4f)))
            var w = max(MIN_CARD, byWidth)
            while (w > MIN_CARD) {
                val h = CardGeometry.heightOf(w)
                val room = height - bottomInset(false) - topInset(false) - h - rowGap(false)
                if (ColumnFan.shortest(w, landscape = false, down = 6, up = 13) <= room) break
                w -= 1f
            }
            return w
        }
    }
}

/** How one column is fanned: the strip a face-down and a face-up card show, and whether the index shrinks with it. */
@Immutable
internal data class ColumnFan(val down: Float, val up: Float, val tight: Boolean = false) {
    fun height(downCount: Int, upCount: Int, cardHeight: Float): Float =
        downCount * down + max(0, upCount - 1) * up + cardHeight

    companion object {
        /** The compact face's strips at 38 dp are 18, 14 and 12 dp; they grow with a wider card's index. */
        private fun wide(w: Float) = max(18f, round(w * 0.47f))
        private fun middle(w: Float) = max(14f, round(w * 0.37f))
        private fun narrow(w: Float, landscape: Boolean) = if (landscape) floor(w * 0.3f) else round(w * 0.315f)
        private fun openDown(w: Float) = max(8f, floor(w * 0.15f))
        private fun closedDown(landscape: Boolean) = if (landscape) 3f else 4f

        fun shortest(w: Float, landscape: Boolean, down: Int, up: Int): Float =
            ColumnFan(closedDown(landscape), narrow(w, landscape)).height(down, up, CardGeometry.heightOf(w))

        /** The full face's fan for a column, or null when the column does not fit: the table then draws the compact face. */
        fun full(w: Float, room: Float, down: Int, up: Int): ColumnFan? {
            val g = CardGeometry.of(w)
            return listOf(ColumnFan(openDown(w), g.fullFaceStrip), ColumnFan(4f, g.fullFaceStrip))
                .firstOrNull { it.height(down, up, g.height) <= room }
        }

        /**
         * The compact face's fan: 8 / 18, then 8 / 14, then 4 / 14, and only then a face-up strip
         * just as narrow as the column needs (12 dp for the longest; 3 / 9 dp in landscape).
         */
        fun compact(w: Float, landscape: Boolean, room: Float, down: Int, up: Int): ColumnFan {
            val cardHeight = CardGeometry.heightOf(w)
            listOf(ColumnFan(openDown(w), wide(w)), ColumnFan(openDown(w), middle(w)), ColumnFan(closedDown(landscape), middle(w)))
                .firstOrNull { it.height(down, up, cardHeight) <= room }
                ?.let { return it }
            val closed = closedDown(landscape)
            val fit = (room - cardHeight - down * closed) / max(1, up - 1)
            return ColumnFan(closed, min(fit, middle(w)).coerceAtLeast(1f), tight = true)
        }
    }
}

/** What lies under a finger. */
internal sealed interface TableHit {
    data object Stock : TableHit
    data object Waste : TableHit
    data class Foundation(val suit: Suit) : TableHit

    /** The face-up card [index] of [column]. */
    data class FaceUp(val column: Int, val index: Int) : TableHit

    /** An empty column, or a column's face-down cards. */
    data class Column(val column: Int) : TableHit
}

internal fun Rect.atLeast(size: Float): Rect {
    val dx = max(0f, size - width) / 2f
    val dy = max(0f, size - height) / 2f
    return Rect(left - dx, top - dy, right + dx, bottom + dy)
}

