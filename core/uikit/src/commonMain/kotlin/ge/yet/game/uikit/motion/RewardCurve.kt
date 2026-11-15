package ge.yet.game.uikit.motion

import androidx.compose.animation.core.KeyframesSpec
import androidx.compose.animation.core.keyframes
import kotlin.math.sqrt

/**
 * The reward curve: a short anticipation hold, an overshoot, then a settle.
 * Direct feedback skips anticipation and uses [FunfolioEasing.Standard] instead.
 */
object RewardCurve {
    const val HoldScale = 0.96f
    const val OvershootScale = 1.12f
    const val SettleScale = 1f

    /** Length of the anticipation hold. */
    const val HoldMillis = 80

    /** Share of the time after the hold spent rising to the overshoot. */
    const val RiseFraction = 0.4f

    /** Overshoot peak time within a [totalMillis] curve. */
    fun peakMillis(totalMillis: Int): Int =
        HoldMillis + ((totalMillis - HoldMillis).coerceAtLeast(0) * RiseFraction).toInt()

    /** [totalMillis] stretched so the hold, peak and settle keyframes stay in order. */
    fun totalMillisFor(totalMillis: Int): Int = totalMillis.coerceAtLeast(HoldMillis + 2)

    /**
     * Keyframes for a scale that holds at [HoldScale], peaks at [overshoot] and
     * settles at 1 over [totalMillis]. A total shorter than the hold plus 2 ms
     * is stretched to keep the keyframes in order.
     */
    fun scaleSpec(totalMillis: Int, overshoot: Float = OvershootScale): KeyframesSpec<Float> {
        val total = totalMillisFor(totalMillis)
        return keyframes {
            durationMillis = total
            SettleScale at 0 using FunfolioEasing.Standard
            HoldScale at HoldMillis using FunfolioEasing.Standard
            overshoot at peakMillis(total) using FunfolioEasing.Standard
            SettleScale at total
        }
    }
}

/**
 * An area-preserving squash or stretch: `scaleX * scaleY == 1`, so a piece
 * looks pressed, not resized.
 */
data class Squash(val scaleX: Float, val scaleY: Float) {
    val area: Float get() = scaleX * scaleY

    companion object {
        val None = Squash(1f, 1f)

        /** Wider by [scaleX] and as much shorter. 1.12 gives 1.12 × 0.893. */
        fun horizontal(scaleX: Float): Squash {
            require(scaleX > 0f) { "scaleX must be positive, was $scaleX" }
            return Squash(scaleX, 1f / scaleX)
        }

        /** Taller by [scaleY] and as much narrower, for a drop stretch. */
        fun vertical(scaleY: Float): Squash {
            require(scaleY > 0f) { "scaleY must be positive, was $scaleY" }
            return Squash(1f / scaleY, scaleY)
        }

        /** Blends from [None] (0) to [target] (1) while keeping the area at 1. */
        fun lerp(target: Squash, fraction: Float): Squash {
            val t = fraction.coerceIn(0f, 1f)
            val sx = 1f + (target.scaleX - 1f) * t
            return Squash(sx, 1f / sx)
        }

        /** The squash whose axes differ by [ratio] (sx / sy) with unit area. */
        fun ofRatio(ratio: Float): Squash {
            val sx = sqrt(ratio)
            return Squash(sx, 1f / sx)
        }
    }
}
