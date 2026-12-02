package ge.yet.game.fruitmerge.ui.screen.game.input

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Touch anywhere to aim, release to drop: every move reports the horizontal
 * position as a 0..1 fraction of the width, and the release reports whether the
 * finger travelled past the touch slop (a drag) or not (a tap).
 *
 * The gesture restarts only when [enabled] changes, so pass stable callbacks.
 */
internal fun Modifier.dropInput(
    enabled: Boolean,
    onMovePreview: (Float) -> Unit,
    onDrop: (dragged: Boolean) -> Unit,
): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    fun fraction(change: PointerInputChange) = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        val touchSlopSquared = viewConfiguration.touchSlop * viewConfiguration.touchSlop
        onMovePreview(fraction(down))
        var last: PointerInputChange = down
        var dragged = false
        while (last.pressed) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            last = change
            if (change.pressed) {
                if ((change.position - down.position).getDistanceSquared() >= touchSlopSquared) dragged = true
                onMovePreview(fraction(change))
            }
        }
        onMovePreview(fraction(last))
        onDrop(dragged)
    }
}
