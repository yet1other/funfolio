package ge.yet.game.backgammon.engine

import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.engine.wildbg.Position
import ge.yet.game.backgammon.engine.wildbg.eval.Evaluator
import ge.yet.game.backgammon.engine.wildbg.eval.MultiPlyEvaluator

/**
 * Original adapter from whole-turn [BackgammonPlay]s to wildbg's evaluator layer, so the
 * AI never touches wildbg types. Equities are cubeless money equities for the opponent,
 * who rolls next (wildbg's side-switched view): lower is better for the mover.
 */
internal class BackgammonNetwork(private val evaluator: Evaluator) {
    private val multiPly = MultiPlyEvaluator(evaluator)

    /** One play's after-position as the opponent sees it, ready for evaluation. */
    class Candidate internal constructor(val play: BackgammonPlay, internal val position: Position)

    fun candidates(plays: List<BackgammonPlay>, mover: BackgammonSide): List<Candidate> =
        plays.map { Candidate(it, BackgammonRules.toPosition(it.result, mover.opponent)) }

    /**
     * Level 4 (wildbg 0-ply, `best_position_by_equity`): every candidate rated in one batch,
     * best for the mover first. A play that wins the game at once comes first.
     */
    fun rank(candidates: List<Candidate>): List<Pair<Candidate, Float>> {
        val equities = evaluator.evalBatch(candidates.map { it.position })
            .associate { (position, probabilities) -> position to probabilities.equity() }
        return candidates
            .map { candidate -> candidate to if (candidate.position.hasLost()) Float.NEGATIVE_INFINITY else equities.getValue(candidate.position) }
            .sortedBy { it.second }
    }

    /** Level 5: the opponent's best reply averaged over the 21 rolls (wildbg `MultiPlyEvaluator`). */
    fun replyAveragedEquity(candidate: Candidate): Float = multiPly.eval(candidate.position).equity()
}
