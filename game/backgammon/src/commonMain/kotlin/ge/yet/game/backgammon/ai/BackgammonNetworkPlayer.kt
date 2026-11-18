package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.engine.BackgammonNetwork

/**
 * Levels 4–5 over the wildbg networks (engine-decision.md "Levels").
 *
 * Level 4 rates every full play with the network and plays the best one. Level 5 takes the
 * best [topPlays] of that rating and re-rates each with the opponent's best reply averaged
 * over the 21 rolls; at the deadline it keeps the best re-rated play so far, and before the
 * first re-rating finishes it falls back to the level 4 choice.
 */
internal class BackgammonNetworkPlayer(
    private val network: BackgammonNetwork,
    private val topPlays: Int = TOP_PLAYS,
) : NetworkPlayer {
    override fun choose(
        game: BackgammonGame,
        plays: List<BackgammonPlay>,
        level: BackgammonAiLevel,
        budget: SearchBudget,
    ): BackgammonPlay? {
        val ranked = network.rank(network.candidates(plays, game.sideToMove))
        val levelFour = ranked.firstOrNull()?.first ?: return null
        if (level != BackgammonAiLevel.EXPERT || ranked.first().second == Float.NEGATIVE_INFINITY) return levelFour.play
        var best = levelFour
        var bestEquity = Float.POSITIVE_INFINITY
        for ((candidate, _) in ranked.take(topPlays)) {
            if (budget.exhausted()) break
            val equity = network.replyAveragedEquity(candidate)
            if (equity < bestEquity) {
                bestEquity = equity
                best = candidate
            }
        }
        return best.play
    }

    companion object {
        /** The plays level 5 looks deeper at (brief: the top 6). */
        const val TOP_PLAYS = 6
    }
}
