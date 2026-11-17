package ge.yet.game.chess.ui.board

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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import ge.yet.game.chess.component.game.ChessVisualEvent
import ge.yet.game.chess.domain.model.ChessPly
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.domain.rules.ChessSquare
import ge.yet.game.chess.ui.piece.PieceStrokes
import ge.yet.game.chess.ui.piece.drawChessPiece
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.AnthropicSans
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/** What the board shows; all of it comes from the store state. */
internal data class ChessBoardModel(
    val pieces: List<ChessPiece?>,
    val selected: Int? = null,
    val targets: List<ChessMove> = emptyList(),
    /** The last two plies, oldest first, for the straightedge. */
    val lastPlies: List<ChessPly> = emptyList(),
    val checkedKing: Int? = null,
    val hint: ChessMove? = null,
    val event: ChessVisualEvent? = null,
    /** In AI mode the player's colour (their straightedge is Terracotta); null in two-player mode. */
    val playerColor: ChessColor? = null,
)

/**
 * The whole board in one Canvas: cells, margin coordinates, the straightedge,
 * pieces, every state overlay and the drag preview. Tap-tap and drag input both
 * report squares; legality is the store's job.
 */
@Composable
internal fun ChessBoard(
    model: ChessBoardModel,
    geometry: BoardGeometry,
    colors: ChessBoardColors,
    reducedMotion: Boolean,
    canDrag: (Int) -> Boolean,
    onTap: (Int) -> Unit,
    onDrop: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val strokes = remember(geometry.cell, density.density, colors) { PieceStrokes(geometry.cell, density.density, colors) }
    val cache = remember(geometry.cell, density.density) { BoardDrawCache(geometry.cell, density.density) }
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val labelStyle = remember(colors) { TextStyle(fontFamily = AnthropicSans, fontSize = 10.sp, color = colors.coordinates) }
    val labels = remember(geometry, labelStyle, measurer) {
        CoordinateLabels(
            files = List(8) { measurer.measure(('a' + it).toString(), labelStyle) },
            ranks = List(8) { measurer.measure(('1' + it).toString(), labelStyle) },
        )
    }

    // Motion state, keyed by event id so each event plays once.
    val slide = remember { Animatable(1f) }
    val rookSlide = remember { Animatable(1f) }
    val capture = remember { Animatable(1f) }
    val turn = remember { Animatable(1f) }
    val shake = remember { Animatable(1f) }
    val snapBack = remember { Animatable(1f) }
    var shakeSquare by remember { mutableIntStateOf(-1) }
    var dropPoint by remember { mutableStateOf(Offset.Unspecified) }
    val event = model.event
    val played = rememberPlayedEvent()

    LaunchedEffect(event?.id, reducedMotion) {
        // A recreated board shows the settled position instead of replaying the last event.
        if (event == null || !played.claim(event.id)) {
            slide.snapTo(1f); rookSlide.snapTo(1f); capture.snapTo(1f); turn.snapTo(1f)
            return@LaunchedEffect
        }
        when (event) {
            is ChessVisualEvent.Moved -> {
                val castle = event.ply.castleRook != null
                if (reducedMotion) {
                    slide.snapTo(1f); rookSlide.snapTo(1f); capture.snapTo(1f); turn.snapTo(1f)
                    return@LaunchedEffect
                }
                slide.snapTo(0f)
                rookSlide.snapTo(if (castle) 0f else 1f)
                capture.snapTo(if (event.ply.captured != null) 0f else 1f)
                turn.snapTo(if (event.ply.move.promotion != null) 0f else 1f)
                val snapSpec = MotionTokens.Snap.spec<Float>(false)
                coroutineScope {
                    launch { slide.animateTo(1f, snapSpec) }
                    if (castle) launch {
                        delay(CASTLE_STAGGER_MILLIS)
                        rookSlide.animateTo(1f, snapSpec)
                    }
                    if (event.ply.captured != null) launch { capture.animateTo(1f, MotionTokens.Clear.spec(false)) }
                }
                if (event.ply.move.promotion != null) turn.animateTo(1f, tween(TURN_MILLIS * 2, easing = LinearEasing))
            }
            is ChessVisualEvent.Blocked -> {
                shakeSquare = event.from
                if (reducedMotion) {
                    snapBack.snapTo(1f); shake.snapTo(1f)
                } else {
                    if (dropPoint != Offset.Unspecified) {
                        snapBack.snapTo(0f)
                        snapBack.animateTo(1f, MotionTokens.Snap.spec(false))
                    }
                    shake.snapTo(0f)
                    shake.animateTo(1f, MotionTokens.Snap.spec(false))
                }
                dropPoint = Offset.Unspecified
            }
            else -> {
                slide.snapTo(1f); rookSlide.snapTo(1f); capture.snapTo(1f); turn.snapTo(1f)
            }
        }
    }

    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragAt by remember { mutableStateOf(Offset.Zero) }
    val latestCanDrag by rememberUpdatedState(canDrag)
    val latestTap by rememberUpdatedState(onTap)
    val latestDrop by rememberUpdatedState(onDrop)
    val liftPx = with(density) { DRAG_LIFT_DP * this.density }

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
                drag(slop.id) { change ->
                    dragAt = change.position
                    change.consume()
                }
                val target = geometry.squareAt(dragAt)
                dropPoint = dragAt
                dragFrom = -1
                if (target == null || target == from) {
                    dropPoint = Offset.Unspecified
                    if (target == null) latestDrop(from, -1)
                } else {
                    latestDrop(from, target)
                }
            }
        },
    ) {
        drawCells(geometry, colors, cache)
        drawCoordinates(geometry, labels, cache)
        val moved = event as? ChessVisualEvent.Moved
        // Last move: Terracotta mixed into its from and to cells, in both themes.
        model.lastPlies.lastOrNull()?.let { ply -> drawLastMove(geometry, ply.move, colors) }
        model.checkedKing?.let { drawCheck(geometry, it, colors, cache) }
        model.selected?.let { drawSelection(geometry, it, colors, cache) }

        // Pieces.
        val animatedTo = if (moved != null && (slide.value < 1f || turn.value < 1f)) moved.ply.move.to else -1
        val animatedRookTo = if (moved != null && rookSlide.value < 1f) moved.ply.castleRook?.to ?: -1 else -1
        for (square in 0 until 64) {
            val piece = model.pieces[square] ?: continue
            if (square == dragFrom || square == animatedTo || square == animatedRookTo) continue
            var topLeft = geometry.cellTopLeft(square)
            if (square == shakeSquare && shake.value < 1f) {
                topLeft = topLeft + Offset(sin(shake.value * 2f * PI.toFloat()) * 2f * density.density, 0f)
            }
            if (square == shakeSquare && snapBack.value < 1f && dropPoint != Offset.Unspecified) {
                val lifted = dropPoint - Offset(geometry.cell / 2f, geometry.cell / 2f)
                topLeft = lerp(lifted, topLeft, snapBack.value)
            }
            if (square == model.selected) {
                // Selected: scale 1.06 and up by 4% of the piece, as the canvas lift.
                drawLifted(piece, topLeft - Offset(0f, geometry.cell * SELECT_RISE), geometry.cell, SELECT_SCALE, colors, strokes)
            } else {
                drawChessPiece(piece, topLeft, geometry.cell, colors, strokes)
            }
        }
        if (moved != null) {
            val ply = moved.ply
            ply.captured?.let { taken ->
                if (capture.value < 1f && !ply.enPassant) {
                    // The captured piece flips flat and fades away.
                    drawChessPiece(taken, geometry.cellTopLeft(ply.move.to), geometry.cell, colors, strokes,
                        alpha = 1f - capture.value, scaleY = 1f - capture.value)
                }
                if (capture.value < 1f && ply.enPassant) {
                    val victim = ChessSquare.of(ChessSquare.file(ply.move.to), ChessSquare.rank(ply.move.from))
                    drawChessPiece(taken, geometry.cellTopLeft(victim), geometry.cell, colors, strokes,
                        alpha = 1f - capture.value, scaleY = 1f - capture.value)
                }
            }
            if (animatedTo >= 0) {
                val position = lerp(geometry.cellTopLeft(ply.move.from), geometry.cellTopLeft(ply.move.to), slide.value)
                val finalPiece = model.pieces[ply.move.to] ?: ply.piece
                if (ply.move.promotion != null && slide.value >= 1f) {
                    // Lift and turn: the pawn narrows, the new piece widens (two 110 ms halves).
                    val t = turn.value
                    if (t < 0.5f) {
                        drawChessPiece(ply.piece, position, geometry.cell, colors, strokes, scaleX = 1f - t * 2f)
                    } else {
                        drawChessPiece(finalPiece, position, geometry.cell, colors, strokes, scaleX = (t - 0.5f) * 2f)
                    }
                } else {
                    drawChessPiece(ply.piece, position, geometry.cell, colors, strokes)
                }
            }
            if (animatedRookTo >= 0) {
                val rook = ply.castleRook!!
                val piece = model.pieces[rook.to]
                if (piece != null) {
                    drawChessPiece(piece, lerp(geometry.cellTopLeft(rook.from), geometry.cellTopLeft(rook.to), rookSlide.value),
                        geometry.cell, colors, strokes)
                }
            }
        }

        // Straightedge: older ply first; the newest draws itself in with the slide.
        model.lastPlies.forEachIndexed { index, ply ->
            val newest = index == model.lastPlies.lastIndex
            val progress = if (newest && moved?.ply?.index == ply.index) slide.value else 1f
            val color = straightedgeColor(ply, model.playerColor, colors)
            drawStraightedge(geometry, ply.move, color, progress, cache, dashed = false, reducedMotion = reducedMotion)
        }
        model.hint?.let { drawStraightedge(geometry, it, colors.selection, 1f, cache, dashed = true, reducedMotion = reducedMotion) }

        // Legal moves: dots on empty cells, corner wedges on captures.
        for (target in model.targets) {
            if (model.pieces[target.to] != null || isEnPassantTarget(model, target)) {
                drawCaptureWedges(geometry, target.to, colors.capture, cache)
            } else {
                drawCircle(colors.dot, radius = geometry.cell * DOT_FRACTION / 2f, center = geometry.cellCenter(target.to))
            }
        }

        // Drag preview: the piece 56 dp above the finger at 1.15, the cell under the finger dashed.
        if (dragFrom >= 0) {
            val piece = model.pieces[dragFrom]
            geometry.squareAt(dragAt)?.let { over ->
                drawRect(
                    colors.selection,
                    geometry.cellTopLeft(over) + Offset(cache.dashInset, cache.dashInset),
                    Size(geometry.cell - cache.dashInset * 2, geometry.cell - cache.dashInset * 2),
                    style = cache.dashedOutline,
                )
            }
            if (piece != null) {
                val center = dragAt - Offset(0f, liftPx)
                drawLifted(piece, center - Offset(geometry.cell / 2f, geometry.cell / 2f), geometry.cell, DRAG_SCALE, colors, strokes)
            }
        }
    }
}

private fun isEnPassantTarget(model: ChessBoardModel, move: ChessMove): Boolean {
    val piece = model.pieces[move.from] ?: return false
    return piece.type == ChessPieceType.PAWN && ChessSquare.file(move.from) != ChessSquare.file(move.to) && model.pieces[move.to] == null
}

private fun straightedgeColor(ply: ChessPly, playerColor: ChessColor?, colors: ChessBoardColors): Color {
    val primary = if (playerColor != null) ply.color == playerColor else ply.color == ChessColor.WHITE
    return if (primary) colors.whiteStraightedge else colors.blackStraightedge
}

private fun lerp(a: Offset, b: Offset, t: Float): Offset = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private class CoordinateLabels(val files: List<TextLayoutResult>, val ranks: List<TextLayoutResult>)

/** Strokes, dash effects and the capture-wedge path for one cell size, built once. */
internal class BoardDrawCache(cell: Float, density: Float) {
    /** Canvas cell units: the board component draws each cell in a 40 × 40 view box. */
    private val unit = cell / 40f
    val radius = 4f * density
    val coordinateLine = 14f * density

    /** Selection: four corner ticks 3 units in, 8 long, 2.6 wide, mitred. */
    val tickInset = 3f * unit
    val tickLength = 8f * unit
    val tickStroke = Stroke(width = 2.6f * unit, join = StrokeJoin.Miter, cap = StrokeCap.Butt)

    /** Check: a 2.4-unit ring with 3-unit corners 2 units in, over a 2-unit diagonal hatch every 12 units. */
    val ringInset = 2f * unit
    val ringCorner = 3f * unit
    val ringStroke = Stroke(width = 2.4f * unit)
    val hatchStroke = 2f * unit
    val hatchStep = 12f * unit

    /** Straightedge: max(2 dp, 0.05 cell) wide, a 0.06-cell dot at the origin, the head 0.22 cell short of the target. */
    val line = maxOf(2f * density, cell * 0.05f)
    val originDot = cell * 0.06f
    val headGap = cell * 0.22f
    val headSize = cell * 0.18f

    val dashInset = 1.5f * density
    val dashedOutline = Stroke(width = 1.5f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * density, 3f * density)))
    val hintEffect = PathEffect.dashPathEffect(floatArrayOf(6f * density, 4f * density))

    /** Four corner triangles in a unit cell, 10 units on a side. */
    val wedges = Path().apply {
        val w = 0.25f
        moveTo(0f, 0f); lineTo(w, 0f); lineTo(0f, w); close()
        moveTo(1f, 0f); lineTo(1f - w, 0f); lineTo(1f, w); close()
        moveTo(0f, 1f); lineTo(w, 1f); lineTo(0f, 1f - w); close()
        moveTo(1f, 1f); lineTo(1f - w, 1f); lineTo(1f, 1f - w); close()
    }
}

private fun DrawScope.drawCells(geometry: BoardGeometry, colors: ChessBoardColors, cache: BoardDrawCache) {
    val cell = geometry.cell
    val rect = geometry.boardRect
    // The cell grid has 4 dp corners, as the canvas board.
    val outline = Path().apply { addRoundRect(RoundRect(rect, CornerRadius(cache.radius))) }
    clipPath(outline) {
        for (square in 0 until 64) {
            val color = if (ChessSquare.isLight(square)) colors.lightCell else colors.darkCell
            drawRect(color, geometry.cellTopLeft(square), Size(cell, cell))
        }
    }
}

/** The newest ply's from and to cells, tinted flat (no outline, arrowhead or dot). */
private fun DrawScope.drawLastMove(geometry: BoardGeometry, move: ChessMove, colors: ChessBoardColors) {
    for (square in intArrayOf(move.from, move.to)) {
        val tint = if (ChessSquare.isLight(square)) colors.lastMoveLightCell else colors.lastMoveDarkCell
        drawRect(tint, geometry.cellTopLeft(square), Size(geometry.cell, geometry.cell))
    }
}

/** File letters centred in a 14 dp line under each column; rank numbers at the left edge, centred on each row. */
private fun DrawScope.drawCoordinates(geometry: BoardGeometry, labels: CoordinateLabels, cache: BoardDrawCache) {
    val cell = geometry.cell
    for (col in 0 until 8) {
        val file = if (geometry.flipped) 7 - col else col
        val text = labels.files[file]
        val x = geometry.margin + col * cell + (cell - text.size.width) / 2f
        val y = geometry.boardSize + (cache.coordinateLine - text.size.height) / 2f
        drawText(text, topLeft = Offset(x, y.coerceAtLeast(geometry.boardSize)))
    }
    for (row in 0 until 8) {
        val rank = if (geometry.flipped) row else 7 - row
        val text = labels.ranks[rank]
        val y = row * cell + (cell - text.size.height) / 2f
        drawText(text, topLeft = Offset(0f, y))
    }
}

/** Canvas `c.sel`: four Terracotta corner ticks ("M3 11V3h8" and its mirrors in the 40-unit cell). */
private fun DrawScope.drawSelection(geometry: BoardGeometry, square: Int, colors: ChessBoardColors, cache: BoardDrawCache) {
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
    drawPath(ticks, colors.selection, style = cache.tickStroke)
}

private fun DrawScope.drawCaptureWedges(geometry: BoardGeometry, square: Int, color: Color, cache: BoardDrawCache) {
    val topLeft = geometry.cellTopLeft(square)
    translate(topLeft.x, topLeft.y) {
        scale(geometry.cell, geometry.cell, pivot = Offset.Zero) {
            drawPath(cache.wedges, color)
        }
    }
}

/**
 * Canvas `c.check`: a Crimson diagonal hatch at 30% (2-unit lines every 12
 * units, rising to the right) under a 2.4-unit rounded Crimson ring.
 */
private fun DrawScope.drawCheck(geometry: BoardGeometry, square: Int, colors: ChessBoardColors, cache: BoardDrawCache) {
    val rect = geometry.cellRect(square)
    val hatch = colors.check.copy(alpha = 0.3f)
    clipRect(rect.left, rect.top, rect.right, rect.bottom) {
        // Lines x + y = k for k = 8, 20, 32 … in cell units (the canvas "M-4 12 12-4" family).
        var k = cache.hatchStep * (2f / 3f)
        while (k < geometry.cell * 2f) {
            drawLine(hatch, Offset(rect.left + k - geometry.cell, rect.top + geometry.cell), Offset(rect.left + k, rect.top), cache.hatchStroke)
            k += cache.hatchStep
        }
    }
    val inset = cache.ringInset
    drawRoundRect(
        color = colors.check,
        topLeft = Offset(rect.left + inset, rect.top + inset),
        size = Size(rect.width - inset * 2, rect.height - inset * 2),
        cornerRadius = CornerRadius(cache.ringCorner),
        style = cache.ringStroke,
    )
}

private fun DrawScope.drawLifted(
    piece: ChessPiece,
    topLeft: Offset,
    cell: Float,
    factor: Float,
    colors: ChessBoardColors,
    strokes: PieceStrokes,
) {
    scale(factor, factor, pivot = topLeft + Offset(cell / 2f, cell / 2f)) {
        drawChessPiece(piece, topLeft, cell, colors, strokes)
    }
}

/**
 * The signature straightedge (canvas ChessBoard arrow): a ruled ink line from
 * the origin's centre, a dot of 0.06 cell at the origin, and an open chevron
 * whose point sits 0.22 cell before the target's centre. A knight's move is two
 * ruled segments with a right-angle corner; the head follows the last segment.
 */
private fun DrawScope.drawStraightedge(
    geometry: BoardGeometry,
    move: ChessMove,
    color: Color,
    progress: Float,
    cache: BoardDrawCache,
    dashed: Boolean,
    reducedMotion: Boolean,
) {
    val start = geometry.cellCenter(move.from)
    val target = geometry.cellCenter(move.to)
    val dc = abs(geometry.column(move.to) - geometry.column(move.from))
    val dr = abs(geometry.row(move.to) - geometry.row(move.from))
    val knight = (dc == 2 && dr == 1) || (dc == 1 && dr == 2)
    val corner = when {
        !knight -> target
        dc == 2 -> Offset(target.x, start.y)
        else -> Offset(start.x, target.y)
    }
    val lastFrom = if (knight) corner else start
    val u = direction(lastFrom, target)
    val tip = target - u * cache.headGap
    // In reduced motion the line is not drawn in; it fades with the piece instead.
    val t = if (reducedMotion) 1f else progress.coerceIn(0f, 1f)
    val alpha = if (reducedMotion) progress.coerceIn(0f, 1f) else 1f
    val ink = color.copy(alpha = color.alpha * alpha)
    val effect = if (dashed) cache.hintEffect else null
    val first = if (knight) distance(start, corner) else distance(start, tip)
    val second = if (knight) distance(corner, tip) else 0f
    val total = (first + second).coerceAtLeast(1f)
    val drawn = total * t
    val bend = if (knight) corner else tip
    if (drawn <= first) {
        drawLine(ink, start, lerp(start, bend, drawn / first.coerceAtLeast(1f)), cache.line, StrokeCap.Round, effect)
    } else {
        drawLine(ink, start, corner, cache.line, StrokeCap.Round, effect)
        drawLine(ink, corner, lerp(corner, tip, (drawn - first) / second.coerceAtLeast(1f)), cache.line, StrokeCap.Round, effect)
    }
    drawCircle(ink, cache.originDot, start)
    if (t >= 1f) {
        val h = cache.headSize
        val n = Offset(-u.y, u.x)
        val head = Path().apply {
            moveTo(tip.x - u.x * h - n.x * h, tip.y - u.y * h - n.y * h)
            lineTo(tip.x, tip.y)
            lineTo(tip.x - u.x * h + n.x * h, tip.y - u.y * h + n.y * h)
        }
        drawPath(head, ink, style = Stroke(width = cache.line, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun distance(a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    return sqrt(dx * dx + dy * dy)
}

private fun direction(from: Offset, to: Offset): Offset {
    val d = distance(from, to)
    return if (d == 0f) Offset(1f, 0f) else Offset((to.x - from.x) / d, (to.y - from.y) / d)
}

private const val DOT_FRACTION = 0.28f
private const val SELECT_SCALE = 1.06f

/** The lift raises the piece by 4% of its 88% box: about 3.7% of the cell. */
private const val SELECT_RISE = 0.037f
private const val DRAG_SCALE = 1.15f
private const val DRAG_LIFT_DP = 56f
private const val CASTLE_STAGGER_MILLIS = 60L
private const val TURN_MILLIS = 110
