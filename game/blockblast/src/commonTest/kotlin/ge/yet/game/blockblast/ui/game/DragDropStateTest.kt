package ge.yet.game.blockblast.ui.game

import androidx.compose.ui.geometry.Offset
import ge.yet.game.blockblast.domain.model.Grid
import ge.yet.game.blockblast.domain.model.Piece
import ge.yet.game.blockblast.domain.model.Polyomino
import ge.yet.game.blockblast.domain.model.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DragDropStateTest {

    @Test
    fun invalid_drop_transitions_from_dragging_to_returning_to_idle() {
        val state = DragDropState()
        val piece = piece()
        val sourceCenter = Offset(72f, 640f)

        state.startDrag(
            piece = piece,
            startPositionInWindow = Offset(80f, 620f),
            pieceOriginOffset = Offset(12f, 18f),
            sourcePositionInWindow = sourceCenter,
        )

        assertEquals(DragPresentation.Dragging, state.presentation)
        assertEquals(sourceCenter, state.sourcePositionInWindow)
        assertTrue(state.isDragging)

        state.beginReturn()

        assertEquals(DragPresentation.Returning, state.presentation)
        assertEquals(piece, state.draggedPiece)
        assertEquals(sourceCenter, state.sourcePositionInWindow)
        assertFalse(state.isDragging)
        assertTrue(state.isReturning)

        state.finishReturn()

        assertEquals(DragPresentation.Idle, state.presentation)
        assertNull(state.draggedPiece)
        assertEquals(Offset.Zero, state.sourcePositionInWindow)
        assertFalse(state.isReturning)
    }

    @Test
    fun return_snapshots_the_last_drag_position() {
        val state = DragDropState()
        val start = Offset(80f, 620f)
        val source = Offset(72f, 640f)

        state.startDrag(
            piece = piece(),
            startPositionInWindow = start,
            pieceOriginOffset = Offset.Zero,
            sourcePositionInWindow = source,
        )
        state.beginReturn()

        assertEquals(start, state.returnStartPositionInWindow)
        assertEquals(source, state.sourcePositionInWindow)
    }

    @Test
    fun valid_drop_ends_immediately_without_returning() {
        val state = DragDropState()

        state.startDrag(
            piece = piece(),
            startPositionInWindow = Offset(80f, 620f),
            pieceOriginOffset = Offset.Zero,
            sourcePositionInWindow = Offset(72f, 640f),
        )
        state.endDrag()

        assertEquals(DragPresentation.Idle, state.presentation)
        assertNull(state.draggedPiece)
        assertFalse(state.isReturning)
    }

    @Test
    fun the_piece_dims_only_over_grid_cells_where_it_cannot_land() {
        val state = DragDropState()
        // A single cell piece; one 40 px cell per step, no gaps, no lift. The ghost's
        // top-left sits half a cell left of and one cell above the finger.
        fun dragTo(finger: Offset, grid: Grid) {
            state.startDrag(piece(), finger, Offset.Zero, sourcePositionInWindow = Offset(0f, 900f))
            state.updateDrag(
                positionInWindow = finger,
                gridOriginInWindow = Offset.Zero,
                cellSizePx = 40f,
                gapPx = 0f,
                grid = grid,
                ghostCellSizePx = 40f,
                ghostGapPx = 0f,
                verticalLiftPx = 0f,
            )
        }
        val overCell23 = Offset(100f, 160f)
        val belowTheGrid = Offset(100f, 600f)

        dragTo(belowTheGrid, Grid())
        assertFalse(state.isOverGrid)
        assertFalse(state.isHoveringInvalid, "still over the tray: not a failed placement")
        state.endDrag()

        dragTo(overCell23, Grid().withCell(2, 3, colorId = 1))
        assertTrue(state.isOverGrid)
        assertTrue(state.isHoveringInvalid)
        state.endDrag()

        dragTo(overCell23, Grid())
        assertTrue(state.isValidPlacement)
        assertFalse(state.isHoveringInvalid)
        state.beginReturn()
        assertFalse(state.isOverGrid)
    }

    private fun piece() = Piece(
        pieceId = 1L,
        shape = Polyomino(
            id = "single",
            cells = listOf(Position(0, 0)),
        ),
        colorId = 0,
    )
}
