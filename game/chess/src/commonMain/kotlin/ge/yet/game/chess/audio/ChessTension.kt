package ge.yet.game.chess.audio

import ge.yet.game.chess.domain.model.ChessPosition
import kotlin.math.roundToInt

/**
 * Maps a position to the music's `intensity` control: low in the opening, rising
 * as material leaves the board, with a lift while a king is in check. The value is
 * quantized so that only a meaningful change reaches the audio engine.
 */
internal object ChessTension {
    const val OPENING = 0.10f
    const val FINISHED = 0.05f

    fun of(position: ChessPosition): Float {
        if (position.isOver) return FINISHED
        val material = position.pieces.sumOf { piece -> piece?.let { ChessPosition.pawns(it.type) } ?: 0 }
        val endgame = ((FULL_MATERIAL - material).toFloat() / (FULL_MATERIAL - ENDGAME_MATERIAL)).coerceIn(0f, 1f)
        val check = if (position.inCheck) CHECK_LIFT else 0f
        return quantize(OPENING + ENDGAME_SPAN * endgame + check)
    }

    private fun quantize(value: Float): Float = ((value.coerceIn(0f, 1f) * STEPS).roundToInt() / STEPS)

    /** Both sides' starting material in pawns (kings excluded). */
    private const val FULL_MATERIAL = 78
    /** About a rook, a minor piece and four pawns each: the music reaches its endgame level here. */
    private const val ENDGAME_MATERIAL = 24
    private const val ENDGAME_SPAN = 0.6f
    private const val CHECK_LIFT = 0.28f
    private const val STEPS = 20f
}
