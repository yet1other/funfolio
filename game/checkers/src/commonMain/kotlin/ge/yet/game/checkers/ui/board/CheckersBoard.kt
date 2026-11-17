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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
 * the last move, discs, the must-capture rings (with a margin chevron), legal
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
    val labelStyle = remember(colors) { TextStyle(fontFamily = AnthropicSans, fontSize = 11.sp, color = colors.coordinates) }
    val labels = remember(geometry, labelStyle, measurer) {
        Labels(List(8) { measurer.measure(('a' + it).toString(), labelStyle) }, List(8) { measurer.measure(('1' + it).toString(), labelStyle) })
    }

    val run = remember { Animatable(Float.MAX_VALUE) }
    val nudge = remember { Animatable(1f) }
    val pulse = remember { Animatable(1f) }
    var nudgeFrom by remember { mutableIntStateOf(-1) }
    var nudgeToward by remember { mutableIntStateOf(-1) }
    val event = model.event

    LaunchedEffect(event?.id, reducedMotion) {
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
        drawCells(geometry, colors)
        drawCoordinates(geometry, labels)

        val moved = event as? CheckersVisualEvent.Moved
        val t = run.value
        val animating = moved != null && t < StitchTimeline.total(moved.ply)

        // The last move stays sewn at 40% until the next one.
        model.lastPly?.takeIf { !animating }?.let { ply ->
            drawThread(geometry, ply.move.path, colors.selection.copy(alpha = 0.4f), cache.thread, null)
        }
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

        // Must-capture: a dashed Terracotta ring (6/4) around each disc and a chevron in the margin row.
        val ringScale = if (pulse.value < 1f) 1f + 0.1f * sin(pulse.value * PI.toFloat()) else 1f
        for (square in model.mustCapture) {
            if (model.pieces[square] == null) continue
            val center = geometry.cellCenter(square)
            drawCircle(colors.selection, disc.radius * 1.12f * ringScale, center, style = cache.mustRing)
            drawMarginChevron(geometry, square, colors.selection, cache)
        }

        // Legal steps: dots. Landings: dashed knot outlines.
        for (step in model.steps) {
            drawCircle(colors.dot, geometry.cell * 0.14f, geometry.cellCenter(step.to))
        }
        if (model.path.size > 1) drawThread(geometry, model.path, colors.selection, cache.dashedThread, cache)
        for (landing in model.landings) {
            drawCircle(colors.selection, geometry.cell * 0.2f, geometry.cellCenter(landing), style = cache.knotOutline)
        }
        model.hint?.let { drawThread(geometry, it.path, colors.selection, cache.dashedThread, cache) }

        if (dragFrom >= 0) {
            model.pieces[dragFrom]?.let { piece ->
                drawDisc(piece, dragAt - Offset(0f, cache.dragLift), colors, disc, scale = DRAG_SCALE)
            }
        }
    }
}

/** Strokes and dash effects for one cell size, built once. */
internal class StitchCache(cell: Float, density: Float) {
    val line = 1.5f * density
    val thread = Stroke(width = 2f * density, cap = StrokeCap.Round)
    val dashedThread = Stroke(width = 2f * density, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * density, 4f * density)))
    val mustRing = Stroke(width = 2f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * density, 4f * density)))
    val knotOutline = Stroke(width = 1.5f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * density, 3f * density)))
    val loop = Stroke(width = 1.5f * density)
    val knot = cell * 0.08f
    val tick = cell * 0.18f
    val tickInset = cell * 0.08f
    val nudge = 4f * density
    val dragLift = 56f * density
}

private class Labels(val files: List<TextLayoutResult>, val ranks: List<TextLayoutResult>)

private fun DrawScope.drawCells(geometry: BoardGeometry, colors: CheckersBoardColors) {
    for (square in 0 until 64) {
        val color = if (CheckersSquare.isDark(square)) colors.darkCell else colors.lightCell
        drawRect(color, geometry.cellTopLeft(square), Size(geometry.cell, geometry.cell))
    }
}

private fun DrawScope.drawCoordinates(geometry: BoardGeometry, labels: Labels) {
    val cell = geometry.cell
    for (col in 0 until 8) {
        val file = if (geometry.flipped) 7 - col else col
        val text = labels.files[file]
        drawText(text, topLeft = Offset(geometry.margin + col * cell + (cell - text.size.width) / 2f, geometry.boardSize + (geometry.margin - text.size.height).coerceAtLeast(0f) / 2f))
    }
    for (row in 0 until 8) {
        val rank = if (geometry.flipped) row else 7 - row
        val text = labels.ranks[rank]
        // Rank numbers sit in the left part of the margin; the chevron uses the right part.
        drawText(text, topLeft = Offset(((geometry.margin * 0.5f - text.size.width) / 2f).coerceAtLeast(0f), row * cell + (cell - text.size.height) / 2f))
    }
}

private fun DrawScope.drawSelection(geometry: BoardGeometry, square: Int, color: Color, cache: StitchCache) {
    val left = geometry.cellLeft(square) + cache.tickInset
    val top = geometry.cellTop(square) + cache.tickInset
    val right = geometry.cellLeft(square) + geometry.cell - cache.tickInset
    val bottom = geometry.cellTop(square) + geometry.cell - cache.tickInset
    val l = cache.tick
    val w = cache.line * 1.4f
    drawLine(color, Offset(left, top), Offset(left + l, top), w)
    drawLine(color, Offset(left, top), Offset(left, top + l), w)
    drawLine(color, Offset(right, top), Offset(right - l, top), w)
    drawLine(color, Offset(right, top), Offset(right, top + l), w)
    drawLine(color, Offset(left, bottom), Offset(left + l, bottom), w)
    drawLine(color, Offset(left, bottom), Offset(left, bottom - l), w)
    drawLine(color, Offset(right, bottom), Offset(right - l, bottom), w)
    drawLine(color, Offset(right, bottom), Offset(right, bottom - l), w)
}

/** A chevron in the left margin on the row of [square], pointing at the board. */
private fun DrawScope.drawMarginChevron(geometry: BoardGeometry, square: Int, color: Color, cache: StitchCache) {
    val y = geometry.cellTop(square) + geometry.cell / 2f
    val tip = Offset(geometry.margin - 2f * cache.line, y)
    val arm = geometry.margin * 0.2f
    drawLine(color, tip, tip + Offset(-arm, -arm), cache.line, StrokeCap.Round)
    drawLine(color, tip, tip + Offset(-arm, arm), cache.line, StrokeCap.Round)
}

/**
 * The stitch: a thread through the centres of [path], a knot at each landing and,
 * when [cache] is given, a short loop over each jumped piece between landings.
 */
private fun DrawScope.drawThread(geometry: BoardGeometry, path: List<Int>, color: Color, stroke: Stroke, cache: StitchCache?) {
    for (i in 1 until path.size) {
        val a = geometry.cellCenter(path[i - 1])
        val b = geometry.cellCenter(path[i])
        drawLine(color, a, b, stroke.width, stroke.cap, stroke.pathEffect)
        if (cache != null) {
            drawCircle(color, cache.knot, b)
            val jumped = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
            if (abs(CheckersSquare.row(path[i]) - CheckersSquare.row(path[i - 1])) == 2) {
                drawCircle(color, geometry.cell * 0.16f, jumped, style = cache.loop)
            }
        }
    }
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
        val stroke = if (tight < 1f) cache.dashedThread else cache.thread
        drawThread(geometry, path, colors.selection.copy(alpha = 1f - 0.6f * ((t - StitchTimeline.arrival(ply)) / StitchTimeline.LIFT).coerceIn(0f, 1f)), stroke, cache)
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

private fun direction(from: Offset, to: Offset): Offset {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val d = kotlin.math.sqrt(dx * dx + dy * dy)
    return if (d == 0f) Offset.Zero else Offset(dx / d, dy / d)
}

private const val LIFT_SCALE = 1.06f
private const val DRAG_SCALE = 1.15f
private const val NUDGE_MILLIS = 240
private const val PULSE_MILLIS = 220
