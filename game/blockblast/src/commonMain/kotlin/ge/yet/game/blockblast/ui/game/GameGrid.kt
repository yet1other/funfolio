package ge.yet.game.blockblast.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import ge.yet.game.blockblast.domain.engine.CompletedLines
import ge.yet.game.blockblast.domain.engine.linesCompletedBy
import ge.yet.game.blockblast.domain.model.ClearEvent
import ge.yet.game.blockblast.domain.model.Grid
import ge.yet.game.blockblast.domain.model.Piece
import ge.yet.game.blockblast.ui.game.effects.CellAnimState
import ge.yet.game.blockblast.ui.game.effects.ClearStaggerMillis
import ge.yet.game.blockblast.ui.game.effects.ComboStripesState
import ge.yet.game.blockblast.ui.game.effects.comboStripes
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.game.drawPieceMark
import ge.yet.game.uikit.game.pieceMark
import ge.yet.game.uikit.game.themedPieceColor
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.NotchShape

private const val COLS = Grid.SIZE // 8

/** Board padding inside the notch card, on the sides without a ruler. */
private val BOARD_PAD = 8.dp

/** Width of the margin rulers on the start and top edges. */
internal val RULER_MARGIN = 16.dp

/** Lowest saturation the game-over sweep reaches. */
private const val GAME_OVER_SATURATION = 0.2f

/**
 * Gap between cells: 3 dp while cells are under 40 dp, 4 dp from 40 dp
 * (Pressed Paper game token `grid-gap`).
 */
internal fun gridGap(innerWidth: Dp): Dp {
    val cellAt4 = (innerWidth - (COLS - 1) * 4.dp) / COLS
    return if (cellAt4 >= 40.dp) 4.dp else 3.dp
}

/**
 * Saturation of a cell in row [row] at [progress] (0..1) through the
 * 1200 ms game-over sweep: rows desaturate one after another, top to bottom.
 */
internal fun gameOverSaturation(row: Int, progress: Float): Float {
    val rowShare = 0.25f
    val start = (row.toFloat() / (COLS - 1)) * (1f - rowShare)
    val t = ((progress - start) / rowShare).coerceIn(0f, 1f)
    return 1f - (1f - GAME_OVER_SATURATION) * t
}

@Composable
internal fun GameGrid(
    grid: Grid,
    selectedPiece: Piece?,
    onCellTapped: (x: Int, y: Int) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    dragDropState: DragDropState? = null,
    comboStripes: ComboStripesState? = null,
    reducedMotion: Boolean = false,
    clearedEvent: ClearEvent = ClearEvent(),
    isGameOver: Boolean = false,
    onPreviewLinesChanged: ((previous: Int, current: Int) -> Unit)? = null,
    onGridMeasured: ((gridOriginInWindowX: Float, gridOriginInWindowY: Float, cellSizePx: Float, gapPx: Float) -> Unit)? = null,
) {
    val density = LocalDensity.current
    val cardShape = remember { NotchShape() }
    val hoverAnchor = dragDropState?.hoverAnchor
    val draggedPiece = dragDropState?.draggedPiece
    val isDragging = dragDropState?.isDragging == true
    val hoverValid = dragDropState?.isValidPlacement == true

    // The would-complete rule lives in the domain; the view only reads it.
    val completed: CompletedLines = remember(grid, hoverAnchor, draggedPiece, isDragging, hoverValid) {
        if (isDragging && hoverValid && hoverAnchor != null && draggedPiece != null) {
            linesCompletedBy(draggedPiece.shape, hoverAnchor.first, hoverAnchor.second, grid)
        } else {
            CompletedLines.None
        }
    }
    // Report lit-line changes (for the ruler ping); a new drag starts from zero.
    val previewCount = completed.count
    val latestPreviewCallback = rememberUpdatedState(onPreviewLinesChanged)
    var lastPreviewCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(previewCount) {
        if (previewCount != lastPreviewCount) {
            latestPreviewCallback.value?.invoke(lastPreviewCount, previewCount)
            lastPreviewCount = previewCount
        }
    }

    // Invalid cells show no ghost at all; the floating piece dims instead.
    val ghostCells = remember(hoverAnchor, draggedPiece, isDragging, hoverValid) {
        if (isDragging && hoverValid && hoverAnchor != null && draggedPiece != null) {
            draggedPiece.shape.cells.mapTo(HashSet()) { (hoverAnchor.first + it.x) to (hoverAnchor.second + it.y) }
        } else {
            emptySet()
        }
    }
    val ghostColorId = draggedPiece?.colorId

    val rowTicks = List(COLS) { row ->
        animateFloatAsState(if (row in completed.rows) 1f else 0f, rulerTickSpec(reducedMotion), label = "rowTick$row")
    }
    val colTicks = List(COLS) { col ->
        animateFloatAsState(if (col in completed.columns) 1f else 0f, rulerTickSpec(reducedMotion), label = "colTick$col")
    }
    val tickIdle = MaterialTheme.colorScheme.outline
    val isDark = LocalFunfolioColors.current.isDark
    val tickColorId = ghostColorId

    // Game over: the board desaturates row by row, top to bottom, over 1200 ms.
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(isGameOver, reducedMotion) {
        if (!isGameOver) {
            sweep.snapTo(0f)
        } else if (reducedMotion) {
            sweep.animateTo(1f, tween(MotionTokens.GameOver.reducedFadeMillis(), easing = LinearEasing))
        } else {
            sweep.animateTo(1f, tween(MotionTokens.GameOver.durationMillis, easing = FunfolioEasing.Emphasized))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .drawBehind {
                // Rulers are drawn for left-to-right and mirrored in RTL, where
                // the start padding (and the cells' offsets) flip sides. Every
                // mark is left-right symmetric, so the flip keeps it readable.
                scale(scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, scaleY = 1f) {
                    drawRulers(
                        rowTicks = rowTicks,
                        colTicks = colTicks,
                        idle = tickIdle,
                        lit = tickColorId?.let { themedPieceColor(it, isDark) } ?: tickIdle,
                        mark = tickColorId?.let(::pieceMark),
                    )
                }
            }
            .padding(start = RULER_MARGIN, top = RULER_MARGIN, end = BOARD_PAD, bottom = BOARD_PAD)
            .then(if (comboStripes != null) Modifier.comboStripes(comboStripes) else Modifier)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                val widthPx = coords.size.width.toFloat()
                val gapPx = with(density) { gridGap(widthPx.toDp()).toPx() }
                val cellPx = (widthPx - (COLS - 1) * gapPx) / COLS
                onGridMeasured?.invoke(pos.x, pos.y, cellPx, gapPx)
            },
    ) {
        val gap = gridGap(maxWidth)
        val cellSize: Dp = (maxWidth - (COLS - 1) * gap) / COLS
        val clearedSet = remember(clearedEvent) {
            buildSet { for (c in clearedEvent.cells) add(c.x to c.y) }
        }
        val tapEnabled = gridCellTapEnabled(
            interactive = interactive,
            hasSelectedPiece = selectedPiece != null,
        )
        Box(Modifier.fillMaxSize()) {
            for (row in 0 until COLS) {
                val rowSaturation: () -> Float = remember(row) { { gameOverSaturation(row, sweep.value) } }
                for (col in 0 until COLS) {
                    GridCell(
                        x = col,
                        y = row,
                        cellId = grid.colorAt(col, row),
                        cellSize = cellSize,
                        gap = gap,
                        clearedNonce = clearedEvent.nonce,
                        isInClearedEvent = (col to row) in clearedSet,
                        spatialMotionEnabled = !reducedMotion,
                        isGhost = (col to row) in ghostCells,
                        ghostColorId = ghostColorId,
                        inPredictedLine = completed.contains(col, row),
                        saturation = rowSaturation,
                        tapEnabled = tapEnabled,
                        onCellTapped = onCellTapped,
                    )
                }
            }
        }
    }
}

private fun rulerTickSpec(reducedMotion: Boolean) =
    if (reducedMotion) tween<Float>(100, easing = LinearEasing) else tween(120, easing = FunfolioEasing.Standard)

private fun ge.yet.game.uikit.motion.MotionToken.reducedFadeMillis(): Int =
    (reduced as? ge.yet.game.uikit.motion.ReducedMotionFallback.Fade)?.durationMillis ?: 150

/**
 * The margin rulers: one tick per row on the start edge and one per column on
 * the top edge. A tick whose line the held piece would complete fills and
 * grows to a 3 dp bar in the piece color, with the piece's mark beside it, so
 * the cue reads by shape and position as well as color.
 */
private fun DrawScope.drawRulers(
    rowTicks: List<State<Float>>,
    colTicks: List<State<Float>>,
    idle: Color,
    lit: Color,
    mark: PieceMark?,
) {
    val margin = RULER_MARGIN.toPx()
    val pad = BOARD_PAD.toPx()
    val innerWidth = size.width - margin - pad
    val gapPx = gridGap(innerWidth.toDp()).toPx()
    val cell = (innerWidth - (COLS - 1) * gapPx) / COLS
    val step = cell + gapPx
    val idleThickness = 1.5.dp.toPx()
    val litThickness = 3.dp.toPx()
    val barGap = 2.dp.toPx()
    val markCell = 9.dp.toPx()
    for (i in 0 until COLS) {
        val center = i * step + cell / 2f
        // Row tick on the start edge, column tick on the top edge.
        drawTick(rowTicks[i].value, vertical = true, along = margin + center, cross = margin, cell, idle, lit, idleThickness, litThickness, barGap, markCell, mark)
        drawTick(colTicks[i].value, vertical = false, along = margin + center, cross = margin, cell, idle, lit, idleThickness, litThickness, barGap, markCell, mark)
    }
}

private fun DrawScope.drawTick(
    fill: Float,
    vertical: Boolean,
    along: Float,
    cross: Float,
    cell: Float,
    idle: Color,
    lit: Color,
    idleThickness: Float,
    litThickness: Float,
    barGap: Float,
    markCell: Float,
    mark: PieceMark?,
) {
    val length = cell * (0.4f + 0.3f * fill)
    val thickness = idleThickness + (litThickness - idleThickness) * fill
    val color = lerp(idle, lit, fill)
    // The bar sits against the board edge; the mark sits in the outer margin.
    val barEnd = cross - barGap
    val topLeft = if (vertical) {
        Offset(barEnd - thickness, along - length / 2f)
    } else {
        Offset(along - length / 2f, barEnd - thickness)
    }
    val barSize = if (vertical) Size(thickness, length) else Size(length, thickness)
    drawRoundRect(color, topLeft, barSize, CornerRadius(thickness / 2f))
    if (mark != null && fill > 0.01f) {
        val markCenterCross = (barEnd - litThickness) / 2f
        val center = if (vertical) Offset(markCenterCross, along) else Offset(along, markCenterCross)
        drawPieceMark(mark, center, markCell, lit.copy(alpha = lit.alpha * fill))
    }
}

@Composable
private fun GridCell(
    x: Int,
    y: Int,
    cellId: Int,
    cellSize: Dp,
    gap: Dp,
    clearedNonce: Int,
    isInClearedEvent: Boolean,
    spatialMotionEnabled: Boolean,
    isGhost: Boolean,
    ghostColorId: Int?,
    inPredictedLine: Boolean,
    saturation: () -> Float,
    tapEnabled: Boolean,
    onCellTapped: (x: Int, y: Int) -> Unit,
) {
    val cellAnim = remember { CellAnimState() }
    var displayColor by remember(cellId) { mutableIntStateOf(cellId) }
    var cellPrevNonce by remember { mutableIntStateOf(clearedNonce) }
    var isClearing by remember { mutableStateOf(false) }

    // Valid drop: squash and ink ring.
    var lastSeenCellId by remember { mutableIntStateOf(cellId) }
    LaunchedEffect(cellId) {
        if (cellId != Grid.EMPTY && lastSeenCellId == Grid.EMPTY) {
            cellAnim.popIn(delayMs = 0L, spatialMotionEnabled = spatialMotionEnabled)
        }
        lastSeenCellId = cellId
    }

    // Line clear: cells fold away along the line with a 20 ms stagger.
    LaunchedEffect(clearedNonce) {
        if (clearedNonce != cellPrevNonce && isInClearedEvent) {
            cellPrevNonce = clearedNonce
            isClearing = true
            cellAnim.clear(
                delayMs = (x + y) * ClearStaggerMillis,
                spatialMotionEnabled = spatialMotionEnabled,
            )
            isClearing = false
            displayColor = Grid.EMPTY
            cellAnim.reset()
        } else {
            cellPrevNonce = clearedNonce
        }
    }

    if (!isClearing) {
        displayColor = cellId
    }

    val isFilled = displayColor != Grid.EMPTY
    val look = when {
        isFilled -> CellLook.Filled
        isGhost && ghostColorId != null -> CellLook.Ghost
        else -> CellLook.Empty
    }

    BlockPiece(
        colorId = if (isFilled) displayColor else ghostColorId ?: 0,
        cellSize = cellSize,
        look = look,
        scale = cellAnim.scale.value,
        scaleX = cellAnim.scaleX.value,
        scaleY = cellAnim.scaleY.value,
        alpha = cellAnim.alpha.value,
        inkRingAlpha = cellAnim.inkRing.value,
        rotationDeg = cellAnim.rotation.value,
        translateYPx = cellAnim.translateY.value,
        predictEdge = inPredictedLine,
        saturation = saturation,
        modifier = Modifier
            .offset(
                x = x * (cellSize + gap),
                y = y * (cellSize + gap),
            )
            .then(
                if (tapEnabled) {
                    Modifier.clickable { onCellTapped(x, y) }
                } else {
                    Modifier
                },
            ),
    )
}

internal fun gridCellTapEnabled(
    interactive: Boolean,
    hasSelectedPiece: Boolean,
): Boolean = interactive && hasSelectedPiece
