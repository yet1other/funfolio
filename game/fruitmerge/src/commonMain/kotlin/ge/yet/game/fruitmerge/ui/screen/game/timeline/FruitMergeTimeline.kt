package ge.yet.game.fruitmerge.ui.screen.game.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import ge.yet.game.fruitmerge.component.game.FruitMergeComponent
import ge.yet.game.fruitmerge.ui.ActiveFruitPresentation
import ge.yet.game.fruitmerge.ui.FACE_CLOCK_WRAP_SECONDS
import ge.yet.game.fruitmerge.ui.isExpired

/**
 * The screen's two clocks: the presentation clock that ages landing arcs,
 * merge pops and clear bursts, and the face clock that pulses fruit faces while
 * the player picks a fruit to clear.
 */
@Stable
internal class FruitMergeTimeline {
    var faceTimeSeconds by mutableFloatStateOf(0f)
        private set
    var presentationTimeSeconds by mutableFloatStateOf(0f)
        private set

    private val presentations = mutableStateListOf<ActiveFruitPresentation>()
    val activePresentations: List<ActiveFruitPresentation> get() = presentations

    private var presentationSequence = 0L

    fun present(event: FruitMergeComponent.PresentationEvent) {
        presentationSequence += 1
        presentations += ActiveFruitPresentation(
            id = presentationSequence,
            event = event,
            startedAtSeconds = presentationTimeSeconds,
        )
    }

    fun advance(elapsedSeconds: Float, pulseFaces: Boolean) {
        val now = presentationTimeSeconds + elapsedSeconds
        presentationTimeSeconds = now
        if (presentations.isNotEmpty()) presentations.removeAll { it.isExpired(now) }
        if (pulseFaces) faceTimeSeconds = (faceTimeSeconds + elapsedSeconds) % FACE_CLOCK_WRAP_SECONDS
    }
}

/**
 * Collects the component's presentation events and, while [running], steps the
 * physics once per frame (capped at 50 ms) and advances the timeline with it.
 * The face clock only runs while [clearTargeting], and never in reduced motion.
 */
@Composable
internal fun rememberFruitMergeTimeline(
    component: FruitMergeComponent,
    running: Boolean,
    reducedMotion: Boolean,
    clearTargeting: Boolean,
): FruitMergeTimeline {
    val timeline = remember(component) { FruitMergeTimeline() }
    val pulseFaces by rememberUpdatedState(!reducedMotion && clearTargeting)

    LaunchedEffect(component) {
        component.presentationEvents.collect(timeline::present)
    }
    LaunchedEffect(component, running, reducedMotion) {
        if (!running) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val elapsed = ((now - previous) / NANOS_PER_SECOND).coerceIn(0f, MAX_FRAME_SECONDS)
            previous = now
            component.frame(elapsed)
            timeline.advance(elapsed, pulseFaces)
        }
    }
    return timeline
}

private const val NANOS_PER_SECOND: Float = 1_000_000_000f
private const val MAX_FRAME_SECONDS: Float = 0.05f
