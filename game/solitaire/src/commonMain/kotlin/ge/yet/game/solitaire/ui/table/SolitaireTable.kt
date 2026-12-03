package ge.yet.game.solitaire.ui.table

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.uikit.components.modifier.liftedPieceShadow
import ge.yet.game.uikit.game.cards.CardFace
import ge.yet.game.uikit.game.cards.CardGeometry
import ge.yet.game.uikit.game.cards.CardStyle
import ge.yet.game.uikit.game.cards.PlayingCardPainter
import ge.yet.game.uikit.game.cards.Rank
import ge.yet.game.uikit.game.cards.drawCardBack
import ge.yet.game.uikit.game.cards.drawCardSlot
import ge.yet.game.uikit.game.cards.drawPlayingCard
import ge.yet.game.uikit.game.cards.rememberPlayingCardPainter
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.Squash
import ge.yet.game.uikit.theme.AnthropicNearBlack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import ge.yet.game.uikit.game.cards.Suit as CardSuit

/** What the table shows besides its cards. */
@Immutable
internal data class TableModel(
    val layout: TableLayout,
    val selected: CardSource?,
    val targets: List<CardTarget>,
    val hint: Move?,
    val fourColour: Boolean,
    val lastMoved: Set<Card>,
    val interactive: Boolean,
)

/** What a finger on the table asks for. */
internal interface TableActions {
    fun onStock()
    fun onTap(source: CardSource)
    fun onSelect(source: CardSource)
    fun onTarget(target: CardTarget)
    fun onDrop(source: CardSource, target: CardTarget)

    /** A tap or a drop that means nothing: drops the selection and the hint. */
    fun onElsewhere()
}

/**
 * The whole table in one Canvas: the mat, the slots, every card through the shared card draw
 * calls, the calm marks and the cards in flight. Only a lifted run (selected or dragged) is its
 * own layer, for the shared lifted shadow.
 */
@Composable
internal fun SolitaireTable(
    model: TableModel,
    motion: TableMotion,
    colors: SolitaireColors,
    actions: TableActions,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val painter = rememberPlayingCardPainter()
    val marks = remember(density.density) { MarkStrokes(density) }
    val style = CardStyle(fourColour = model.fourColour, dark = colors.isDark, compact = model.layout.compact)
    val lifted = motion.dragged ?: model.selected
    val run = remember(model.layout, lifted) { lifted?.let(model.layout::run).orEmpty() }

    Box(modifier) {
        Canvas(Modifier.fillMaxSize().tableInput(model, motion, actions, density.density)) {
            drawMat(colors)
            drawPiles(model, motion, painter, colors, style, run)
            drawMarks(model, motion, colors, marks)
            for (flight in motion.flights()) drawFlight(flight, motion.frame, model, painter, style)
            model.hint?.let { drawHint(it, model.layout, colors.mark, marks) }
        }
        if (run.isNotEmpty()) LiftedRun(run, model, motion, painter, style, colors, marks)
    }
}

/** The run in the player's hand: selected, it rises 6 dp with corner ticks on its head card; dragged, it follows the finger. */
@Composable
private fun LiftedRun(
    run: List<PlacedCard>,
    model: TableModel,
    motion: TableMotion,
    painter: PlayingCardPainter,
    style: CardStyle,
    colors: SolitaireColors,
    marks: MarkStrokes,
) {
    val geometry = model.layout.geometry
    val head = run.first().rect
    val corner = remember(geometry.cardWidth) { RoundedCornerShape(CardGeometry.of(geometry.cardWidth).corner.dp) }
    val height = run.last().rect.bottom - head.top
    Box(
        Modifier
            .absoluteOffset(head.left.dp, head.top.dp)
            .graphicsLayer {
                val dragging = motion.dragged != null
                translationX = if (dragging) motion.dragBy.x else 0f
                translationY = if (dragging) motion.dragBy.y else -LIFT_DP.dp.toPx()
                scaleX = LIFT_SCALE
                scaleY = LIFT_SCALE
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .size(geometry.cardWidth.dp, height.dp)
            .then(if (colors.isDark) Modifier else Modifier.liftedPieceShadow(AnthropicNearBlack, corner, lift = LIFT_SHADOW)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            for (placed in run) {
                val y = (placed.rect.top - head.top).dp.toPx()
                drawPlayingCard(
                    painter, placed.card.face(), geometry.cardWidth.dp,
                    style.copy(lastMoved = placed.card in model.lastMoved, tightIndex = placed.tight), Offset(0f, y),
                )
            }
            if (motion.dragged == null) {
                drawTicks(Rect(Offset.Zero, Size(size.width, geometry.cardHeight.dp.toPx())), colors.mark, marks)
            }
        }
    }
}

private fun DrawScope.drawMat(colors: SolitaireColors) {
    drawRect(colors.mat)
    colors.matEdge?.let { edge ->
        val inset = 20.dp.toPx()
        drawLine(edge, Offset(inset, 0.5.dp.toPx()), Offset(size.width - inset, 0.5.dp.toPx()), 1.dp.toPx())
    }
}

private fun DrawScope.drawPiles(
    model: TableModel,
    motion: TableMotion,
    painter: PlayingCardPainter,
    colors: SolitaireColors,
    style: CardStyle,
    lifted: List<PlacedCard>,
) {
    val layout = model.layout
    val game = layout.game
    val geometry = layout.geometry
    val now = motion.frame
    val width = geometry.cardWidth.dp
    fun atRest(card: Card) = !motion.isFlying(card) && lifted.none { it.card == card }

    // The stock: its back while a card rests there, otherwise the slot with the recycle sign.
    val stock = geometry.stock.px(this)
    if (game.stock.any(::atRest)) {
        drawCardBack(painter, width, colors.isDark, stock.topLeft)
    } else {
        val shake = if (motion.refused == null) motion.shakeDp(now).dp.toPx() else 0f
        drawCardSlot(painter, width, null, colors.isDark, stock.topLeft + Offset(shake, 0f))
        drawRecycle(stock.translate(shake, 0f), colors.slot)
    }
    for (suit in Suit.entries) {
        val cell = geometry.foundation(suit).px(this)
        val top = (game.foundations[suit.ordinal] downTo 1).map { Card(suit, it) }.firstOrNull(::atRest)
        if (top == null) {
            drawCardSlot(painter, width, suit.cardSuit(), colors.isDark, cell.topLeft)
        } else {
            val press = motion.press(suit, now)?.let { Squash.lerp(SUIT_PRESS, sin(it * PI.toFloat())) }
            val stamp = motion.stamp(suit, now)?.let { 1f + STAMP_SCALE * (1f - FunfolioEasing.Overshoot.transform(it)) }
            scale(press?.scaleX ?: stamp ?: 1f, press?.scaleY ?: stamp ?: 1f, cell.bottomCenter) {
                drawPlayingCard(painter, top.face(), width, style.copy(lastMoved = top in model.lastMoved), cell.topLeft)
            }
        }
    }
    game.columns.forEachIndexed { column, pile ->
        if (pile.isEmpty || (pile.faceDown + pile.faceUp).none(::atRest)) {
            drawCardSlot(painter, width, null, colors.isDark, geometry.emptyColumn(column).px(this).topLeft)
        }
    }
    for (placed in layout.cards) {
        if (!atRest(placed.card)) continue
        val shake = if (placed.card == motion.refused) motion.shakeDp(now).dp.toPx() else 0f
        val topLeft = placed.rect.px(this).topLeft + Offset(shake, 0f)
        if (placed.faceUp) {
            drawPlayingCard(painter, placed.card.face(), width, style.copy(lastMoved = placed.card in model.lastMoved, tightIndex = placed.tight), topLeft)
        } else {
            drawCardBack(painter, width, colors.isDark, topLeft)
        }
    }
}

/** The calm marks: a 2 dp outline around each legal target, and one flash on a refused card's visible edge. */
private fun DrawScope.drawMarks(model: TableModel, motion: TableMotion, colors: SolitaireColors, marks: MarkStrokes) {
    for (target in model.targets) drawOutline(model.layout.targetRect(target).px(this), colors.mark, marks)
    val flash = motion.flashAlpha(motion.frame)
    if (flash > 0f) {
        val strip = motion.refused?.let { card ->
            model.layout.placed(card)?.strip ?: model.layout.geometry.foundation(card.suit)
        } ?: model.layout.geometry.stock
        drawOutline(strip.px(this), colors.refused.copy(alpha = flash), marks)
    }
}

private fun DrawScope.drawOutline(rect: Rect, color: Color, marks: MarkStrokes) {
    val ring = rect.inflate(1.dp.toPx())
    drawRoundRect(color, ring.topLeft, ring.size, CornerRadius(5.dp.toPx()), style = marks.outline)
}

/** Four corner ticks, 3 dp outside the card. */
private fun DrawScope.drawTicks(card: Rect, color: Color, marks: MarkStrokes) {
    val r = card.inflate(2.dp.toPx())
    val arm = 7.dp.toPx()
    for ((corner, dx, dy) in listOf(
        Triple(r.topLeft, 1f, 1f), Triple(r.topRight, -1f, 1f), Triple(r.bottomRight, -1f, -1f), Triple(r.bottomLeft, 1f, -1f),
    )) {
        drawLine(color, corner, corner + Offset(arm * dx, 0f), marks.outline.width, StrokeCap.Round)
        drawLine(color, corner, corner + Offset(0f, arm * dy), marks.outline.width, StrokeCap.Round)
    }
}

/** The canvas recycle sign: three quarters of a circle. */
private fun DrawScope.drawRecycle(slot: Rect, color: Color) {
    val r = slot.width * 0.2f
    drawArc(
        color, startAngle = 180f, sweepAngle = -270f, useCenter = false,
        topLeft = slot.center - Offset(r, r), size = Size(2 * r, 2 * r), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round),
    )
}

/** The hint, the only arrow: a 1.5 dp dashed line (6/4) with an open head, from the hinted card's index to its target. */
private fun DrawScope.drawHint(move: Move, layout: TableLayout, color: Color, marks: MarkStrokes) {
    val (from, to) = hintEnds(move, layout) ?: return
    val start = Offset(from.x.dp.toPx(), from.y.dp.toPx())
    val end = Offset(to.x.dp.toPx(), to.y.dp.toPx())
    val length = (end - start).getDistance()
    if (length <= 0f) return
    drawLine(color, start, end, marks.hintWidth, StrokeCap.Round, marks.dash)
    val along = (end - start) / length
    val side = Offset(-along.y, along.x)
    val back = end - along * 7.dp.toPx()
    val head = Path().apply {
        val a = back + side * 5.dp.toPx()
        val b = back - side * 5.dp.toPx()
        moveTo(a.x, a.y)
        lineTo(end.x, end.y)
        lineTo(b.x, b.y)
    }
    drawPath(head, color, style = marks.hintHead)
}

/** Where the hint's arrow starts and ends (dp), or null when its card is not on the table. */
internal fun hintEnds(move: Move, layout: TableLayout): Pair<Offset, Offset>? {
    val geometry = layout.geometry
    fun card(source: CardSource): Offset? = layout.run(source).firstOrNull()?.strip?.let { it.topLeft + INDEX_POINT }
    fun target(target: CardTarget): Offset = layout.targetRect(target).let { Offset(it.center.x + 4f, it.bottom - 3f) }
    return when (move) {
        Move.Draw -> geometry.stock.center to geometry.waste.center
        Move.Recycle -> geometry.waste.center to geometry.stock.center
        Move.WasteToFoundation -> {
            val top = layout.game.waste.lastOrNull() ?: return null
            card(CardSource.Waste)?.to(target(CardTarget.Foundation(top.suit)))
        }
        is Move.WasteToColumn -> card(CardSource.Waste)?.to(target(CardTarget.Column(move.column)))
        is Move.ColumnToFoundation -> {
            val column = layout.game.columns[move.column]
            val top = column.top ?: return null
            card(CardSource.Column(move.column, column.faceUp.lastIndex))?.to(target(CardTarget.Foundation(top.suit)))
        }
        is Move.ColumnToColumn ->
            card(CardSource.Column(move.from, layout.game.columns[move.from].faceUp.size - move.count))?.to(target(CardTarget.Column(move.to)))
        is Move.FoundationToColumn -> card(CardSource.Foundation(move.suit))?.to(target(CardTarget.Column(move.column)))
    }
}

private fun DrawScope.drawFlight(flight: Flight, now: Long, model: TableModel, painter: PlayingCardPainter, style: CardStyle) {
    val geometry = model.layout.geometry
    val at = flight.position(now)
    val rect = geometry.cardAt(at.x, at.y).px(this)
    val t = flight.progress(now)
    val flips = flight.fromFaceUp != flight.toFaceUp
    val faceUp = if (flips && t < 0.5f && !flight.fade) flight.fromFaceUp else flight.toFaceUp
    val squeeze = if (flips && !flight.fade) abs(cos(t * PI.toFloat())).coerceAtLeast(0.04f) else 1f
    fun DrawScope.card() {
        if (faceUp) {
            drawPlayingCard(
                painter, flight.card.face(), geometry.cardWidth.dp,
                style.copy(lastMoved = flight.card in model.lastMoved, tightIndex = model.layout.placed(flight.card)?.tight == true), rect.topLeft,
            )
        } else {
            drawCardBack(painter, geometry.cardWidth.dp, style.dark, rect.topLeft)
        }
    }
    if (flight.fade) {
        withAlpha(rect, t) { card() }
    } else {
        scale(squeeze, 1f, rect.center) { card() }
    }
}

private inline fun DrawScope.withAlpha(bounds: Rect, alpha: Float, block: DrawScope.() -> Unit) {
    val canvas = drawContext.canvas
    canvas.saveLayer(bounds.inflate(2.dp.toPx()), Paint().apply { this.alpha = alpha })
    block()
    canvas.restore()
}

private fun Rect.px(density: Density): Rect = with(density) {
    // Whole pixels keep the card outlines crisp while the cards rest.
    val x = left.dp.toPx().roundToInt().toFloat()
    val y = top.dp.toPx().roundToInt().toFloat()
    Rect(Offset(x, y), Size(width.dp.toPx(), height.dp.toPx()))
}

/** Strokes cached per density. */
internal class MarkStrokes(density: Density) {
    val outline = with(density) { Stroke(2.dp.toPx()) }
    val hintWidth = with(density) { 1.5.dp.toPx() }
    val hintHead = Stroke(hintWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val dash = with(density) { PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) }
}

private val Faces: List<CardFace> = Card.DECK.map { CardFace(Rank.entries[it.rank - 1], it.suit.cardSuit()) }

private fun Card.face(): CardFace = Faces[code]

private fun Suit.cardSuit(): CardSuit = when (this) {
    Suit.SPADES -> CardSuit.Spades
    Suit.HEARTS -> CardSuit.Hearts
    Suit.DIAMONDS -> CardSuit.Diamonds
    Suit.CLUBS -> CardSuit.Clubs
}

/**
 * Tap moves, a 300 ms press selects, 8 dp of movement drags. A press that selected can go on as
 * a drag. Nothing here decides a move: the store gets the source and the pile under it.
 */
@Composable
private fun Modifier.tableInput(model: TableModel, motion: TableMotion, actions: TableActions, density: Float): Modifier {
    val current by rememberUpdatedState(model)
    val act by rememberUpdatedState(actions)
    return pointerInput(motion, density) {
        awaitEachGesture {
            val down = awaitFirstDown()
            if (!current.interactive) return@awaitEachGesture
            val hit = current.layout.hit(down.position / density)
            val source = hit?.source()
            val slop = DRAG_SLOP_DP * density
            var outcome = withTimeoutOrNull(LONG_PRESS_MILLIS) { awaitUpOrSlop(down.id, down.position, slop) }
            var pressed = false
            if (outcome == null) {
                pressed = true
                if (source != null) act.onSelect(source)
                outcome = awaitUpOrSlop(down.id, down.position, slop)
            }
            when (outcome) {
                is Outcome.Up -> {
                    outcome.change.consume()
                    if (!pressed || source == null) tap(hit, current, act)
                }
                is Outcome.Moved -> if (source != null && current.interactive) drag(down.id, down.position, source, { current }, motion, { act }, density)
                Outcome.Cancelled -> Unit
            }
        }
    }
}

private fun tap(hit: TableHit?, model: TableModel, actions: TableActions) {
    if (model.selected != null) {
        // The next tap plays the selected card on a legal target; a tap elsewhere clears the selection.
        val target = hit?.target()
        if (target != null && target in model.targets) actions.onTarget(target) else actions.onElsewhere()
        return
    }
    val source = hit?.source()
    when {
        hit == TableHit.Stock -> actions.onStock()
        source != null && model.layout.run(source).isNotEmpty() -> actions.onTap(source)
        else -> actions.onElsewhere()
    }
}

private suspend fun AwaitPointerEventScope.drag(
    id: PointerId,
    origin: Offset,
    source: CardSource,
    model: () -> TableModel,
    motion: TableMotion,
    actions: () -> TableActions,
    density: Float,
) {
    val run = model().layout.run(source)
    if (run.isEmpty()) return
    if (model().selected != source) actions().onSelect(source)
    motion.startDrag(source)
    var dropped = false
    try {
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == id } ?: break
            motion.dragBy = change.position - origin
            val up = change.changedToUp()
            change.consume()
            if (up) {
                dropped = true
                break
            }
        }
    } finally {
        val by = motion.dragBy / density
        val layout = model().layout
        motion.release(run.associate { it.card to it.rect.topLeft + by })
        val target = if (dropped) layout.dropTarget(run.first().rect.translate(by), model().targets) else null
        if (target != null) actions().onDrop(source, target) else actions().onElsewhere()
    }
}

private sealed interface Outcome {
    class Up(val change: PointerInputChange) : Outcome
    data object Moved : Outcome
    data object Cancelled : Outcome
}

private suspend fun AwaitPointerEventScope.awaitUpOrSlop(id: PointerId, from: Offset, slop: Float): Outcome {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == id } ?: return Outcome.Cancelled
        if (change.isConsumed) return Outcome.Cancelled
        if (change.changedToUp()) return Outcome.Up(change)
        if ((change.position - from).getDistance() > slop) {
            change.consume()
            return Outcome.Moved
        }
    }
}

private fun TableHit.source(): CardSource? = when (this) {
    TableHit.Waste -> CardSource.Waste
    is TableHit.Foundation -> CardSource.Foundation(suit)
    is TableHit.FaceUp -> CardSource.Column(column, index)
    TableHit.Stock, is TableHit.Column -> null
}

private fun TableHit.target(): CardTarget? = when (this) {
    is TableHit.Foundation -> CardTarget.Foundation(suit)
    is TableHit.FaceUp -> CardTarget.Column(column)
    is TableHit.Column -> CardTarget.Column(column)
    TableHit.Stock, TableHit.Waste -> null
}

private val SUIT_PRESS = Squash.horizontal(1.08f)
private val INDEX_POINT = Offset(8f, 6f)
private const val STAMP_SCALE = 0.25f
private const val LIFT_DP = 6f
private const val LIFT_SCALE = 1.04f
private const val LIFT_SHADOW = 0.3f
private const val DRAG_SLOP_DP = 8f
private const val LONG_PRESS_MILLIS = 300L
