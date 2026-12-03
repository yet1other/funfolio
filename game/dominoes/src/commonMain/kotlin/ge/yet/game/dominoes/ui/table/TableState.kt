package ge.yet.game.dominoes.ui.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.Tile

/**
 * The id of the last one-shot table event the screen played, kept in saveable
 * state. The store keeps its last event until the next one, so a recreated
 * screen (Android recreates the Activity on a theme change) would otherwise
 * play the last tile, its popups and flecks again over the settled table.
 */
@Stable
internal class PlayedEvent(initial: Long) {
    private var played: Long = initial

    /** True the first time [id] is seen (and not already played by the store's count), which marks it played. */
    fun claim(id: Long, storePlayed: Long): Boolean {
        if (id == played || id <= storePlayed) {
            played = maxOf(played, id)
            return false
        }
        played = id
        return true
    }

    companion object {
        const val NONE = Long.MIN_VALUE
        val Saver: Saver<PlayedEvent, Long> = Saver(save = { it.played }, restore = { PlayedEvent(it) })
    }
}

/**
 * The event to animate now: [event] the first time it is seen, null for a
 * replay (a recreated screen, or an event the store already marks played).
 */
@Composable
internal fun rememberFreshEvent(event: DominoesVisualEvent?, storePlayed: Long): DominoesVisualEvent? {
    val played = rememberSaveable(saver = PlayedEvent.Saver) { PlayedEvent(PlayedEvent.NONE) }
    return remember(event?.id) { event?.takeIf { played.claim(it.id, storePlayed) } }
}

/**
 * Where the parts of the table sit, in the screen's own pixels, for the
 * flights, popups, drag and drop and the tutorial's spotlights. Hand-tile
 * rectangles are kept after the tile leaves the hand, so its flight can start
 * where it stood.
 */
@Stable
internal class TableAnchors {
    var mat by mutableStateOf(Rect.Zero)
    var rail by mutableStateOf(Rect.Zero)
    var hand by mutableStateOf(Rect.Zero)
    var boneyard by mutableStateOf(Rect.Zero)
    var primary by mutableStateOf(Rect.Zero)
    var layout by mutableStateOf<LineLayout?>(null)
    val handTiles = mutableStateMapOf<Tile, Rect>()
    val plates = mutableStateMapOf<Int, Rect>()

    /** The end a [tile] dropped at [finger] (screen pixels) goes to ([LineLayout.dropEnd]). */
    fun dropEnd(finger: Offset, tile: Tile, legal: Collection<LineEnd>, density: Float): LineEnd? {
        val origin = mat.topLeft
        val handInMat = Rect((hand.topLeft - origin) / density, hand.size / density)
        return layout?.dropEnd((finger - origin) / density, tile, legal, handInMat)
    }

    /** A mat-local dp rectangle of the line layout in screen pixels. */
    fun matRect(rect: Rect, density: Float): Rect =
        Rect(mat.left + rect.left * density, mat.top + rect.top * density, mat.left + rect.right * density, mat.top + rect.bottom * density)
}

/** What is in flight right now: the table tile and the hand tile the flight stands in for are not drawn in place. */
@Stable
internal class TableMotion {
    var flyingTableTile by mutableStateOf<Tile?>(null)
    var flyingHandTile by mutableStateOf<Tile?>(null)

    /** The tile being dragged from the hand and where the finger is (screen pixels). */
    var dragTile by mutableStateOf<Tile?>(null)
    var dragAt by mutableStateOf(Offset.Zero)
}
