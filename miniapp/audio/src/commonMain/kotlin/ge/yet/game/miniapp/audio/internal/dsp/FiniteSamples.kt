package ge.yet.game.miniapp.audio.internal.dsp

/*
 * Non-finite guards for the render hot path.
 *
 * `x.takeIf { it.isFinite() } ?: fallback` returns a nullable primitive, which Kotlin/Native boxes on the heap.
 * Done per sample in every voice and effect, that allocation rate made the GC stall the UI thread. These helpers
 * keep the same results without boxing.
 */

@Suppress("NOTHING_TO_INLINE")
internal inline fun Float.finiteOr(fallback: Float): Float = if (isFinite()) this else fallback

@Suppress("NOTHING_TO_INLINE")
internal inline fun Double.finiteOr(fallback: Double): Double = if (isFinite()) this else fallback

@Suppress("NOTHING_TO_INLINE")
internal inline fun Float.finiteCoerceIn(min: Float, max: Float, fallback: Float): Float =
    if (isFinite()) coerceIn(min, max) else fallback

@Suppress("NOTHING_TO_INLINE")
internal inline fun Double.finiteCoerceIn(min: Double, max: Double, fallback: Double): Double =
    if (isFinite()) coerceIn(min, max) else fallback
