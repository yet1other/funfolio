package ge.yet.game.uikit.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween

/** What an animation becomes when the system asks for reduced motion. */
sealed interface ReducedMotionFallback {
    /** Jump to the end state with no animation. */
    data object Instant : ReducedMotionFallback

    /** Cross-fade of at most 150 ms; nothing moves on screen. */
    data class Fade(val durationMillis: Int) : ReducedMotionFallback {
        init {
            require(durationMillis in 1..MaxReducedFadeMillis) {
                "A reduced-motion fade lasts 1..$MaxReducedFadeMillis ms, was $durationMillis"
            }
        }
    }

    /** The platform component (M3 sheet, UIKit) already handles reduced motion. */
    data object System : ReducedMotionFallback
}

const val MaxReducedFadeMillis = 150

/**
 * One Pressed Paper motion token: its normal [durationMillis] and [easing], and
 * the [reduced] fallback. [maxDurationMillis] is set when the token is a range
 * (combo runs 400–900 ms by tier).
 */
data class MotionToken(
    val name: String,
    val durationMillis: Int,
    val easing: Easing,
    val reduced: ReducedMotionFallback,
    val maxDurationMillis: Int = durationMillis,
) {
    /**
     * The spec to animate with. With [reducedMotion], a [ReducedMotionFallback.Fade]
     * returns a linear tween meant for alpha only, and [ReducedMotionFallback.Instant]
     * returns [snap]. Callers drop any movement in reduced motion themselves.
     */
    fun <T> spec(reducedMotion: Boolean, durationMillis: Int = this.durationMillis): FiniteAnimationSpec<T> =
        if (!reducedMotion) {
            tween(durationMillis.coerceIn(this.durationMillis, maxDurationMillis), easing = easing)
        } else {
            when (val fallback = reduced) {
                ReducedMotionFallback.Instant -> snap()
                is ReducedMotionFallback.Fade -> tween(fallback.durationMillis, easing = LinearEasing)
                ReducedMotionFallback.System -> tween(durationMillis, easing = easing)
            }
        }
}

/** Easing curves from the Tokens board. */
object FunfolioEasing {
    /** Fast ease-out for direct feedback. */
    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Snap = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    /** Slight overshoot for drops and squash. */
    val Drop = CubicBezierEasing(0.3f, 1.35f, 0.5f, 1f)
    /** Pronounced overshoot for merges and rewards. */
    val Overshoot = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    val Emphasized = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
}

/** The ten Pressed Paper motion tokens. */
object MotionTokens {
    val Tap = MotionToken("tap", 80, FunfolioEasing.Standard, ReducedMotionFallback.Instant)

    /** Linear press-in; the release springs back (damping 0.7, stiffness 600). */
    val PressIn = MotionToken("press-in", 60, LinearEasing, ReducedMotionFallback.Instant)
    val Snap = MotionToken("snap", 160, FunfolioEasing.Snap, ReducedMotionFallback.Fade(120))
    val Drop = MotionToken("drop", 180, FunfolioEasing.Drop, ReducedMotionFallback.Fade(120))
    val Clear = MotionToken("clear", 280, FunfolioEasing.Standard, ReducedMotionFallback.Fade(150))
    val Merge = MotionToken("merge", 220, FunfolioEasing.Overshoot, ReducedMotionFallback.Fade(120))

    /** Anticipate 80 ms, overshoot, settle. In reduced motion: a fade and no shake. */
    val Combo = MotionToken(
        "combo", 400, FunfolioEasing.Overshoot, ReducedMotionFallback.Fade(150), maxDurationMillis = 900,
    )
    val GameOver = MotionToken("game-over", 1200, FunfolioEasing.Emphasized, ReducedMotionFallback.Fade(150))
    val PaneMove = MotionToken("pane-move", 240, FunfolioEasing.Standard, ReducedMotionFallback.Instant)
    val Sheet = MotionToken("sheet", 320, FunfolioEasing.Emphasized, ReducedMotionFallback.System)

    val all: List<MotionToken> = listOf(Tap, PressIn, Snap, Drop, Clear, Merge, Combo, GameOver, PaneMove, Sheet)

    /** Spring of the press-in release. */
    const val PressReleaseDampingRatio = 0.7f
    const val PressReleaseStiffness = 600f
}
