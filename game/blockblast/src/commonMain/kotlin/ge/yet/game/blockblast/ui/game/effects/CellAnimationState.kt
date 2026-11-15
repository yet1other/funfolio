package ge.yet.game.blockblast.ui.game.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.motion.Squash
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Drop squash from the Block Blast board: 1.08 wide, area kept. */
internal val DropSquash: Squash = Squash.horizontal(1.08f)

/** Stagger between neighbouring cells as a cleared line folds away. */
internal const val ClearStaggerMillis = 20L

/**
 * Per-cell animation state for the Pressed Paper board: a squash on drop with
 * a one-cell ink ring, and a fold-away on clear. Values are read in the draw
 * phase by [ge.yet.game.blockblast.ui.game.BlockPiece].
 */
internal class CellAnimState {
    val scale = Animatable(1f)
    val scaleX = Animatable(1f)
    val scaleY = Animatable(1f)
    val alpha = Animatable(1f)
    val inkRing = Animatable(0f)
    val rotation = Animatable(0f)
    val translateY = Animatable(0f)

    /**
     * Valid drop: squash 1.08 × 0.93 back to 1 (area kept) over the 180 ms
     * `drop` token, and a one-cell ink ring that fades out. Reduced motion
     * keeps only a 120 ms fade of the ring.
     */
    suspend fun popIn(delayMs: Long, spatialMotionEnabled: Boolean = true) {
        reset()
        delay(delayMs)
        coroutineScope {
            launch {
                inkRing.snapTo(0.9f)
                inkRing.animateTo(
                    0f,
                    tween(if (spatialMotionEnabled) MotionTokens.Drop.durationMillis + 120 else 120, easing = LinearEasing),
                )
            }
            if (spatialMotionEnabled) {
                launch {
                    scaleX.snapTo(DropSquash.scaleX)
                    scaleX.animateTo(1f, tween(MotionTokens.Drop.durationMillis, easing = FunfolioEasing.Drop))
                }
                launch {
                    scaleY.snapTo(DropSquash.scaleY)
                    scaleY.animateTo(1f, tween(MotionTokens.Drop.durationMillis, easing = FunfolioEasing.Drop))
                }
            }
        }
    }

    /**
     * Line clear: the cell folds away (flattens vertically and fades) over the
     * 280 ms `clear` token after [delayMs], which the caller staggers by 20 ms
     * along the line. Reduced motion fades over 150 ms.
     */
    suspend fun clear(delayMs: Long, spatialMotionEnabled: Boolean = true) {
        if (!spatialMotionEnabled) {
            alpha.animateTo(0f, tween(150))
            return
        }
        delay(delayMs)
        val duration = MotionTokens.Clear.durationMillis
        coroutineScope {
            launch { scaleY.animateTo(0f, tween(duration, easing = FunfolioEasing.Standard)) }
            launch {
                delay(duration / 3L)
                alpha.animateTo(0f, tween(duration * 2 / 3, easing = FunfolioEasing.Standard))
            }
        }
    }

    suspend fun reset() {
        scale.snapTo(1f)
        scaleX.snapTo(1f)
        scaleY.snapTo(1f)
        alpha.snapTo(1f)
        inkRing.snapTo(0f)
        rotation.snapTo(0f)
        translateY.snapTo(0f)
    }
}
