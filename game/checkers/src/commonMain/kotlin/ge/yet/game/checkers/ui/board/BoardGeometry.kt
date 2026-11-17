package ge.yet.game.checkers.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import ge.yet.game.checkers.domain.rules.CheckersSquare
import kotlin.math.floor

/**
 * Pixel geometry of the board: [margin] px on the left (rank numbers) and at the
 * bottom (file letters), then 8 × 8 cells of [cell] px. [flipped] puts Black at
 * the bottom. All positions are in the board's own (viewport-local) pixels.
 */
internal data class BoardGeometry(
    val cell: Float,
    val margin: Float,
    val flipped: Boolean,
) {
    val boardSize: Float get() = cell * 8
    val totalSize: Float get() = margin + boardSize
    val boardRect: Rect get() = Rect(margin, 0f, margin + boardSize, boardSize)

    /** Column 0..7 from the left and row 0..7 from the top of [square]. */
    fun column(square: Int): Int = if (flipped) 7 - CheckersSquare.column(square) else CheckersSquare.column(square)
    fun row(square: Int): Int = if (flipped) CheckersSquare.row(square) else 7 - CheckersSquare.row(square)

    fun cellLeft(square: Int): Float = margin + column(square) * cell
    fun cellTop(square: Int): Float = row(square) * cell
    fun cellTopLeft(square: Int): Offset = Offset(cellLeft(square), cellTop(square))
    fun cellCenter(square: Int): Offset = Offset(cellLeft(square) + cell / 2f, cellTop(square) + cell / 2f)
    fun cellRect(square: Int): Rect = Rect(cellLeft(square), cellTop(square), cellLeft(square) + cell, cellTop(square) + cell)

    /** The square under [point], or null outside the cells. */
    fun squareAt(point: Offset): Int? {
        val col = floor((point.x - margin) / cell).toInt()
        val row = floor(point.y / cell).toInt()
        if (col !in 0..7 || row !in 0..7) return null
        val file = if (flipped) 7 - col else col
        val rank = if (flipped) row else 7 - row
        return CheckersSquare.of(file, rank)
    }

    companion object {
        /** Margin for the coordinates and the must-capture chevron, in dp. */
        const val MARGIN_DP = 22f

        /**
         * The fit rule: the largest board whose cells are whole pixels, inside a
         * [sidePx] square that also holds the coordinate margin.
         */
        fun fit(sidePx: Float, marginPx: Float, flipped: Boolean): BoardGeometry {
            val cell = floor(((sidePx - marginPx) / 8f).coerceAtLeast(1f))
            return BoardGeometry(cell = cell, margin = marginPx, flipped = flipped)
        }
    }
}
