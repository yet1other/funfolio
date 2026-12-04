package ge.yet.game.poker.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.ui.common.face
import ge.yet.game.uikit.game.cards.CardStyle
import ge.yet.game.uikit.game.cards.PlayingCardPainter
import ge.yet.game.uikit.game.cards.drawCardBack
import ge.yet.game.uikit.game.cards.drawCardSlot
import ge.yet.game.uikit.game.cards.drawPlayingCard
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

internal object PokerBoardTags {
    const val Mat = "poker_mat"
    const val Ledger = "poker_ledger"
    const val Community = "poker_community"
    const val Hole = "poker_hole"
    const val PlatePrefix = "poker_plate_"
    const val CommunityCardPrefix = "poker_community_card_"
    const val HoleCardPrefix = "poker_hole_card_"
}

/** The five community places: the cards dealt so far, and what each reads aloud. */
@Immutable
internal data class CommunityModel(
    val cards: List<Card>,
    /** "Community card 3, king of diamonds"; an empty place reads "Community card 4, not dealt". */
    val descriptions: List<String>,
    /** The cards of the winning five, lifted 6 dp and underlined. */
    val lifted: Set<Card>,
    /** The board cards of your live hand while it is shown: underlined, not lifted. */
    val underlined: Set<Card> = emptySet(),
)

/**
 * The mat (`r28` WarmSand; dark Dark150 with an `edgeLight` top edge), and in it: row A (the AI
 * plates spread over the mat), row B (the pot ledger, with up to two plates beside it) and the
 * five community places. Every row grows at large type (the plates are measured at their own
 * height, 68 dp at least), and the cards keep the width the brief gives: `w = min(58, floor((B −
 * 32) / 5))` in portrait, the height left over in landscape ([heightBudgetDp]).
 * A tap anywhere on the mat ends a showdown hold early ([onSkip]).
 */
@Composable
internal fun PokerMat(
    seats: Int,
    landscape: Boolean,
    heightBudgetDp: Float?,
    colors: PokerColors,
    onSkip: (() -> Unit)?,
    plate: @Composable (seat: Int, modifier: Modifier) -> Unit,
    ledger: @Composable (modifier: Modifier) -> Unit,
    community: @Composable (cardWidthDp: Float, modifier: Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = remember(seats, landscape) { seatRows(seats, landscape) }
    val skip = onSkip
    Layout(
        modifier = modifier
            .testTag(PokerBoardTags.Mat)
            .drawBehind { drawMat(colors) }
            .then(if (skip != null) Modifier.pointerInput(skip) { detectTapGestures { skip() } } else Modifier),
        content = {
            for (seat in rows.keys) Box(Modifier.layoutId(seat)) { plate(seat, Modifier) }
            Box(Modifier.layoutId(LEDGER_ID)) { ledger(Modifier) }
            // The cards' width is chosen by the layout; the composable only reads it.
            Box(Modifier.layoutId(CARDS_ID)) { CardsSlot(community) }
        },
    ) { measurables, constraints ->
        val widthPx = constraints.maxWidth
        val widthDp = widthPx / density
        val pad = (MAT_PAD_DP * density).roundToInt()
        val innerDp = widthDp - 2 * MAT_PAD_DP
        val capacity = if (landscape) 4 else 3
        val plateW = (plateWidth(innerDp, capacity) * density).roundToInt().coerceAtLeast(1)
        val minRow = (PLATE_H_DP * density).roundToInt()
        val gap = ((if (landscape) ROW_GAP_LANDSCAPE_DP else ROW_GAP_DP) * density).roundToInt()

        fun plateConstraints(w: Int) = Constraints(minWidth = w, maxWidth = w, minHeight = minRow)
        val byId = measurables.associateBy { it.layoutId }
        val placeables = rows.mapValues { (seat, _) -> (byId[seat] as Measurable).measure(plateConstraints(plateW)) }
        val ledgerW = (LEDGER_W_DP * density).roundToInt().coerceAtMost(widthPx - 2 * pad).coerceAtLeast(1)
        val ledgerP = (byId[LEDGER_ID] as Measurable).measure(plateConstraints(ledgerW))

        val rowA = rows.filterValues { it.first == SeatRow.A }.keys
        val rowAH = maxOf(minRow, rowA.maxOfOrNull { placeables.getValue(it).height } ?: 0)
        val rowB = rows.filterValues { it.first != SeatRow.A }.keys
        val rowBH = maxOf(minRow, ledgerP.height, rowB.maxOfOrNull { placeables.getValue(it).height } ?: 0)

        val cardsTop = pad + rowAH + gap + rowBH + (CARDS_GAP_DP * density).roundToInt()
        val bottom = (MAT_BOTTOM_DP * density).roundToInt()
        val cardWidthDp = if (landscape && heightBudgetDp != null) {
            communityCardWidth(widthDp, heightBudgetDp - cardsTop / density - MAT_BOTTOM_DP)
        } else {
            communityCardWidth(widthDp)
        }
        val cardsW = ((5 * cardWidthDp + 4 * CARD_GAP_DP) * density).roundToInt()
        val cardsH = (cardHeight(cardWidthDp) * density).roundToInt()
        val cardsP = (byId[CARDS_ID] as Measurable).measure(Constraints.fixed(cardsW, cardsH))
        val content = cardsTop + cardsH + bottom
        val height = if (landscape && heightBudgetDp != null) maxOf(content, (heightBudgetDp * density).roundToInt()) else content

        layout(widthPx, height) {
            val countA = rowA.size
            rows.forEach { (seat, place) ->
                val p = placeables.getValue(seat)
                when (place.first) {
                    SeatRow.A -> {
                        val x = pad + (rowAX(place.second, countA, innerDp, plateW / density) * density).roundToInt()
                        p.place(x, pad)
                    }
                    SeatRow.B_LEFT -> p.place(pad, pad + rowAH + gap)
                    SeatRow.B_RIGHT -> p.place(widthPx - pad - p.width, pad + rowAH + gap)
                }
            }
            val ledgerX = if (landscape && rows.values.any { it.first == SeatRow.B_LEFT }) {
                // The canvas: the ledger stands under row A's second place, right of Kip.
                pad + (rowAX(1, 4, innerDp, plateW / density) * density).roundToInt()
            } else {
                (widthPx - ledgerP.width) / 2
            }
            ledgerP.place(ledgerX, pad + rowAH + gap)
            cardsP.place((widthPx - cardsW) / 2, cardsTop)
        }
    }
}

/** Reads the width the layout gave the cards (`round(h / 1.4)` of the fixed box) and draws them. */
@Composable
private fun CardsSlot(community: @Composable (cardWidthDp: Float, modifier: Modifier) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints {
        val totalDp = maxWidth.value
        val cardWidthDp = ((totalDp - 4 * CARD_GAP_DP) / 5f).roundToInt().toFloat()
        community(cardWidthDp, Modifier)
    }
}

private fun DrawScope.drawMat(colors: PokerColors) {
    val radius = CornerRadius(MAT_CORNER_DP.dp.toPx())
    drawRoundRect(colors.mat, cornerRadius = radius)
    colors.matEdge?.let { edge ->
        val inset = 24.dp.toPx()
        drawLine(edge, Offset(inset, 0.5.dp.toPx()), Offset(size.width - inset, 0.5.dp.toPx()), 1.dp.toPx())
    }
}

/**
 * The five community places in one Canvas: the shared card face for each dealt card (a flip
 * squeezes the back away and opens the face, `tap` 80 per card; a 120 ms fade in reduced
 * motion), and the shared empty slot for the rest. The winning five rise 6 dp over a 2 dp
 * mark-ink underline. Each place is a semantics node of its own.
 */
@Composable
internal fun CommunityCards(
    model: CommunityModel,
    cardWidthDp: Float,
    colors: PokerColors,
    motion: BoardMotion,
    painter: PlayingCardPainter,
    fourColour: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier.testTag(PokerBoardTags.Community)) {
        Canvas(Modifier.size(((5 * cardWidthDp) + 4 * CARD_GAP_DP).dp, cardHeight(cardWidthDp).dp)) {
            val style = CardStyle(fourColour = fourColour, dark = colors.isDark)
            val w = cardWidthDp.dp
            val step = (cardWidthDp + CARD_GAP_DP).dp.toPx()
            for (index in 0 until 5) {
                val x = index * step
                val card = model.cards.getOrNull(index)
                if (card == null) {
                    drawCardSlot(painter, w, null, colors.isDark, Offset(x, 0f))
                    continue
                }
                val up = card in model.lifted
                val y = if (up) -LIFT_DP.dp.toPx() else 0f
                val flip = motion.flips[index]
                if (flip == null || flip >= 1f) {
                    drawPlayingCard(painter, card.face(), w, style, Offset(x, y))
                } else if (motion.flipFade) {
                    drawCardSlot(painter, w, null, colors.isDark, Offset(x, 0f))
                    withAlpha(flip, Rect(Offset(x, y), Size(w.toPx(), cardHeight(cardWidthDp).dp.toPx()))) {
                        drawPlayingCard(painter, card.face(), w, style, Offset(x, y))
                    }
                } else {
                    drawFlip(painter, card, w.toPx(), cardHeight(cardWidthDp).dp.toPx(), flip, style, colors.isDark, Offset(x, y), w)
                }
                if (up || card in model.underlined) {
                    // 2 dp under the card, `w − 16` wide (34 dp at w = 50).
                    val lineW = w.toPx() - 16.dp.toPx()
                    val lineY = size.height + 2.dp.toPx() + y
                    drawRect(colors.mark, Offset(x + 8.dp.toPx(), lineY), Size(lineW, 2.dp.toPx()))
                }
            }
        }
        // One node per place, so a screen reader can step through the board.
        Row {
            for (index in 0 until 5) {
                if (index > 0) Spacer(Modifier.width(CARD_GAP_DP.dp))
                Box(
                    Modifier
                        .size(cardWidthDp.dp, cardHeight(cardWidthDp).dp)
                        .testTag(PokerBoardTags.CommunityCardPrefix + index)
                        .clearAndSetSemantics { contentDescription = model.descriptions.getOrElse(index) { "" } },
                )
            }
        }
    }
}

/** A card turning over: the back folds away in the first half, the face opens in the second. */
private fun DrawScope.drawFlip(
    painter: PlayingCardPainter,
    card: Card,
    widthPx: Float,
    heightPx: Float,
    t: Float,
    style: CardStyle,
    dark: Boolean,
    topLeft: Offset,
    width: androidx.compose.ui.unit.Dp,
) {
    val squeeze = abs(cos(t * PI.toFloat())).coerceAtLeast(0.04f)
    val pivot = Offset(topLeft.x + widthPx / 2f, topLeft.y + heightPx / 2f)
    scale(squeeze, 1f, pivot) {
        if (t < 0.5f) drawCardBack(painter, width, dark, topLeft) else drawPlayingCard(painter, card.face(), width, style, topLeft)
    }
}

/** Draws [block] at [alpha] (the shared card has no alpha of its own). */
internal inline fun DrawScope.withAlpha(alpha: Float, bounds: Rect, block: DrawScope.() -> Unit) {
    if (alpha >= 1f) {
        block()
        return
    }
    if (alpha <= 0f) return
    drawIntoCanvas { canvas ->
        canvas.saveLayer(bounds, Paint().apply { this.alpha = alpha })
        block()
        canvas.restore()
    }
}

/** Your two hole cards, what they read aloud, which are lifted and which are underlined. */
@Immutable
internal data class HoleModel(
    val cards: List<Card>,
    val descriptions: List<String>,
    /** Both cards while your live hand is shown; the winning ones at showdown. */
    val lifted: Set<Card>,
    /** The cards that belong to the best (or winning) hand: they get the underline. */
    val underlined: Set<Card> = lifted,
    /** "Show my hand" / "Hide my hand": the tap's label for a screen reader. */
    val actionLabel: String,
    val enabled: Boolean,
)

/**
 * Your hole cards, 60 × 84, [gapDp] apart: the shared card face once its deal flight has
 * landed. A tap shows (or hides) your live best hand: both cards rise 6 dp (`snap` 160), and the
 * ones that belong to the hand get a 36 × 2 dp mark-ink underline.
 */
@Composable
internal fun HoleCards(
    model: HoleModel,
    gapDp: Float,
    colors: PokerColors,
    motion: BoardMotion,
    painter: PlayingCardPainter,
    fourColour: Boolean,
    lift: (Card) -> Float,
    onToggle: () -> Unit,
    onCardBounds: (index: Int, bounds: Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.testTag(PokerBoardTags.Hole)) {
        for (index in 0..1) {
            if (index > 0) Spacer(Modifier.width(gapDp.dp))
            val card = model.cards.getOrNull(index)
            Canvas(
                Modifier
                    .size(HOLE_W_DP.dp, ZONE_DP.dp)
                    .onGloballyPositioned { onCardBounds(index, it.boundsInRoot()) }
                    .testTag(PokerBoardTags.HoleCardPrefix + index)
                    .then(
                        if (model.enabled) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClickLabel = model.actionLabel,
                                role = Role.Button,
                                onClick = onToggle,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .semantics { contentDescription = model.descriptions.getOrElse(index) { "" } },
            ) {
                val w = HOLE_W_DP.dp
                if (card == null || !motion.landed(0, index)) {
                    drawCardSlot(painter, w, null, colors.isDark, Offset.Zero)
                    return@Canvas
                }
                val up = lift(card)
                val y = -LIFT_DP.dp.toPx() * up
                withAlpha(motion.dealAlpha, Rect(Offset(0f, y), Size(size.width, size.height))) {
                    translate(0f, y) {
                        drawPlayingCard(painter, card.face(), w, CardStyle(fourColour = fourColour, dark = colors.isDark))
                    }
                }
                if (up > 0f && card in model.underlined) {
                    val lineW = 36.dp.toPx()
                    drawRect(
                        colors.mark.copy(alpha = colors.mark.alpha * up),
                        Offset((size.width - lineW) / 2f, 80.dp.toPx()),
                        Size(lineW, 2.dp.toPx()),
                    )
                }
            }
        }
    }
}

private const val LEDGER_ID = "ledger"
private const val CARDS_ID = "cards"
internal const val MAT_CORNER_DP = 28f
