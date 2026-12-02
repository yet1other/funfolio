package ge.yet.game.solitaire.audio

import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.SolitaireState
import kotlin.math.roundToInt

/** The music's tension: the share of cards on the foundations, in steps of [STEP]; 1 during the automatic finish. */
internal object SolitaireTension {
    const val STEP = 0.05f

    fun of(state: SolitaireState, finishing: Boolean = false): Float {
        if (finishing || state.isWon) return 1f
        val share = state.foundationCount.toFloat() / Card.DECK_SIZE
        val steps = (share / STEP).roundToInt()
        return (steps * STEP).coerceIn(0f, 1f)
    }
}
