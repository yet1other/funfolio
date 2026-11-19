package ge.yet.game.dominoes.audio

import ge.yet.game.dominoes.domain.model.DominoesMatch
import kotlin.math.roundToInt

/**
 * Maps the table to the music's `tension` control: low at the deal; higher when a hand is
 * small, when the boneyard is empty, and when a player nears 100. Quantized to steps of 0.05,
 * so only a meaningful change reaches the audio engine.
 */
internal object DominoesTension {
    const val DEAL = 0.10f
    const val FINISHED = 0.05f

    fun of(match: DominoesMatch): Float {
        val round = match.round
        if (match.isOver || round.isOver) return FINISHED
        val smallest = round.hands.minOf { it.size }
        val hand = when {
            smallest <= 1 -> SMALL_HAND_LIFT
            smallest == 2 -> SMALL_HAND_LIFT * 2 / 3
            smallest == 3 -> SMALL_HAND_LIFT / 3
            else -> 0f
        }
        val boneyard = if (round.boneyard.isEmpty()) BONEYARD_LIFT else 0f
        val near = ((match.scores.max() - NEAR_FROM) / (match.target - NEAR_FROM).toFloat()).coerceIn(0f, 1f) * SCORE_LIFT
        return quantize(DEAL + hand + boneyard + near)
    }

    private fun quantize(value: Float): Float = (value.coerceIn(0f, 1f) * STEPS).roundToInt() / STEPS

    private const val SMALL_HAND_LIFT = 0.30f
    private const val BONEYARD_LIFT = 0.15f
    private const val SCORE_LIFT = 0.30f
    private const val NEAR_FROM = 60
    private const val STEPS = 20f
}
