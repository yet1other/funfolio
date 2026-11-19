package ge.yet.game.dominoes.domain.model

import ge.yet.game.dominoes.ai.DominoesAiLevel

/** The new-match choice: you against 1, 2 or 3 AI players, all at one [level]. */
internal data class DominoesSetup(val opponents: Int, val level: DominoesAiLevel) {
    init {
        require(opponents in 1..3) { "opponents $opponents" }
    }

    val playerCount: Int get() = opponents + 1
}

/** A match in play: its id in this install, the setup, the seed it was dealt from, and the match. */
internal data class DominoesRecord(
    val matchId: Long,
    val setup: DominoesSetup,
    val seed: Long,
    val match: DominoesMatch,
) {
    val round: DominoesRound get() = match.round

    companion object {
        /** The player's seat. */
        const val HUMAN: Int = 0
    }
}
