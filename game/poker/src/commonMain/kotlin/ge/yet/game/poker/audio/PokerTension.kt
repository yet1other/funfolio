package ge.yet.game.poker.audio

import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.Street
import kotlin.math.roundToInt

/**
 * Maps the table to the music's `tension` control: low between hands; higher on later
 * streets, when the pot is large against your chips, and when a seat is all-in. Quantized to
 * steps of 0.05, so only a meaningful change reaches the audio engine.
 */
internal object PokerTension {
    const val BETWEEN_HANDS = 0.10f
    const val FINISHED = 0.05f

    fun of(record: PokerRecord): Float {
        if (record.end != null) return FINISHED
        val hand = record.hand ?: return BETWEEN_HANDS
        if (hand.isComplete) return BETWEEN_HANDS
        val street = when (hand.street) {
            Street.PREFLOP -> 0.10f
            Street.FLOP -> 0.20f
            Street.TURN -> 0.28f
            Street.RIVER -> 0.36f
        }
        val you = hand.player(PokerRecord.HUMAN)
        val pressure = if (you.live) {
            val yours = (you.stack + you.committed).coerceAtLeast(1)
            (hand.pot.toFloat() / yours).coerceIn(0f, 1f) * POT_LIFT
        } else {
            0f
        }
        val allIn = if (hand.players.any { it.allIn }) ALL_IN_LIFT else 0f
        return quantize(street + pressure + allIn)
    }

    private fun quantize(value: Float): Float = (value.coerceIn(0f, 1f) * STEPS).roundToInt() / STEPS

    private const val POT_LIFT = 0.35f
    private const val ALL_IN_LIFT = 0.20f
    private const val STEPS = 20f
}
