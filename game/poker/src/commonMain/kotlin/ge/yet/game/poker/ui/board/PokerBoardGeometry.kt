package ge.yet.game.poker.ui.board

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The side margin; the board is `B = W − 12`. */
internal const val SIDE_DP = 6f

/** The landscape panel (brief fit rule): it keeps this width on any window, and the mat takes the rest. */
internal const val PANEL_DP = 240f

/** Seat plates and the pot ledger (brief "Screens and layout"). */
internal const val PLATE_W_DP = 84f
internal const val PLATE_H_DP = 68f
internal const val LEDGER_W_DP = 92f
internal const val LEDGER_H_DP = 68f

/** Inside the mat: 8 dp padding, rows 6 dp apart (8 in landscape), 8 dp above the cards, 6 dp under them. */
internal const val MAT_PAD_DP = 8f
internal const val ROW_GAP_DP = 6f
internal const val ROW_GAP_LANDSCAPE_DP = 8f
internal const val CARDS_GAP_DP = 8f
internal const val MAT_BOTTOM_DP = 6f
internal const val CARD_GAP_DP = 4f

/** The rows under the mat (portrait). */
internal const val MAT_TOP_DP = 4f
internal const val ZONE_GAP_DP = 10f
internal const val ZONE_DP = 84f
internal const val NOTE_DP = 24f
internal const val NOTE_TOP_DP = 6f
internal const val RAISE_PANEL_DP = 120f
internal const val RAISE_PANEL_TOP_DP = 4f
internal const val ACTION_DP = 44f
internal const val ACTION_TOP_DP = 6f

/** Your zone: hole cards 60 × 84, 6 dp apart (4 in landscape), 8 dp to your plate (146 × 84). */
internal const val HOLE_W_DP = 60f
internal const val HOLE_GAP_DP = 6f
internal const val HOLE_GAP_LANDSCAPE_DP = 4f
internal const val ZONE_PLATE_GAP_DP = 8f
internal const val YOUR_PLATE_W_DP = 146f

/** The landscape panel's padding: 10 dp from the mat, 6 dp from the window edge. */
internal const val PANEL_START_DP = 10f
internal const val PANEL_END_DP = 6f

/** How far a lifted card rises (your live hand, the winning five). */
internal const val LIFT_DP = 6f

/** The card height for a width: `round(w × 1.4)`, as the shared card. */
internal fun cardHeight(width: Float): Float = (width * 1.4f).roundToInt().toFloat()

/**
 * The community card width: `w = min(58, floor((B − 16 − 4 × 4) / 5))`, rounded down to an even
 * width (50 at W = 300, where the formula gives 51). In landscape the cards also fit the height
 * the seat rows leave ([heightDp]).
 */
internal fun communityCardWidth(boardDp: Float, heightDp: Float = Float.MAX_VALUE): Float {
    val byWidth = floor((boardDp - 2 * MAT_PAD_DP - 4 * CARD_GAP_DP) / 5f)
    val byHeight = floor(heightDp / 1.4f)
    val width = min(58f, min(byWidth, byHeight)).coerceAtLeast(14f)
    return width - width % 2f
}

/** The portrait mat at the brief's sizes: `8 + 68 + 6 + 68 + 8 + h + 6` (234 at W = 300). */
internal fun portraitMatHeight(boardDp: Float, rowA: Float = PLATE_H_DP, rowB: Float = PLATE_H_DP): Float =
    MAT_PAD_DP + rowA + ROW_GAP_DP + rowB + CARDS_GAP_DP + cardHeight(communityCardWidth(boardDp)) + MAT_BOTTOM_DP

/** The mat's width: `W − 12` in portrait, `W − 12 − 240` in landscape (the panel keeps its width). */
internal fun matWidth(windowWidthDp: Float, landscape: Boolean): Float =
    if (landscape) max(0f, windowWidthDp - 2 * SIDE_DP - PANEL_DP) else max(0f, windowWidthDp - 2 * SIDE_DP)

/** Where a seat's plate sits in the mat: row A (top) or row B (beside the ledger). */
internal enum class SeatRow { A, B_LEFT, B_RIGHT }

/**
 * The seats by count (brief "Seat positions by count"; you are the bottom zone), clockwise from
 * your left. Portrait has three places in row A: 2 seats: row A centre; 3: row A left and right;
 * 4: row A all three; 5: row A three and row B left; 6: also row B right. Landscape has four
 * places in row A (the canvas): up to five seats in row A, six seats put Kip at row B left.
 * Returns, for each AI seat (1 until [seats]), its row and its index in row A.
 */
internal fun seatRows(seats: Int, landscape: Boolean): Map<Int, Pair<SeatRow, Int>> {
    val ai = (1 until seats).toList()
    val capacity = if (landscape) 4 else 3
    val result = LinkedHashMap<Int, Pair<SeatRow, Int>>()
    when {
        ai.size <= capacity -> ai.forEachIndexed { index, seat -> result[seat] = SeatRow.A to index }
        landscape -> {
            result[ai.first()] = SeatRow.B_LEFT to 0
            ai.drop(1).forEachIndexed { index, seat -> result[seat] = SeatRow.A to index }
        }
        else -> {
            result[ai.first()] = SeatRow.B_LEFT to 0
            ai.drop(1).take(3).forEachIndexed { index, seat -> result[seat] = SeatRow.A to index }
            if (ai.size == 5) result[ai.last()] = SeatRow.B_RIGHT to 0
        }
    }
    return result
}

/** The left edge of plate [index] of [count] in row A, spread over [innerDp] (one plate is centred). */
internal fun rowAX(index: Int, count: Int, innerDp: Float, plateDp: Float): Float =
    if (count <= 1) (innerDp - plateDp) / 2f else index * (innerDp - plateDp) / (count - 1)

/** The plate width for a row of [capacity] plates 6 dp apart in [innerDp]: 84 dp, less on a narrow mat. */
internal fun plateWidth(innerDp: Float, capacity: Int): Float =
    min(PLATE_W_DP, floor((innerDp - (capacity - 1) * ROW_GAP_DP) / capacity))
