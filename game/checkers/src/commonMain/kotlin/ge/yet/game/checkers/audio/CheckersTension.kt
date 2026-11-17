package ge.yet.game.checkers.audio

import ge.yet.game.checkers.domain.model.CheckersPosition
import ge.yet.game.checkers.domain.rules.CheckersColor
import kotlin.math.roundToInt

/**
 * Maps a position to the music's `intensity` control: calm on a full board, rising
 * as discs leave it, with a lift while a capture is available to the side to move.
 * The value is quantized so that only a meaningful change reaches the audio engine.
 */
internal object CheckersTension {
    const val OPENING = 0.10f
    const val FINISHED = 0.05f

    fun of(position: CheckersPosition): Float {
        if (position.isOver) return FINISHED
        val discs = position.count(CheckersColor.WHITE) + position.count(CheckersColor.BLACK)
        val sparse = ((FULL_BOARD - discs).toFloat() / (FULL_BOARD - FEW_DISCS)).coerceIn(0f, 1f)
        val capture = if (position.mustCapture.isNotEmpty()) CAPTURE_LIFT else 0f
        return quantize(OPENING + SPARSE_SPAN * sparse + capture)
    }

    private fun quantize(value: Float): Float = ((value.coerceIn(0f, 1f) * STEPS).roundToInt() / STEPS)

    private const val FULL_BOARD = 24
    /** Three discs a side or fewer: the music reaches its endgame level here. */
    private const val FEW_DISCS = 6
    private const val SPARSE_SPAN = 0.55f
    private const val CAPTURE_LIFT = 0.25f
    private const val STEPS = 20f
}
