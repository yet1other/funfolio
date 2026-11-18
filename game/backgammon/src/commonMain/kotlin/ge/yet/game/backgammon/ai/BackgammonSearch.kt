package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.engine.BackgammonRules
import kotlin.random.Random

/**
 * When to stop: the runner's deadline or a cancelled coroutine. The search checks
 * it between plays and returns the best play evaluated so far.
 */
internal fun interface SearchBudget {
    fun exhausted(): Boolean

    companion object {
        val Unlimited = SearchBudget { false }
    }
}

/** Chooses a whole-turn play for one level; levels 4–5 delegate to [network] (null falls back to level 3). */
internal class BackgammonSearch(
    private val random: Random,
    private val network: NetworkPlayer? = null,
    private val weights: BackgammonWeights = BackgammonEvaluation.DefaultWeights,
) {
    /**
     * The play for the side to move of [game] (rolled, turn not started). Never null for a
     * rolled game: a roll with no legal move gives the empty play.
     */
    fun choose(game: BackgammonGame, level: BackgammonAiLevel, budget: SearchBudget): BackgammonPlay {
        val dice = requireNotNull(game.dice) { "The AI plays after its roll" }
        val plays = if (game.turnMoves.isEmpty()) {
            BackgammonRules.legalPlays(game.board, game.sideToMove, dice)
        } else {
            BackgammonRules.remainingPlays(game)
        }
        if (plays.size <= 1) return plays.firstOrNull() ?: BackgammonPlay(emptyList(), game.board)
        return when (level) {
            BackgammonAiLevel.NOVICE -> novice(plays)
            BackgammonAiLevel.CASUAL -> casual(plays, game)
            BackgammonAiLevel.CLUB -> club(plays, game.sideToMove, budget)
            BackgammonAiLevel.STRONG, BackgammonAiLevel.EXPERT ->
                network?.choose(game, plays, level, budget) ?: club(plays, game.sideToMove, budget)
        }
    }

    /** Level 1: random legal play, but a direct bear-off when one exists. */
    private fun novice(plays: List<BackgammonPlay>): BackgammonPlay {
        val mostBorneOff = plays.maxOf { play -> play.moves.count { it.bearsOff } }
        val pool = if (mostBorneOff > 0) plays.filter { play -> play.moves.count { it.bearsOff } == mostBorneOff } else plays
        return pool[random.nextInt(pool.size)]
    }

    /** Level 2, greedy: most hits, then most points made, then fewest blots; ties at random. */
    private fun casual(plays: List<BackgammonPlay>, game: BackgammonGame): BackgammonPlay {
        val side = game.sideToMove
        val madeBefore = BackgammonFeatures(game.board, side).madePoints
        fun key(play: BackgammonPlay): Triple<Int, Int, Int> {
            val after = BackgammonFeatures(play.result, side)
            val blots = if (after.isContact) after.blots.size else 0
            return Triple(play.moves.count { it.hit } + play.moves.count { it.bearsOff }, after.madePoints - madeBefore, -blots)
        }
        val keyed = plays.map { it to key(it) }
        val best = keyed.maxOf { it.second.let { (a, b, c) -> a * 10_000 + b * 100 + c } }
        val pool = keyed.filter { (_, k) -> k.first * 10_000 + k.second * 100 + k.third == best }.map { it.first }
        return pool[random.nextInt(pool.size)]
    }

    /** Level 3, 1-ply: the best hand-weighted score over every full play. */
    private fun club(plays: List<BackgammonPlay>, side: BackgammonSide, budget: SearchBudget): BackgammonPlay {
        var best = plays.first()
        var bestScore = Float.NEGATIVE_INFINITY
        for (play in plays) {
            if (budget.exhausted() && bestScore != Float.NEGATIVE_INFINITY) break
            val score = BackgammonEvaluation.score(play.result, side, weights)
            if (score > bestScore) {
                bestScore = score
                best = play
            }
        }
        return best
    }
}

/** Levels 4–5: the wildbg network player. */
internal fun interface NetworkPlayer {
    fun choose(game: BackgammonGame, plays: List<BackgammonPlay>, level: BackgammonAiLevel, budget: SearchBudget): BackgammonPlay?
}
