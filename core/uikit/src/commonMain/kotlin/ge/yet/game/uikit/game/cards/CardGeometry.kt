package ge.yet.game.uikit.game.cards

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Every size of the shared card at one card width, in dp, from the brief's
 * "Visual language and tokens" card rows and the `card()` function of
 * `Cards.dc.html`. Each `round` is the canvas `Math.round` (half up).
 * Positions are relative to the card's top-left corner.
 */
@Immutable
class CardGeometry private constructor(
    /** Card width in dp. */
    val width: Float,
) {
    /** `round(w × 1.4)`. */
    val height: Float = round(width * 1.4f)

    /** Corner radius, `round(w × 0.11)`. */
    val corner: Float = round(width * 0.11f)

    /** The `NotchShape` chamfer at the top-end corner, `round(w × 0.16)`. */
    val notch: Float = round(width * 0.16f)

    /** True from [FullFaceMinWidth]: stacked indices, pips, ace medallion and court figures. */
    val fullFace: Boolean = width >= FullFaceMinWidth

    // ── Full face ────────────────────────────────────────────────────────

    /** Width of each stacked index column, `round(w × 0.22)`. */
    val indexColumn: Float = round(width * 0.22f)

    /** Rank size of the stacked index, `round(w × 0.26)` (sp, drawn at this many dp). */
    val indexRankSize: Float = round(width * 0.26f)

    /** Suit size of the stacked index, `w × 0.13`: smaller than a pip, so it never reads as one. */
    val indexSuitSize: Float = width * 0.13f

    /** The box the stacked rank is centred in: from x 1, top 1, one column wide, rank + 1 tall. */
    val indexRankBox: Rect = Rect(1f, 1f, 1f + indexColumn, 2f + indexRankSize)

    /** The stacked index suit, centred close under the rank's digits: it ends above the first row of pips. */
    val indexSuitBox: Rect = Rect(
        left = 1f + indexColumn / 2f - indexSuitSize / 2f,
        top = 0.5f + indexRankSize,
        right = 1f + indexColumn / 2f + indexSuitSize / 2f,
        bottom = 0.5f + indexRankSize + indexSuitSize,
    )

    /** Pip size, `w × 0.15`. */
    val pipSize: Float = width * 0.15f

    /** The rectangle the pip centres span: 33–67% of the width, 32–68% of the height. */
    val pipField: Rect = Rect(width * 0.33f, height * 0.32f, width * 0.67f, height * 0.68f)

    /** Where the stacked [rank] must end: before the court frame, or at 28% of the width for the "10". */
    fun indexRankRight(rank: Rank): Float = if (rank == Rank.Ten) width * 0.28f else courtFrame.left

    /** Ace suit size, `round(w × 0.5)`; the spade is 15% larger. */
    fun aceSize(suit: Suit): Float = round(width * 0.5f * (if (suit == Suit.Spades) AceSpadeScale else 1f))

    /** Diameter of the 1 dp ace medallion ring: the ace suit plus 8 dp. */
    fun aceRingDiameter(suit: Suit): Float = aceSize(suit) + 8f

    /** Top and bottom inset of the court frame, `round(w × 0.06)`. */
    val courtFrameInset: Float = round(width * 0.06f)

    /** The court frame between the two index columns (30 × 70 dp at 54 × 76). */
    val courtFrame: Rect = Rect(indexColumn, courtFrameInset, width - indexColumn, height - courtFrameInset)

    /** The inner frame, inset 2 dp: the box the court figure fills. */
    val courtFigureBox: Rect = courtFrame.deflate(CourtInnerFrameInset)

    // ── Compact face ─────────────────────────────────────────────────────

    /** Compact rank size, `round(w × 0.32)`; one less with a tight index. */
    fun compactRankSize(tight: Boolean = false): Float = round(width * 0.32f) - if (tight) 1f else 0f

    /** Compact suit size beside the rank, `round(w × 0.27)`. */
    val compactSuitSize: Float = round(width * 0.27f)

    /** The canvas width estimate of a compact rank: `round(chars × size × 0.62)`, 0.56 for the narrow "10". */
    fun compactRankWidth(rank: Rank, tight: Boolean = false): Float =
        round(rank.label.length * compactRankSize(tight) * (if (rank == Rank.Ten) 0.56f else 0.62f))

    /** The compact rank box: x 3, top 2. */
    fun compactRankBox(rank: Rank, tight: Boolean = false): Rect = Rect(
        left = CompactIndexLeft,
        top = 2f,
        right = CompactIndexLeft + compactRankWidth(rank, tight) + 2f,
        bottom = 2f + compactRankSize(tight) + 1f,
    )

    /** The compact suit, right after the rank, top 3 dp. */
    fun compactSuitBox(rank: Rank, tight: Boolean = false): Rect {
        val left = CompactIndexLeft + compactRankWidth(rank, tight) + 1f
        return Rect(left, 3f, left + compactSuitSize, 3f + compactSuitSize)
    }

    /** The centred suit or court head glyph of the compact face, `round(w × 0.46)`. */
    val compactGlyphSize: Float = round(width * 0.46f)

    /** The compact glyph's centre: half the width, 58% of the height. */
    val compactGlyphCenterY: Float = height * 0.58f

    // ── Back ─────────────────────────────────────────────────────────────

    /** Ivory margin around the Terracotta field, `max(2, round(w × 0.07))`. */
    val backMargin: Float = max(2f, round(width * 0.07f))

    /** The Terracotta field. */
    val backField: Rect = Rect(backMargin, backMargin, width - backMargin, height - backMargin)

    /** The field's own notch, `max(1, notch − margin)`. */
    val backFieldNotch: Float = max(1f, notch - backMargin)

    /** The field's corners, `max(2, corner − margin)`. */
    val backFieldCorner: Float = max(2f, corner - backMargin)

    /** Spacing of the crease lattice, `max(5, w × 0.17)`. */
    val backLatticeStep: Float = max(5f, width * 0.17f)

    /** The inner rule and the medallion are drawn from 30 dp wide. */
    val backHasRule: Boolean = width >= 30f

    /** Size (diagonal) of the diamond medallion, `round(field width × 0.4)`. */
    val backMedallion: Float = round(backField.width * 0.4f)

    // ── Slot and tableau ─────────────────────────────────────────────────

    /** The outlined suit of a foundation slot, `round(w × 0.44)`. */
    val slotGlyphSize: Float = round(width * 0.44f)

    /** The face-up tableau strip of the full face, `round(w × 0.52)` (28 dp at 54). */
    val fullFaceStrip: Float = round(width * 0.52f)

    override fun equals(other: Any?): Boolean = other is CardGeometry && other.width == width

    override fun hashCode(): Int = width.hashCode()

    override fun toString(): String = "CardGeometry(width=$width)"

    companion object {
        /** From this width (dp) a card draws the full face; below it the compact face. */
        const val FullFaceMinWidth: Float = 46f

        /** The ace of spades is 15% larger (owner decision, 2026-12-02). */
        const val AceSpadeScale: Float = 1.15f

        /** The inner court frame and the figure box are inset this far from the outer frame. */
        const val CourtInnerFrameInset: Float = 2f

        /** A stacked rank never starts before this x, so it stays inside the outline. */
        internal const val IndexRankLeft: Float = 1.5f

        internal const val CompactIndexLeft: Float = 3f

        /** The geometry of a card [width] dp wide. */
        fun of(width: Float): CardGeometry = CardGeometry(width)

        /** The geometry of a card [width] wide. */
        fun of(width: Dp): CardGeometry = CardGeometry(width.value)

        /** `round(w × 1.4)`: the card height for a layout, without building the geometry. */
        fun heightOf(width: Float): Float = round(width * 1.4f)
    }
}

/** The canvas `Math.round`: half up. */
private fun round(value: Float): Float = value.roundToInt().toFloat()
