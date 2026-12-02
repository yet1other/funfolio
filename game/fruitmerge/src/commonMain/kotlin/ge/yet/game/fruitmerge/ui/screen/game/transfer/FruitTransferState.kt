package ge.yet.game.fruitmerge.ui.screen.game.transfer

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import ge.yet.game.fruitmerge.domain.model.FruitLevel
import ge.yet.game.fruitmerge.ui.fruitPreviewCenterInWindow
import ge.yet.game.uikit.coordinates.windowToViewport

/** Where the Next card draws its fruit, in window coordinates. */
@Immutable
internal data class FruitAnchor(val centerInWindow: Offset, val radius: Float)

/** One flight of the dropped fruit from the Next card to its spot over the crate. */
@Immutable
internal data class FruitTransfer(
    val id: Int,
    val level: FruitLevel,
    val sourceCenterInWindow: Offset,
    val sourceRadius: Float,
    val targetCenterInWindow: Offset,
    val targetRadius: Float,
)

/**
 * The measured window geometry of the screen (viewport, board, Next card) and
 * the fruit in flight between them. Overlays read the board through
 * [boardBoundsInViewport]; hit-testing keeps window coordinates.
 */
@Stable
internal class FruitTransferState {
    var viewportOriginInWindow by mutableStateOf(Offset.Zero)
    var boardBoundsInWindow by mutableStateOf(Rect.Zero)

    /** Null while the Next card is not composed, so no flight starts from a stale spot. */
    var nextFruitAnchor by mutableStateOf<FruitAnchor?>(null)

    var transfer by mutableStateOf<FruitTransfer?>(null)
        private set

    private var sequence = 0

    val boardBoundsInViewport: Rect
        get() = windowToViewport(rectInWindow = boardBoundsInWindow, viewportOriginInWindow = viewportOriginInWindow)

    /** Flies a [level] fruit to [previewX] over the crate; does nothing until the card and the board are laid out. */
    fun launch(level: FruitLevel, previewX: Float) {
        val anchor = nextFruitAnchor ?: return
        val board = boardBoundsInWindow
        if (board.width <= 0f || board.height <= 0f) return
        sequence += 1
        transfer = FruitTransfer(
            id = sequence,
            level = level,
            sourceCenterInWindow = anchor.centerInWindow,
            sourceRadius = anchor.radius,
            targetCenterInWindow = fruitPreviewCenterInWindow(board, previewX),
            targetRadius = level.radius * minOf(board.width, board.height),
        )
    }

    fun finish(id: Int) {
        if (transfer?.id == id) transfer = null
    }
}
