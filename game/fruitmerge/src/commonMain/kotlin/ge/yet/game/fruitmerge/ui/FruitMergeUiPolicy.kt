package ge.yet.game.fruitmerge.ui

import ge.yet.game.fruitmerge.domain.engine.FruitMergeEngine
import ge.yet.game.fruitmerge.domain.model.FruitBody
import kotlin.math.PI
import kotlin.math.sin

internal data class ShakeVisualTransform(
    val translationXDp: Float,
    val rotationDegrees: Float,
)

internal data class MergeSqueeze(val scaleX: Float, val scaleY: Float)

internal fun mergePresentationProgress(elapsedSeconds: Float): Float =
    (elapsedSeconds / MERGE_PRESENTATION_SECONDS).coerceIn(0f, 1f)

internal fun mergeSqueeze(progress: Float): MergeSqueeze {
    val pulse = sin(progress.coerceIn(0f, 1f) * kotlin.math.PI.toFloat())
    return MergeSqueeze(scaleX = 1f + pulse * 0.28f, scaleY = 1f - pulse * 0.20f)
}

internal fun guideAlpha(cooldownSeconds: Float): Float =
    (1f - cooldownSeconds / GUIDE_FADE_SECONDS).coerceIn(0f, 1f)

/**
 * Gentle visual wobble derived from the physical body angle.
 * Settled pile bodies keep spinning in physics, but the renderer only shows
 * a small lean so characters never pinwheel. See step B of the fruit-motion fix.
 */
internal fun visualTiltDegrees(angleRadians: Float): Float {
    if (!angleRadians.isFinite()) return 0f
    val pi = kotlin.math.PI.toFloat()
    val twoPi = 2f * pi
    if (kotlin.math.abs(angleRadians) < 1e-6f) return 0f
    val wrapped = (((angleRadians + pi) % twoPi) + twoPi) % twoPi - pi
    if (kotlin.math.abs(wrapped) < 1e-4f) return 0f
    return (wrapped * (180f / pi)).coerceIn(-MAX_VISUAL_TILT_DEGREES, MAX_VISUAL_TILT_DEGREES)
}

/** Faces stay upright and only lean a little with the body tilt. */
internal fun faceTiltDegrees(bodyTiltDegrees: Float): Float =
    (bodyTiltDegrees * FACE_TILT_FOLLOW).coerceIn(-MAX_FACE_TILT_DEGREES, MAX_FACE_TILT_DEGREES)

/**
 * Back-to-front draw order: big fruits first, small fruits last so a small
 * fruit is never fully hidden under a big neighbour's body or crown
 * (e.g. a blueberry resting on a pineapple). Stable for equal sizes.
 */
internal fun fruitDrawOrder(bodies: List<FruitBody>): List<FruitBody> =
    bodies.sortedWith(
        compareByDescending<FruitBody> { it.level.radius }.thenBy { it.id },
    )

internal fun crateHandleRotation(stepsRemaining: Int, reducedMotion: Boolean): Float =
    shakeVisualTransform(stepsRemaining, reducedMotion).rotationDegrees * 7f

internal fun shakeVisualTransform(
    stepsRemaining: Int,
    reducedMotion: Boolean,
): ShakeVisualTransform {
    // Reduced motion: no tilt and no travel; the shake still happens in the physics.
    if (stepsRemaining <= 0 || reducedMotion) return ShakeVisualTransform(0f, 0f)
    val bounded = stepsRemaining.coerceAtMost(FruitMergeEngine.SHAKE_DURATION_STEPS)
    val progress = (FruitMergeEngine.SHAKE_DURATION_STEPS - bounded).toFloat() / FruitMergeEngine.SHAKE_DURATION_STEPS
    // Two damped swings: the sheet tilts ±2° twice and travels at most 8 dp.
    val swing = sin(progress * 2f * PI.toFloat() * SHAKE_SWINGS) * (1f - progress)
    return ShakeVisualTransform(
        translationXDp = (swing * SHAKE_MAX_TRAVEL_DP).coerceIn(-SHAKE_MAX_TRAVEL_DP, SHAKE_MAX_TRAVEL_DP),
        rotationDegrees = swing * SHAKE_MAX_TILT_DEGREES,
    )
}

internal const val SHAKE_SWINGS: Float = 2f
internal const val SHAKE_MAX_TILT_DEGREES: Float = 2f
internal const val SHAKE_MAX_TRAVEL_DP: Float = 8f
/** The merge pop, the `merge` motion token (220 ms). */
internal const val MERGE_PRESENTATION_SECONDS: Float = 0.220f
private const val GUIDE_FADE_SECONDS: Float = 0.25f
internal const val MAX_VISUAL_TILT_DEGREES: Float = 20f
internal const val FACE_TILT_FOLLOW: Float = 0.25f
internal const val MAX_FACE_TILT_DEGREES: Float = 8f

/**
 * Face-clock wrap shared by the game and result screens. Must stay an exact
 * multiple of every blink interval so wrapping never jumps a blink phase.
 * 117.6 = 28 * 4.2 = 14 * 8.4.
 */
internal const val FACE_CLOCK_WRAP_SECONDS: Float = 117.6f
internal const val FACE_CLOCK_PERIOD_MILLIS: Int = 117_600
