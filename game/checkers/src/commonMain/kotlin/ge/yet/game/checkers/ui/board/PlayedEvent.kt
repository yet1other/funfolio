package ge.yet.game.checkers.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * The id of the last one-shot board event that was played. The store keeps its
 * last event until the next one, so a recreated board (Android recreates the
 * Activity when the system theme changes) would otherwise play the last move,
 * its capture, its popups and flecks a second time over the settled position.
 * Kept in saveable state so it survives that recreation.
 */
@Stable
internal class PlayedEvent(initial: Long) {
    private var played by mutableLongStateOf(initial)

    /** True the first time [id] is seen, which marks it played; false for a replay. */
    fun claim(id: Long): Boolean {
        if (id == played) return false
        played = id
        return true
    }

    companion object {
        const val NONE = Long.MIN_VALUE
        val Saver: Saver<PlayedEvent, Long> = Saver(save = { it.played }, restore = { PlayedEvent(it) })
    }
}

@Composable
internal fun rememberPlayedEvent(): PlayedEvent = rememberSaveable(saver = PlayedEvent.Saver) { PlayedEvent(PlayedEvent.NONE) }
