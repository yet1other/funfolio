package ge.yet.game.fruitmerge.ui.screen.game.hud

import androidx.compose.runtime.Immutable
import ge.yet.game.fruitmerge.domain.model.FruitMergeState
import ge.yet.game.fruitmerge.domain.model.TargetingMode

/** What the clear (bomb) and shake tools show and whether they accept a tap. */
@Immutable
internal data class FruitToolsState(
    val freeClears: Int,
    val freeShakes: Int,
    /** False while an ad is expected but cannot be shown: an exhausted tool must not be granted for free. */
    val paidActionsAvailable: Boolean,
    val hasBodies: Boolean,
    val isTargeting: Boolean,
    val shakeStepsRemaining: Int,
) {
    val isShaking: Boolean get() = shakeStepsRemaining > 0

    /** While targeting, the bomb cancels the clear, so it stays enabled. */
    val clearEnabled: Boolean get() = isTargeting || (hasBodies && (freeClears > 0 || paidActionsAvailable))

    val shakeEnabled: Boolean get() = !isTargeting && hasBodies && !isShaking && (freeShakes > 0 || paidActionsAvailable)

    companion object {
        fun from(game: FruitMergeState, paidActionsAvailable: Boolean) = FruitToolsState(
            freeClears = game.freeClears,
            freeShakes = game.freeShakes,
            paidActionsAvailable = paidActionsAvailable,
            hasBodies = game.bodies.isNotEmpty(),
            isTargeting = game.targetingMode == TargetingMode.CLEAR,
            shakeStepsRemaining = game.shakeStepsRemaining,
        )
    }
}
