package ge.yet.game.fallingblocks.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import ge.yet.game.fallingblocks.domain.engine.cells
import ge.yet.game.fallingblocks.domain.engine.landingPiece
import ge.yet.game.fallingblocks.domain.model.ActivePiece
import ge.yet.game.fallingblocks.domain.model.Board
import ge.yet.game.fallingblocks.domain.model.Cell
import ge.yet.game.fallingblocks.domain.model.FallingBlocksState
import ge.yet.game.uikit.game.drawPaperTile
import ge.yet.game.uikit.game.drawPieceMark
import ge.yet.game.uikit.game.inkMarkFor
import ge.yet.game.uikit.game.pieceMark
import ge.yet.game.uikit.game.themedPieceColor
import ge.yet.game.uikit.theme.LocalFunfolioColors

@Composable
internal fun LedgerBoard(
    state: FallingBlocksState,
    spatialEffectsEnabled: Boolean,
    showGhost: Boolean = true,
    modifier: Modifier = Modifier,
) = LedgerBoard(
    board = state.board,
    active = state.active,
    spatialEffectsEnabled = spatialEffectsEnabled,
    showGhost = showGhost,
    modifier = modifier,
)

/**
 * The Pressed Paper well, as on the Falling Blocks board: a 10 dp card with a
 * 3 dp inset and a 1 dp inner hairline, holding a 10-column grid with 1.5 dp
 * gaps. Cells have 2 dp corners; empty cells are WarmSand (#1E1E1C in dark),
 * pieces are paper tiles with a 1.5 dp bevel and their mark, and the ghost is
 * a 1.5 dp dashed outline in the piece colour with no fill. No glow,
 * scanlines or vignette. The metronome margin is its own column beside the
 * well ([MetronomeMargin]).
 */
@Composable
internal fun LedgerBoard(
    board: Board,
    active: ActivePiece,
    @Suppress("UNUSED_PARAMETER") spatialEffectsEnabled: Boolean,
    showGhost: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalFunfolioColors.current.isDark

    Canvas(modifier) {
        val inset = WELL_PADDING.toPx()
        val gap = CELL_GAP.toPx()
        val cardCorner = CornerRadius(WELL_CORNER.toPx())
        val cellCorner = CELL_CORNER.toPx()
        val cellSize = (size.width - inset * 2f - gap * (Board.WIDTH - 1)) / Board.WIDTH
        val step = cellSize + gap

        drawRoundRect(scheme.surfaceContainerLow, cornerRadius = cardCorner)
        drawRoundRect(
            color = scheme.outlineVariant,
            topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
            size = Size(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
            cornerRadius = cardCorner,
            style = Stroke(1.dp.toPx()),
        )

        fun cellTopLeft(cell: Cell) = Offset(
            inset + cell.x * step,
            inset + (cell.y - Board.HIDDEN_ROWS) * step,
        )
        val tile = Size(cellSize, cellSize)

        fun drawPiece(colorId: Int, cell: Cell) {
            val topLeft = cellTopLeft(cell)
            val fill = themedPieceColor(colorId, isDark)
            drawPaperTile(fill, topLeft, tile, cornerRadius = CELL_CORNER, edge = BEVEL)
            drawPieceMark(
                mark = pieceMark(colorId),
                center = topLeft + Offset(cellSize / 2f, cellSize / 2f),
                cellSize = cellSize,
                color = inkMarkFor(fill),
            )
        }

        for (y in Board.HIDDEN_ROWS until Board.TOTAL_HEIGHT) {
            for (x in 0 until Board.WIDTH) {
                val type = board.cells[y * Board.WIDTH + x]
                val cell = Cell(x, y)
                if (type == null) {
                    drawRoundRect(scheme.surfaceVariant, cellTopLeft(cell), tile, CornerRadius(cellCorner))
                } else {
                    drawPiece(type.pieceColorId(), cell)
                }
            }
        }

        val ghost = landingPiece(active, board)
        if (showGhost && ghost.origin != active.origin) {
            val ghostColor = ghostStyle(active.type, scheme).outline
            val stroke = GHOST_STROKE.toPx()
            ghost.cells().forEach { cell ->
                if (cell.y >= Board.HIDDEN_ROWS) {
                    drawRoundRect(
                        color = ghostColor,
                        topLeft = cellTopLeft(cell) + Offset(stroke / 2f, stroke / 2f),
                        size = Size(cellSize - stroke, cellSize - stroke),
                        cornerRadius = CornerRadius(cellCorner),
                        style = Stroke(
                            width = stroke,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(cellSize * 0.18f, cellSize * 0.12f)),
                        ),
                    )
                }
            }
        }

        active.cells().forEach { cell ->
            if (cell.y >= Board.HIDDEN_ROWS) drawPiece(active.type.pieceColorId(), cell)
        }
    }
}

/** The well card: 10 dp corners and a 3 dp inset, as on the board. */
private val WELL_CORNER = 10.dp
internal val WELL_PADDING = 3.dp

/** 1.5 dp between cells. */
internal val CELL_GAP = 1.5.dp
private val CELL_CORNER = 2.dp
private val BEVEL = 1.5.dp
private val GHOST_STROKE = 1.5.dp
