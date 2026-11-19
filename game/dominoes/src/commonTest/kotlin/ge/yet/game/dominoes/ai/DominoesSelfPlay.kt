package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesMatch
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.engine.DominoesRules
import kotlin.random.Random

/** Seeded AI-only play for the benchmark, the duels and the full-match test. */
internal object DominoesSelfPlay {
    /** The move a seat at [level] makes: its choice when it can play, else the forced Draw or Pass. */
    fun move(round: DominoesRound, level: DominoesAiLevel, random: Random, budget: SearchBudget = SearchBudget.Unlimited): DominoesMove =
        when {
            DominoesRules.canPlay(round) -> DominoesStrategy.choose(DominoesView.of(round), level, random, budget)
            DominoesRules.canDraw(round) -> DominoesMove.Draw
            else -> DominoesMove.Pass
        }

    /**
     * Plays a whole match from [seed] with one level per seat. [onTurn] sees every position
     * before its move; [onRoundEnd] every finished round. Returns the finished match.
     */
    fun playMatch(
        seed: Long,
        levels: List<DominoesAiLevel>,
        maxRounds: Int = 200,
        onTurn: (DominoesMatch) -> Unit = {},
        onRoundEnd: (DominoesMatch) -> Unit = {},
    ): DominoesMatch {
        val random = Random(seed)
        var match = DominoesRules.newMatch(levels.size, seed)
        var rounds = 0
        while (!match.isOver) {
            while (!match.round.isOver) {
                onTurn(match)
                match = DominoesRules.apply(match, move(match.round, levels[match.round.toAct], random))
            }
            onRoundEnd(match)
            rounds++
            check(rounds <= maxRounds) { "seed $seed: more than $maxRounds rounds" }
            if (!match.isOver) match = DominoesRules.nextRound(match)
        }
        return match
    }
}
