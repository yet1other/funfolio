package ge.yet.game.backgammon.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent

/**
 * The id of the last one-shot table event the screen played, kept in saveable
 * state. The store keeps its last event until the next one, so a recreated
 * screen (Android recreates the Activity on a theme change) would otherwise
 * play the last move, its popups and flecks again over the settled position.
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
internal fun rememberFreshEvent(event: BackgammonVisualEvent?, storePlayed: Long): BackgammonVisualEvent? {
    val played = rememberSaveable(saver = PlayedEvent.Saver) { PlayedEvent(PlayedEvent.NONE) }
    return remember(event?.id) { event?.takeIf { played.claim(it.id, storePlayed) } }
}
