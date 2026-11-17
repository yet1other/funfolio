package ge.yet.game.checkers.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import ge.yet.game.checkers.component.game.CheckersVisualEvent
import ge.yet.game.checkers.domain.model.CheckersPly
import ge.yet.game.checkers.domain.rules.CheckersMove
import ge.yet.game.checkers.domain.rules.CheckersPiece
import ge.yet.game.checkers.domain.rules.CheckersSquare
import ge.yet.game.checkers.ui.piece.DiscStyle
import ge.yet.game.checkers.ui.piece.drawDisc
import ge.yet.game.uikit.theme.AnthropicSans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** What the board shows; all of it comes from the store state. */
internal data class CheckersBoardModel(
    val pieces: List<CheckersPiece?>,
    val selected: Int? = null,
    val steps: List<CheckersMove> = emptyList(),
    val path: List<Int> = emptyList(),
    val landings: List<Int> = emptyList(),
    val mustCapture: Set<Int> = emptySet(),
    val lastPly: CheckersPly? = null,
    val hint: CheckersMove? = null,
    val event: CheckersVisualEvent? = null,
)

/** Timing of the capture run (ms): the thread tightens, then one jump per [JUMP], then the discs lift off. */
internal object StitchTimeline {
    const val TIGHTEN = 160f
    const val JUMP = 180f
    const val STEP = 160f
    const val LIFT = 280f
    const val STAGGER = 60f
    const val KING_DROP = 180f

    fun total(ply: CheckersPly): Float {
        val n = ply.move.captured.size
        val run = if (n == 0) STEP else TIGHTEN + n * JUMP + (n - 1) * STAGGER + LIFT
        return run + if (ply.move.promotes) KING_DROP else 0f
    }

    /** Where the moving disc is at [t] ms: index of the segment and progress within it. */
    fun runProgress(ply: CheckersPly, t: Float): Pair<Int, Float> {
        val n = ply.move.captured.size
        if (n == 0) return 0 to (t / STEP).coerceIn(0f, 1f)
        val run = (t - TIGHTEN).coerceAtLeast(0f)
        val segment = (run / JUMP).toInt().coerceAtMost(n - 1)
        val within = ((run - segment * JUMP) / JUMP).coerceIn(0f, 1f)
        return if (run >= n * JUMP) (n - 1) to 1f else segment to within
    }

    fun arrival(ply: CheckersPly): Float {
        val n = ply.move.captured.size
        return if (n == 0) STEP else TIGHTEN + n * JUMP
    }
}

/**
 * The whole board in one Canvas: cells, margin coordinates, the sewn thread of
 * the last move, discs, the must-capture rings, legal
 * step dots, landing knots, the stitch path being built and its capture run.
 * Input reports taps and the squares a drag passes through; legality is the
 * store's job.
 */
@Composable
internal fun CheckersBoard(
    model: CheckersBoardModel,
    geometry: BoardGeometry,
    colors: CheckersBoardColors,
    reducedMotion: Boolean,
    canDrag: (Int) -> Boolean,
    onTap: (Int) -> Unit,
    onDrag: (from: Int, through: List<Int>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val disc = remember(geometry.cell, density.density, colors) { DiscStyle(geometry.cell, density.density, colors) }
    val cache = remember(geometry.cell, density.density) { StitchCache(geometry.cell, density.density) }
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val labelStyle = remember(colors) { TextStyle(fontFamily = AnthropicSans, fontSize = 10.sp, color = colors.coordinates) }
    val labels = remember(geometry, labelStyle, measurer) {
        Labels(List(8) { measurer.measure(('a' + it).toString(), labelStyle) }, List(8) { measurer.measure(('1' + it).toString(), labelStyle) })
    }

    val run = remember { Animatable(Float.MAX_VALUE) }
    val nudge = remember { Animatable(1f) }
    val pulse = remember { Animatable(1f) }
    var nudgeFrom by remember { mutableIntStateOf(-1) }
    var nudgeToward by remember { mutableIntStateOf(-1) }
    val event = model.event
    val played = rememberPlayedEvent()

    LaunchedEffect(event?.id, reducedMotion) {
        // A recreated board shows the settled position instead of replaying the last event.
        if (event == null || !played.claim(event.id)) {
            run.snapTo(Float.MAX_VALUE)
            return@LaunchedEffect
        }
        when (event) {
            is CheckersVisualEvent.Moved -> {
                val total = StitchTimeline.total(event.ply)
                if (reducedMotion) {
                    run.snapTo(Float.MAX_VALUE)
                } else {
                    run.snapTo(0f)
                    run.animateTo(total, tween(total.toInt(), easing = LinearEasing))
                    run.snapTo(Float.MAX_VALUE)
                }
            }
            is CheckersVisualEvent.Blocked -> {
                nudgeFrom = event.from
                nudgeToward = event.toward ?: -1
                if (!reducedMotion) {
                    nudge.snapTo(0f)
                    if (event.mustCapture) pulse.snapTo(0f)
                    nudge.animateTo(1f, tween(NUDGE_MILLIS, easing = LinearEasing))
                }
                if (event.mustCapture && !reducedMotion) pulse.animateTo(1f, tween(PULSE_MILLIS, easing = LinearEasing))
            }
            else -> run.snapTo(Float.MAX_VALUE)
        }
    }

    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragAt by remember { mutableStateOf(Offset.Zero) }
    val dragThrough = remember { mutableStateListOf<Int>() }
    val latestCanDrag by rememberUpdatedState(canDrag)
    val latestTap by rememberUpdatedState(onTap)
    val latestDrag by rememberUpdatedState(onDrag)

    Canvas(
        modifier = modifier.pointerInput(geometry) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val from = geometry.squareAt(down.position) ?: return@awaitEachGesture
                val slop = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                if (slop == null) {
                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                    if (up == null || up.changedToUp()) latestTap(from)
                    return@awaitEachGesture
                }
                if (!latestCanDrag(from)) return@awaitEachGesture
                dragFrom = from
                dragAt = slop.position
                dragThrough.clear()
                drag(slop.id) { change ->
                    dragAt = change.position
                    geometry.squareAt(change.position)?.let { square ->
                        if (square != from && CheckersSquare.isDark(square) && dragThrough.lastOrNull() != square) dragThrough += square
                    }
                    change.consume()
                }
                val through = dragThrough.toList()
                dragFrom = -1
                dragThrough.clear()
                if (through.isNotEmpty()) latestDrag(from, through)
            }
        },
    ) {
        drawCells(geometry, colors, cache)
        drawCoordinates(geometry, labels, cache)

        val moved = event as? CheckersVisualEvent.Moved
        val t = run.value
        val animating = moved != null && t < StitchTimeline.total(moved.ply)

        // The last move: its from and to cells tinted, also while it animates (the run draws over them).
        model.lastPly?.let { ply -> drawLastMove(geometry, ply.move, colors) }
        model.selected?.let { drawSelection(geometry, it, colors.selection, cache) }

        // Discs.
        val ply = moved?.ply
        for (square in 0 until 64) {
            val piece = model.pieces[square] ?: continue
            if (square == dragFrom) continue
            if (animating && ply != null && square == ply.move.to) continue
            var center = geometry.cellCenter(square)
            if (square == nudgeFrom && nudge.value < 1f && nudgeToward >= 0) {
                val dir = direction(center, geometry.cellCenter(nudgeToward))
                // 80 ms out (tap), 160 ms back (snap): a triangle over the 240 ms nudge.
                val k = if (nudge.value < 1f / 3f) nudge.value * 3f else (1f - nudge.value) * 1.5f
                center += dir * (cache.nudge * k)
            }
            val lifted = if (square == model.selected || square == model.path.firstOrNull()) LIFT_SCALE else 1f
            drawDisc(piece, center, colors, disc, scale = lifted)
        }

        if (animating && ply != null) drawCaptureRun(geometry, ply, t, colors, disc, cache)

        // Must-capture: a thin solid ring of 18.5 units around each disc; it pulses ×1.1 once, only when a step is refused.
        val ringScale = if (pulse.value < 1f) 1f + 0.1f * sin(pulse.value * PI.toFloat()) else 1f
        // While a path is built the rings give way to the stitch (canvas `path`).
        for (square in model.mustCapture.takeIf { model.path.isEmpty() }.orEmpty()) {
            val piece = model.pieces[square] ?: continue
            val center = geometry.cellCenter(square) + Offset(0f, if (piece.king) disc.kingShift else 0f)
            drawCircle(colors.selection, disc.mustRadius * ringScale, center, style = disc.mustRing)
        }

        // A refused step (canvas `must`): a Crimson dashed line from the disc toward the cell it tried.
        (event as? CheckersVisualEvent.Blocked)?.toward?.let { toward ->
            drawLine(colors.check, geometry.cellCenter(event.from), geometry.cellCenter(toward), cache.refused.width, StrokeCap.Round, cache.refused.pathEffect)
        }

        // Legal steps: a small solid dot, 18% of the cell. No motion.
        for (step in model.steps) {
            drawCircle(colors.dot, geometry.cell * DOT_FRACTION / 2f, geometry.cellCenter(step.to))
        }
        // The stitch path being built, then a knot outline on each possible next landing (no lines to them).
        if (model.path.size > 1) drawStitch(geometry, model.path, model.pieces, colors.selection, cache)
        if (model.path.isNotEmpty()) {
            for (landing in model.landings) {
                drawCircle(colors.selection, cache.nextKnot, geometry.cellCenter(landing), style = cache.knotOutline)
            }
        }
        // Hint: the only line with an arrowhead, one thin dashed thread; the next tap clears it.
        model.hint?.let { drawHint(geometry, it.path, colors.selection, cache) }

        if (dragFrom >= 0) {
            model.pieces[dragFrom]?.let { piece ->
                drawDisc(piece, dragAt - Offset(0f, cache.dragLift), colors, disc, scale = DRAG_SCALE)
            }
        }
    }
}

/**
 * Strokes and dash effects for one cell size, built once. Sizes follow the
 * canvas stitch path (CheckersBoard.dc.html, variant `path`), in dp.
 */
internal class StitchCache(cell: Float, density: Float) {
    private val unit = cell / 40f
    val radius = 4f * density
    val coordinateLine = 14f * density
    private val threadWidth = maxOf(2f * density, cell * 0.05f)

    /** The sewn thread of the last move and of a tightened path: solid. */
    val thread = Stroke(width = threadWidth, cap = StrokeCap.Round)

    /** The thread while a path is built: dashed 7/5. */
    val dashedThread = Stroke(width = threadWidth, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f * density, 5f * density)))

    /** A dashed loop around each jumped disc: radius 0.42 cell, 2 dp, dashed 4/4. */
    val loopRadius = cell * 0.42f
    val loop = Stroke(width = 2f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * density, 4f * density)))

    /** A reached landing: a filled knot of 0.14 cell. */
    val knot = cell * 0.14f

    /** A possible next landing: a thin solid knot ring of 0.2 cell, 1.5 dp. */
    val nextKnot = cell * 0.2f
    val knotOutline = Stroke(width = 1.5f * density)

    /** The hint: one 1.5 dp thread dashed 6/4, an open head 0.22 cell short of the last landing. */
    val hint = Stroke(width = 1.5f * density, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * density, 4f * density)))
    val headGap = cell * 0.22f
    val headSize = cell * 0.16f

    /** A refused step: 2.4 dp, dashed 2/4. */
    val refused = Stroke(width = 2.4f * density, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * density, 4f * density)))

    /** Selection: four corner ticks 3 units in, 8 long, 2.6 wide, mitred (as Chess). */
    val tickInset = 3f * unit
    val tickLength = 8f * unit
    val tickStroke = Stroke(width = 2.6f * unit, join = StrokeJoin.Miter, cap = StrokeCap.Butt)

    val nudge = 4f * density
    val dragLift = 56f * density
}

private class Labels(val files: List<TextLayoutResult>, val ranks: List<TextLayoutResult>)

private fun DrawScope.drawCells(geometry: BoardGeometry, colors: CheckersBoardColors, cache: StitchCache) {
    // The cell grid has 4 dp corners, as the canvas board.
    val outline = Path().apply { addRoundRect(RoundRect(geometry.boardRect, CornerRadius(cache.radius))) }
    clipPath(outline) {
        for (square in 0 until 64) {
            val color = if (CheckersSquare.isDark(square)) colors.darkCell else colors.lightCell
            drawRect(color, geometry.cellTopLeft(square), Size(geometry.cell, geometry.cell))
        }
    }
}

/** The last ply's from and to cells, tinted flat (no outline, thread or knot). Play is on dark squares only. */
private fun DrawScope.drawLastMove(geometry: BoardGeometry, move: CheckersMove, colors: CheckersBoardColors) {
    for (square in intArrayOf(move.from, move.to)) {
        drawRect(colors.lastMoveDarkCell, geometry.cellTopLeft(square), Size(geometry.cell, geometry.cell))
    }
}

/** File letters centred in a 14 dp line under each column; rank numbers at the left edge, centred on each row. */
private fun DrawScope.drawCoordinates(geometry: BoardGeometry, labels: Labels, cache: StitchCache) {
    val cell = geometry.cell
    for (col in 0 until 8) {
        val file = if (geometry.flipped) 7 - col else col
        val text = labels.files[file]
        val y = geometry.boardSize + (cache.coordinateLine - text.size.height) / 2f
        drawText(text, topLeft = Offset(geometry.margin + col * cell + (cell - text.size.width) / 2f, y.coerceAtLeast(geometry.boardSize)))
    }
    for (row in 0 until 8) {
        val rank = if (geometry.flipped) row else 7 - row
        val text = labels.ranks[rank]
        drawText(text, topLeft = Offset(0f, row * cell + (cell - text.size.height) / 2f))
    }
}

/** Canvas `c.sel`: four Terracotta corner ticks ("M3 11V3h8" and its mirrors in the 40-unit cell), as Chess. */
private fun DrawScope.drawSelection(geometry: BoardGeometry, square: Int, color: Color, cache: StitchCache) {
    val left = geometry.cellLeft(square) + cache.tickInset
    val top = geometry.cellTop(square) + cache.tickInset
    val right = geometry.cellLeft(square) + geometry.cell - cache.tickInset
    val bottom = geometry.cellTop(square) + geometry.cell - cache.tickInset
    val l = cache.tickLength
    val ticks = Path().apply {
        moveTo(left, top + l); lineTo(left, top); lineTo(left + l, top)
        moveTo(right - l, top); lineTo(right, top); lineTo(right, top + l)
        moveTo(right, bottom - l); lineTo(right, bottom); lineTo(right - l, bottom)
        moveTo(left + l, bottom); lineTo(left, bottom); lineTo(left, bottom - l)
    }
    drawPath(ticks, color, style = cache.tickStroke)
}

/** A plain thread through the centres of [path] (the last move at 40%, a tightened path). */
private fun DrawScope.drawThread(geometry: BoardGeometry, path: List<Int>, color: Color, stroke: Stroke) {
    for (i in 1 until path.size) {
        drawLine(color, geometry.cellCenter(path[i - 1]), geometry.cellCenter(path[i]), stroke.width, stroke.cap, stroke.pathEffect)
    }
}

/**
 * The signature stitch path: a dashed thread from the origin through each
 * landing ([tight] makes it solid), a dashed loop around the whole of each
 * jumped disc and a filled knot at each landing reached.
 */
private fun DrawScope.drawStitch(
    geometry: BoardGeometry,
    path: List<Int>,
    pieces: List<CheckersPiece?>,
    color: Color,
    cache: StitchCache,
    tight: Boolean = false,
) {
    drawThread(geometry, path, color, if (tight) cache.thread else cache.dashedThread)
    for (i in 1 until path.size) {
        jumpedBetween(path[i - 1], path[i], pieces, path.first())?.let { drawCircle(color, cache.loopRadius, geometry.cellCenter(it), style = cache.loop) }
        drawCircle(color, cache.knot, geometry.cellCenter(path[i]))
    }
}

/** The disc a capture from [from] to [to] jumps: the first occupied square between them on the diagonal (a flying king may jump from afar). */
private fun jumpedBetween(from: Int, to: Int, pieces: List<CheckersPiece?>, origin: Int): Int? {
    val dc = CheckersSquare.column(to) - CheckersSquare.column(from)
    val dr = CheckersSquare.row(to) - CheckersSquare.row(from)
    if (abs(dc) != abs(dr) || abs(dc) < 2) return null
    val sc = if (dc > 0) 1 else -1
    val sr = if (dr > 0) 1 else -1
    for (k in 1 until abs(dc)) {
        val square = CheckersSquare.of(CheckersSquare.column(from) + sc * k, CheckersSquare.row(from) + sr * k)
        // The moving disc still stands on its origin while the path is built; it is never the jumped one.
        if (square != origin && pieces.getOrNull(square) != null) return square
    }
    return null
}

/**
 * The capture run of [ply] at [t] ms: the thread tightens from dashes to a solid
 * line (160 ms), the disc runs the path one jump per 180 ms, then the jumped
 * discs lift and slide off with a 60 ms stagger (280 ms each), and a promoted
 * man takes its second layer (180 ms drop). A step is a 160 ms slide.
 */
private fun DrawScope.drawCaptureRun(
    geometry: BoardGeometry,
    ply: CheckersPly,
    t: Float,
    colors: CheckersBoardColors,
    disc: DiscStyle,
    cache: StitchCache,
) {
    val path = ply.move.path
    val captures = ply.move.captured
    val n = captures.size
    if (n > 0) {
        val tight = (t / StitchTimeline.TIGHTEN).coerceIn(0f, 1f)
        val ink = colors.selection.copy(alpha = 1f - 0.6f * ((t - StitchTimeline.arrival(ply)) / StitchTimeline.LIFT).coerceIn(0f, 1f))
        // The thread pulls tight (dashes join), the loops stay over the jumped discs until the run ends.
        drawThread(geometry, path, ink, if (tight < 1f) cache.dashedThread else cache.thread)
        if (t < StitchTimeline.arrival(ply)) {
            captures.forEach { drawCircle(ink, cache.loopRadius, geometry.cellCenter(it), style = cache.loop) }
        }
        for (i in 1 until path.size) drawCircle(ink, cache.knot, geometry.cellCenter(path[i]))
        // Jumped discs stay until the run ends, then lift away one by one.
        val liftStart = StitchTimeline.arrival(ply)
        captures.forEachIndexed { index, square ->
            val piece = ply.jumped.getOrNull(index) ?: return@forEachIndexed
            val local = ((t - liftStart - index * StitchTimeline.STAGGER) / StitchTimeline.LIFT).coerceIn(0f, 1f)
            if (local < 1f) {
                val center = geometry.cellCenter(square) + Offset(geometry.cell * 0.6f * local, -geometry.cell * 0.3f * local)
                drawDisc(piece, center, colors, disc, alpha = 1f - local, scale = 1f + 0.12f * local)
            }
        }
    }
    val (segment, within) = StitchTimeline.runProgress(ply, t)
    val a = geometry.cellCenter(path[segment])
    val b = geometry.cellCenter(path[(segment + 1).coerceAtMost(path.lastIndex)])
    val center = Offset(a.x + (b.x - a.x) * within, a.y + (b.y - a.y) * within)
    val arrival = StitchTimeline.arrival(ply) + if (n > 0) (n - 1) * StitchTimeline.STAGGER + StitchTimeline.LIFT else 0f
    if (ply.move.promotes && t >= StitchTimeline.arrival(ply)) {
        val drop = ((t - arrival) / StitchTimeline.KING_DROP).coerceIn(0f, 1f)
        val king = if (ply.piece == CheckersPiece.WHITE_MAN) CheckersPiece.WHITE_KING else CheckersPiece.BLACK_KING
        drawDisc(king, center, colors, disc, kingDrop = drop)
    } else {
        drawDisc(ply.piece, center, colors, disc)
    }
}

/** The hint: a thin dashed thread through [path] with an open chevron before the last landing. */
private fun DrawScope.drawHint(geometry: BoardGeometry, path: List<Int>, color: Color, cache: StitchCache) {
    if (path.size < 2) return
    val target = geometry.cellCenter(path.last())
    val u = direction(geometry.cellCenter(path[path.lastIndex - 1]), target)
    val tip = target - u * cache.headGap
    for (i in 1 until path.size) {
        val end = if (i == path.lastIndex) tip else geometry.cellCenter(path[i])
        drawLine(color, geometry.cellCenter(path[i - 1]), end, cache.hint.width, StrokeCap.Round, cache.hint.pathEffect)
    }
    val h = cache.headSize
    val n = Offset(-u.y, u.x)
    val head = Path().apply {
        moveTo(tip.x - u.x * h - n.x * h, tip.y - u.y * h - n.y * h)
        lineTo(tip.x, tip.y)
        lineTo(tip.x - u.x * h + n.x * h, tip.y - u.y * h + n.y * h)
    }
    drawPath(head, color, style = Stroke(width = cache.hint.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun direction(from: Offset, to: Offset): Offset {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val d = kotlin.math.sqrt(dx * dx + dy * dy)
    return if (d == 0f) Offset.Zero else Offset(dx / d, dy / d)
}

/** A legal step: a solid dot 18% of the cell across. */
private const val DOT_FRACTION = 0.18f
private const val LIFT_SCALE = 1.06f
private const val DRAG_SCALE = 1.15f
private const val NUDGE_MILLIS = 240
private const val PULSE_MILLIS = 220
