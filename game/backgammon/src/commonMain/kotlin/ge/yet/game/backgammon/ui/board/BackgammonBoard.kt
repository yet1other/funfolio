package ge.yet.game.backgammon.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import ge.yet.game.backgammon.component.game.BackgammonTarget
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent
import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.AnthropicSans
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import ge.yet.game.uikit.theme.TabularFigures
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** What the table shows; all of it comes from the store state. */
@Immutable
internal data class BackgammonBoardModel(
    val board: BackgammonBoard,
    val sideToMove: BackgammonSide,
    /** The picked-up checker's place, and the legal moves it has (target rings). */
    val selected: BackgammonTarget? = null,
    val targets: List<CheckerMove> = emptyList(),
    /** The previous turn's moves: their points (and the bar or tray when used) are tinted flat. */
    val lastTurn: List<CheckerMove> = emptyList(),
    val hint: CheckerMove? = null,
    /** The side to move may pick up a checker now (drag and the bar's 44 dp hit area). */
    val interactive: Boolean = false,
    /** The side to move rolled and cannot play: its waiting bar checker is ringed in the refused colour. */
    val noLegalMove: Boolean = false,
) {
    val trayTarget: Boolean get() = targets.any { it.bearsOff }
    val barActive: Boolean get() = interactive && board.bar(sideToMove) > 0

    /** The checkers on [point] (absolute): owner and count. */
    fun at(point: Int): Pair<BackgammonSide, Int>? = board.at(point)

    val tintedPoints: Set<Int> get() = lastTurn.flatMap { listOfNotNull(it.fromPoint, it.toPoint) }.toSet()
    val tintedBar: Boolean get() = lastTurn.any { it.fromBar || it.hit }
    fun tintedTray(side: BackgammonSide): Boolean = lastTurn.any { it.bearsOff && it.side == side }
}

/** One checker in flight, in board pixels. */
private data class Flight(
    val side: BackgammonSide,
    val from: Offset,
    val to: Offset,
    /** The checker turns into a slab at the end (bear-off). */
    val toSlab: Rect?,
    /** A hit blot flips from [to] to its bar slot. */
    val blot: Pair<Offset, Offset>?,
    val move: CheckerMove,
)

/**
 * The whole table in one Canvas: both trays with their slabs, the field, the
 * folded points with their creases, the bar, the checkers (counts over the
 * per-point limit), the flat last-move tint, the selection ticks, the target
 * rings, the hint and the drag preview. Tap-tap and drag both report
 * [BackgammonTarget]s; legality is the store's job.
 */
@Composable
internal fun BackgammonBoardCanvas(
    model: BackgammonBoardModel,
    geometry: BoardGeometry,
    colors: BackgammonColors,
    event: BackgammonVisualEvent?,
    reducedMotion: Boolean,
    onTap: (BackgammonTarget) -> Unit,
    onDrop: (from: BackgammonTarget, to: BackgammonTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val cache = remember(geometry) { BoardDrawCache(geometry) }
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val countStyle = remember(geometry, density.fontScale) {
        // round(d × 0.46) sp at the board's own size: the board keeps its size at 200% type, so does the count.
        val sizeSp = (geometry.checker / geometry.density * 0.46f).roundToInt() / density.fontScale
        TextStyle(fontFamily = AnthropicSans, fontSize = sizeSp.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TabularFigures)
    }

    // Motion, keyed by event id so each event plays once.
    val slide = remember { Animatable(1f) }
    val land = remember { Animatable(1f) }
    val flip = remember { Animatable(1f) }
    val refusal = remember { Animatable(1f) }
    val lift = remember { Animatable(1f) }
    var flight by remember { mutableStateOf<Flight?>(null) }
    var refusedAt by remember { mutableStateOf<Rect?>(null) }
    var returning by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var dropPoint by remember { mutableStateOf(Offset.Unspecified) }
    val latestModel by rememberUpdatedState(model)

    LaunchedEffect(event?.id, reducedMotion) {
        flight = null
        slide.snapTo(1f); land.snapTo(1f); flip.snapTo(1f); refusal.snapTo(1f)
        if (event == null) return@LaunchedEffect
        suspend fun fly(move: CheckerMove, millis: Int) =
            flyImpl(move, millis, geometry, latestModel, reducedMotion, slide, land, flip) { flight = it }
        when (event) {
            is BackgammonVisualEvent.Moved -> fly(event.move, MotionTokens.Snap.durationMillis)
            is BackgammonVisualEvent.Hit -> fly(event.move, MotionTokens.Snap.durationMillis)
            is BackgammonVisualEvent.Entered -> fly(event.move, MotionTokens.Snap.durationMillis)
            is BackgammonVisualEvent.BorneOff -> fly(event.move, MotionTokens.Drop.durationMillis)
            is BackgammonVisualEvent.Won -> event.move?.let { fly(it, WIN_LANDING_MILLIS) }
            is BackgammonVisualEvent.Refused -> {
                val m = latestModel
                refusedAt = targetRect(geometry, m, event.target)
                val source = event.from?.let { sourceCenter(geometry, m, it) }
                if (!reducedMotion && dropPoint != Offset.Unspecified && source != null) {
                    returning = dropPoint to source
                }
                dropPoint = Offset.Unspecified
                refusal.snapTo(0f)
                coroutineScope {
                    launch { refusal.animateTo(1f, MotionTokens.Merge.spec(reducedMotion)) }
                    if (returning != null) {
                        slide.snapTo(0f)
                        slide.animateTo(1f, MotionTokens.Snap.spec(false))
                    }
                }
                returning = null
                refusedAt = null
            }
            else -> Unit
        }
    }

    LaunchedEffect(model.selected) {
        if (model.selected == null || reducedMotion) {
            lift.snapTo(if (model.selected == null) 1f else SELECT_SCALE)
        } else {
            lift.snapTo(1f)
            lift.animateTo(SELECT_SCALE, MotionTokens.Snap.spec(false))
        }
    }

    var dragFrom by remember { mutableStateOf<BackgammonTarget?>(null) }
    var dragAt by remember { mutableStateOf(Offset.Zero) }
    val latestTap by rememberUpdatedState(onTap)
    val latestDrop by rememberUpdatedState(onDrop)
    val liftPx = DRAG_LIFT_DP * density.density

    Canvas(
        modifier = modifier.pointerInput(geometry) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val m = latestModel
                val from = geometry.targetAt(down.position, if (m.trayTarget) m.sideToMove else null, m.barActive)
                    ?: return@awaitEachGesture
                val slop = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                if (slop == null) {
                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                    if (up == null || up.changedToUp()) latestTap(from)
                    return@awaitEachGesture
                }
                if (!canDrag(latestModel, from)) return@awaitEachGesture
                dragFrom = from
                dragAt = slop.position
                drag(slop.id) { change ->
                    dragAt = change.position
                    change.consume()
                }
                val now = latestModel
                val target = geometry.targetAt(dragAt, if (now.trayTarget || legalFrom(now, from).any { it.bearsOff }) now.sideToMove else null, false)
                dropPoint = dragAt
                dragFrom = null
                if (target == null || target == from) {
                    dropPoint = Offset.Unspecified
                } else {
                    latestDrop(from, target)
                }
            }
        },
    ) {
        val current = flight
        val flying = current != null
        drawTrays(geometry, model, colors, cache, hideSlab = if (flying && current.toSlab != null) current.side else null)
        drawField(geometry, model, colors, cache)
        drawPointCheckers(geometry, model, colors, cache, measurer, countStyle, hide = if (flying) current else null, liftScale = lift.value, dragFrom = dragFrom)
        drawBarCheckers(geometry, model, colors, cache, hideBlotOf = if (flying && current.blot != null) current.side.opponent else null, dragFrom = dragFrom)
        model.selected?.let { drawSelection(geometry, model, it, colors, cache, lift.value) }
        drawTargets(geometry, model, colors, cache)
        if (model.noLegalMove && model.board.bar(model.sideToMove) > 0) {
            val top = geometry.barSlot(model.sideToMove, minOf(model.board.bar(model.sideToMove), geometry.barPerSide) - 1)
            drawCircle(colors.refused, geometry.barChecker / 2f + 3f * geometry.density, top, style = cache.refusedRing)
        }
        model.hint?.let { drawHint(geometry, model, it, colors.mark, cache) }

        // Refused: the target pulses once (scale 1.04) inside a refused ring.
        refusedAt?.let { rect ->
            val t = refusal.value
            if (t < 1f) {
                val pulse = 1f + 0.04f * kotlin.math.sin(t * PI.toFloat())
                scale(pulse, pulse, pivot = rect.center) {
                    drawRoundRect(
                        colors.refused.copy(alpha = 1f - t * t),
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = CornerRadius(cache.corner),
                        style = cache.refusedRing,
                    )
                }
            }
        }
        returning?.let { (from, to) ->
            if (slide.value < 1f) {
                val side = model.sideToMove
                drawChecker(side, lerp(from, to, slide.value), geometry.checker, colors, cache)
            }
        }

        // The checker in flight, and a hit blot flipping to the bar.
        if (flying) {
            val f = current!!
            if (reducedMotion) {
                // Reduced motion: no travel; the checker fades in where it lands.
                val alpha = slide.value
                if (f.toSlab != null) {
                    drawSlab(f.side, f.toSlab, colors, cache, alpha)
                } else {
                    drawChecker(f.side, f.to, geometry.checker, colors, cache, alpha = alpha)
                }
                f.blot?.let { (_, barAt) -> drawChecker(f.side.opponent, barAt, geometry.barChecker, colors, cache, alpha = flip.value) }
            } else {
                f.blot?.let { (at, barAt) ->
                    val t = flip.value
                    // The blot flips over (its width folds and opens) on its way to the bar.
                    drawChecker(f.side.opponent, lerp(at, barAt, t), lerpF(geometry.checker, geometry.barChecker, t), colors, cache, scaleX = abs(cos(t * PI.toFloat())).coerceAtLeast(0.08f))
                }
                val at = lerp(f.from, f.to, slide.value)
                if (f.toSlab != null && slide.value > 0.7f) {
                    // The checker narrows into its slab as it lands in the tray.
                    val k = (slide.value - 0.7f) / 0.3f
                    drawChecker(f.side, at, geometry.checker, colors, cache, scaleX = lerpF(1f, f.toSlab.width / geometry.checker, k), alpha = 1f - k)
                    drawSlab(f.side, f.toSlab, colors, cache, k)
                } else {
                    val landing = if (slide.value >= 1f) 1f + (SELECT_SCALE - 1f) * (1f - land.value) else 1f
                    drawChecker(f.side, at, geometry.checker * landing, colors, cache)
                }
            }
        }

        // Drag preview: the checker lifted above the finger at 1.15, the place under the finger dashed.
        dragFrom?.let { from ->
            val m = model
            val trayFor = if (legalFrom(m, from).any { it.bearsOff }) m.sideToMove else null
            geometry.targetAt(dragAt, trayFor, false)?.let { over ->
                targetRect(geometry, m, over)?.let { rect ->
                    drawRoundRect(colors.mark, rect.topLeft, rect.size, CornerRadius(cache.corner), style = cache.dashed)
                }
            }
            val center = dragAt - Offset(0f, liftPx)
            drawChecker(m.sideToMove, center, geometry.checker * DRAG_SCALE, colors, cache)
        }
    }
}

/** Launches the flight of [move] (already applied to the model) over [millis]. */
private suspend fun flyImpl(
    move: CheckerMove,
    millis: Int,
    geometry: BoardGeometry,
    model: BackgammonBoardModel,
    reducedMotion: Boolean,
    slide: Animatable<Float, *>,
    land: Animatable<Float, *>,
    flip: Animatable<Float, *>,
    setFlight: (Flight?) -> Unit,
) {
    val board = model.board
    val side = move.side
    val fromPoint = move.fromPoint
    val toPoint = move.toPoint
    val from = if (fromPoint == null) geometry.barSlot(side, board.bar(side)) else geometry.slot(fromPoint, countOf(board, fromPoint, side))
    val slab = if (toPoint == null) geometry.slab(side, board.off(side) - 1) else null
    val to = if (toPoint == null) slab!!.center else geometry.slot(toPoint, countOf(board, toPoint, side) - 1)
    val blot = if (move.hit && toPoint != null) {
        geometry.slot(toPoint, 0) to geometry.barSlot(side.opponent, board.bar(side.opponent) - 1)
    } else {
        null
    }
    setFlight(Flight(side, from, to, slab, blot, move))
    slide.snapTo(0f)
    land.snapTo(0f)
    flip.snapTo(if (blot != null) 0f else 1f)
    coroutineScope {
        if (reducedMotion) {
            launch { slide.animateTo(1f, MotionTokens.Snap.spec(true)) }
            launch { land.snapTo(1f) }
            if (blot != null) launch { flip.animateTo(1f, MotionTokens.Clear.spec(true)) }
        } else {
            val spec = when (millis) {
                WIN_LANDING_MILLIS -> MotionTokens.Combo.spec<Float>(false, WIN_LANDING_MILLIS)
                MotionTokens.Drop.durationMillis -> MotionTokens.Drop.spec(false)
                else -> MotionTokens.Snap.spec(false)
            }
            launch {
                slide.animateTo(1f, spec)
                land.animateTo(1f, MotionTokens.Drop.spec(false))
            }
            if (blot != null) launch { flip.animateTo(1f, MotionTokens.Clear.spec(false)) }
        }
    }
    setFlight(null)
}

private fun countOf(board: BackgammonBoard, point: Int, side: BackgammonSide): Int =
    board.at(point)?.takeIf { it.first == side }?.second ?: 0

/** The moves of the checker on [from] among the legal ones the model knows. */
private fun legalFrom(model: BackgammonBoardModel, from: BackgammonTarget): List<CheckerMove> =
    if (model.selected == from) model.targets else emptyList()

private fun canDrag(model: BackgammonBoardModel, from: BackgammonTarget): Boolean {
    if (!model.interactive) return false
    return when (from) {
        is BackgammonTarget.Point -> model.at(from.point)?.first == model.sideToMove
        BackgammonTarget.Bar -> model.board.bar(model.sideToMove) > 0
        BackgammonTarget.Tray -> false
    }
}

/** The centre of the top checker a move of [source] would pick up. */
private fun sourceCenter(geometry: BoardGeometry, model: BackgammonBoardModel, source: BackgammonTarget): Offset? = when (source) {
    is BackgammonTarget.Point -> model.at(source.point)?.let { (_, n) -> geometry.slot(source.point, minOf(n, geometry.perPoint) - 1) }
    BackgammonTarget.Bar -> geometry.barSlot(model.sideToMove, (model.board.bar(model.sideToMove) - 1).coerceAtLeast(0))
    BackgammonTarget.Tray -> null
}

/** The outline of a place on the table: a point's row or column, the bar band or the tray. */
private fun targetRect(geometry: BoardGeometry, model: BackgammonBoardModel, target: BackgammonTarget): Rect? = when (target) {
    is BackgammonTarget.Point -> geometry.pointRect(target.point).deflate(geometry.density)
    BackgammonTarget.Bar -> geometry.bar
    BackgammonTarget.Tray -> geometry.trayRing(model.sideToMove)
}

/** Strokes, dash effects and the folded-point paths for one geometry, built once. */
internal class BoardDrawCache(val geometry: BoardGeometry) {
    private val dp = geometry.density
    val corner = 4f * dp
    val trayCorner = 6f * dp
    val slabCorner = FunfolioShapeTokens.xs.value * dp
    val hairline = 1f * dp
    val trayBorder = Stroke(width = 1f * dp)
    val ring = Stroke(width = 1.5f * dp)
    val markRing = Stroke(width = 1.5f * dp)
    val refusedRing = Stroke(width = 2f * dp)
    val tick = Stroke(width = 2f * dp, join = StrokeJoin.Miter, cap = StrokeCap.Butt)
    val tickLeg = 7f * dp
    val tickInset = 3f * dp
    val slabOutline = Stroke(width = 1.5f * dp)
    val dashed = Stroke(width = 1.5f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * dp, 3f * dp)))
    val hintEffect = PathEffect.dashPathEffect(floatArrayOf(6f * dp, 4f * dp))
    val hintLine = 1.5f * dp
    val headSize = geometry.checker * 0.32f
    val whiteOutline = mutableMapOf<Float, Stroke>()

    /** Each point's triangle, its folded (shaded) half and its crease, by absolute point. */
    val triangles: Array<Path> = Array(25) { Path() }
    val shades: Array<Path> = Array(25) { Path() }
    val creases: Array<Pair<Offset, Offset>> = Array(25) { Offset.Zero to Offset.Zero }

    init {
        for (point in 1..24) {
            val t = geometry.triangle(point)
            triangles[point].apply {
                moveTo(t.baseA.x, t.baseA.y); lineTo(t.apex.x, t.apex.y); lineTo(t.baseB.x, t.baseB.y); close()
            }
            shades[point].apply {
                moveTo(t.baseMid.x, t.baseMid.y); lineTo(t.apex.x, t.apex.y); lineTo(t.baseB.x, t.baseB.y); close()
            }
            creases[point] = t.baseMid to t.apex
        }
    }

    fun outline(widthDp: Float): Stroke = whiteOutline.getOrPut(widthDp) { Stroke(width = widthDp * dp) }
}

private fun DrawScope.drawTrays(geometry: BoardGeometry, model: BackgammonBoardModel, colors: BackgammonColors, cache: BoardDrawCache, hideSlab: BackgammonSide?) {
    for (side in BackgammonSide.entries) {
        val tray = geometry.tray(side)
        val fill = if (model.tintedTray(side)) colors.fieldTint else colors.field
        drawRoundRect(fill, tray.topLeft, tray.size, CornerRadius(cache.trayCorner))
        drawRoundRect(colors.trayBorder, tray.topLeft, tray.size, CornerRadius(cache.trayCorner), style = cache.trayBorder)
        val off = model.board.off(side)
        val shown = if (hideSlab == side) off - 1 else off
        for (i in 0 until shown) drawSlab(side, geometry.slab(side, i), colors, cache)
    }
}

private fun DrawScope.drawSlab(side: BackgammonSide, rect: Rect, colors: BackgammonColors, cache: BoardDrawCache, alpha: Float = 1f) {
    val radius = CornerRadius(minOf(cache.slabCorner, rect.width / 2f, rect.height / 2f))
    if (side == BackgammonSide.WHITE) {
        drawRoundRect(colors.whiteFill, rect.topLeft, rect.size, radius, alpha = alpha)
        val inset = cache.slabOutline.width / 2f
        drawRoundRect(
            colors.whiteOutline,
            rect.topLeft + Offset(inset, inset),
            Size(rect.width - inset * 2, rect.height - inset * 2),
            radius,
            style = cache.slabOutline,
            alpha = alpha,
        )
    } else {
        drawRoundRect(colors.blackFill, rect.topLeft, rect.size, radius, alpha = alpha)
    }
}

private fun DrawScope.drawField(geometry: BoardGeometry, model: BackgammonBoardModel, colors: BackgammonColors, cache: BoardDrawCache) {
    val field = geometry.fieldRect
    drawRoundRect(colors.field, field.topLeft, field.size, CornerRadius(cache.corner))
    val tinted = model.tintedPoints
    for (point in 1..24) {
        val a = geometry.isPointA(point)
        val fill = when {
            point in tinted && a -> colors.pointATint
            point in tinted -> colors.pointBTint
            a -> colors.pointA
            else -> colors.pointB
        }
        drawPath(cache.triangles[point], fill)
        drawPath(cache.shades[point], colors.shade)
        val (start, end) = cache.creases[point]
        drawLine(colors.crease, start, end, cache.hairline)
    }
    val bar = geometry.bar
    drawRect(if (model.tintedBar) colors.pointBTint else colors.pointB, bar.topLeft, bar.size)
    if (!geometry.landscape) {
        // The centre spine: the fold between the two columns.
        val x = field.center.x
        drawLine(colors.crease, Offset(x, field.top), Offset(x, field.bottom), cache.hairline)
    }
}

private fun DrawScope.drawPointCheckers(
    geometry: BoardGeometry,
    model: BackgammonBoardModel,
    colors: BackgammonColors,
    cache: BoardDrawCache,
    measurer: TextMeasurer,
    countStyle: TextStyle,
    hide: Flight?,
    liftScale: Float,
    dragFrom: BackgammonTarget?,
) {
    val selectedPoint = (model.selected as? BackgammonTarget.Point)?.point
    val draggedPoint = (dragFrom as? BackgammonTarget.Point)?.point
    for (point in 1..24) {
        val (side, total) = model.at(point) ?: continue
        var n = total
        // The checker in flight is drawn by the flight, not on its landing point.
        if (hide != null && hide.toSlab == null && hide.move.toPoint == point && hide.side == side) n -= 1
        if (point == draggedPoint) n -= 1
        if (n <= 0) continue
        val visible = minOf(n, geometry.perPoint)
        for (k in 0 until visible) {
            if (point == selectedPoint && k == visible - 1 && point != draggedPoint) continue
            val count = if (n > geometry.perPoint && k == visible - 1) n else 0
            drawChecker(side, geometry.slot(point, k), geometry.checker, colors, cache, count = count, measurer = measurer, countStyle = countStyle)
        }
    }
    if (selectedPoint != null && selectedPoint != draggedPoint) {
        val (side, n) = model.at(selectedPoint) ?: return
        val k = minOf(n, geometry.perPoint) - 1
        val count = if (n > geometry.perPoint) n else 0
        drawChecker(side, geometry.slot(selectedPoint, k), geometry.checker * liftScale, colors, cache, count = count, measurer = measurer, countStyle = countStyle)
    }
}

private fun DrawScope.drawBarCheckers(
    geometry: BoardGeometry,
    model: BackgammonBoardModel,
    colors: BackgammonColors,
    cache: BoardDrawCache,
    hideBlotOf: BackgammonSide?,
    dragFrom: BackgammonTarget?,
) {
    for (side in BackgammonSide.entries) {
        var n = model.board.bar(side)
        if (side == hideBlotOf) n -= 1
        if (dragFrom == BackgammonTarget.Bar && side == model.sideToMove) n -= 1
        val visible = minOf(n, geometry.barPerSide)
        for (k in 0 until visible) {
            drawChecker(side, geometry.barSlot(side, k), geometry.barChecker, colors, cache)
        }
    }
}

/** The White checker (Ivory, NearBlack outline, `Dot`) or the Black one (`Ring`), with an optional stack count. */
internal fun DrawScope.drawChecker(
    side: BackgammonSide,
    center: Offset,
    diameter: Float,
    colors: BackgammonColors,
    cache: BoardDrawCache,
    alpha: Float = 1f,
    scaleX: Float = 1f,
    count: Int = 0,
    measurer: TextMeasurer? = null,
    countStyle: TextStyle? = null,
) {
    val r = diameter / 2f
    val draw: DrawScope.() -> Unit = {
        if (side == BackgammonSide.WHITE) {
            drawCircle(colors.whiteFill, r, center, alpha = alpha)
            val stroke = cache.outline(colors.whiteOutlineDp)
            drawCircle(colors.whiteOutline, r - stroke.width / 2f, center, alpha = alpha, style = stroke)
            if (count == 0) drawCircle(colors.whiteMark, diameter * DOT_FRACTION / 2f, center, alpha = alpha)
        } else {
            drawCircle(colors.blackFill, r, center, alpha = alpha)
            drawCircle(colors.blackMark, diameter * RING_FRACTION / 2f, center, alpha = alpha, style = cache.markRing)
        }
        if (count > 0 && measurer != null && countStyle != null) {
            val fill = if (side == BackgammonSide.WHITE) colors.whiteFill else colors.blackFill
            drawCircle(fill, diameter * COUNT_DISC_FRACTION / 2f, center, alpha = alpha)
            val ink = if (side == BackgammonSide.WHITE) colors.whiteCountInk else colors.blackCountInk
            val layout = measurer.measure(count.toString(), countStyle.copy(color = ink))
            drawText(layout, topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f), alpha = alpha)
        }
    }
    if (scaleX != 1f) scale(scaleX, 1f, pivot = center) { draw() } else draw()
}

/** Four 2 dp mark-ink corner ticks around the lifted top checker. */
private fun DrawScope.drawSelection(geometry: BoardGeometry, model: BackgammonBoardModel, selected: BackgammonTarget, colors: BackgammonColors, cache: BoardDrawCache, lift: Float) {
    val center = sourceCenter(geometry, model, selected) ?: return
    val size = (if (selected == BackgammonTarget.Bar) geometry.barChecker else geometry.checker) * lift
    val half = size / 2f + cache.tickInset
    val l = cache.tickLeg
    val left = center.x - half
    val top = center.y - half
    val right = center.x + half
    val bottom = center.y + half
    val ticks = Path().apply {
        moveTo(left, top + l); lineTo(left, top); lineTo(left + l, top)
        moveTo(right - l, top); lineTo(right, top); lineTo(right, top + l)
        moveTo(right, bottom - l); lineTo(right, bottom); lineTo(right - l, bottom)
        moveTo(left + l, bottom); lineTo(left, bottom); lineTo(left, bottom - l)
    }
    drawPath(ticks, colors.mark, style = cache.tick)
}

/** The landing slot of [move]: on top of its own stack, or on the blot it hits. */
private fun landingSlot(geometry: BoardGeometry, model: BackgammonBoardModel, move: CheckerMove): Offset? {
    val to = move.toPoint ?: return null
    val k = model.at(to)?.let { (side, n) -> if (side == move.side) n else 0 } ?: 0
    return geometry.slot(to, k)
}

/** Legal targets: a thin 1.5 dp ring of diameter d where the checker would land; a ring around the tray for bear-off. */
private fun DrawScope.drawTargets(geometry: BoardGeometry, model: BackgammonBoardModel, colors: BackgammonColors, cache: BoardDrawCache) {
    for (move in model.targets) {
        if (move.bearsOff) {
            val ring = geometry.trayRing(move.side)
            drawRoundRect(colors.mark, ring.topLeft, ring.size, CornerRadius(cache.trayCorner + 2f * geometry.density), style = cache.ring)
        } else {
            landingSlot(geometry, model, move)?.let { drawCircle(colors.mark, geometry.checker / 2f - cache.ring.width / 2f, it, style = cache.ring) }
        }
    }
}

/** The hint: the only arrow. A 1.5 dp dashed (6/4) line with an open head, from the checker to its target. */
private fun DrawScope.drawHint(geometry: BoardGeometry, model: BackgammonBoardModel, move: CheckerMove, color: Color, cache: BoardDrawCache) {
    val start = sourceCenter(geometry, model, if (move.fromBar) BackgammonTarget.Bar else BackgammonTarget.Point(move.fromPoint!!)) ?: return
    val target = landingSlot(geometry, model, move) ?: geometry.tray(move.side).center
    val dx = target.x - start.x
    val dy = target.y - start.y
    val length = sqrt(dx * dx + dy * dy)
    if (length < 1f) return
    val u = Offset(dx / length, dy / length)
    val tip = target - u * (geometry.checker * 0.3f)
    drawLine(color, start, tip, cache.hintLine, StrokeCap.Round, cache.hintEffect)
    val h = cache.headSize
    val n = Offset(-u.y, u.x)
    val head = Path().apply {
        moveTo(tip.x - u.x * h - n.x * h * 0.7f, tip.y - u.y * h - n.y * h * 0.7f)
        lineTo(tip.x, tip.y)
        lineTo(tip.x - u.x * h + n.x * h * 0.7f, tip.y - u.y * h + n.y * h * 0.7f)
    }
    drawPath(head, color, style = Stroke(width = cache.hintLine, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun lerp(a: Offset, b: Offset, t: Float): Offset = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/** Dot mark 0.22 d; Ring mark at 0.36 d (radius), so 0.72 d across; count disc 0.62 d. */
private const val DOT_FRACTION = 0.22f
private const val RING_FRACTION = 0.72f
private const val COUNT_DISC_FRACTION = 0.62f
private const val SELECT_SCALE = 1.06f
private const val DRAG_SCALE = 1.15f
private const val DRAG_LIFT_DP = 40f

/** The last checker of a won game lands over `combo` 600 ms. */
private const val WIN_LANDING_MILLIS = 600
