package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.engine.DominoesRules
import kotlin.random.Random

/**
 * Level 5: deals the hidden tiles [DEALS] times, consistent with the suits each seat showed it
 * could not play, plays every candidate tile on each deal with the level 3 policy for all
 * seats to the end of the round, and chooses the tile with the best mean round score. The round
 * score is the seat's own points when it wins the round, minus the winner's points when another
 * seat wins, and 0 after a tied block. Every candidate sees the same deals.
 */
internal object DominoesMonteCarlo {
    const val DEALS: Int = 200

    /** The chosen [play], how many deals were complete when the search stopped, and each candidate's mean. */
    data class Result(val play: DominoesMove.Play, val deals: Int, val means: List<Pair<DominoesMove.Play, Double>>)

    fun search(view: DominoesView, random: Random, budget: SearchBudget, deals: Int = DEALS): Result {
        val plays = view.legalPlays
        require(plays.isNotEmpty()) { "no legal play" }
        if (plays.size == 1) return Result(plays.single(), 0, emptyList())
        val fallback = DominoesStrategy.club(view)
        val unseen = view.unseenTiles()
        val totals = DoubleArray(plays.size)
        var done = 0
        while (done < deals && !budget.exhausted()) {
            val round = sampleRound(view, unseen, random)
            for (index in plays.indices) totals[index] += playout(round, plays[index], view.seat)
            done++
        }
        if (done == 0) return Result(fallback, 0, emptyList())
        // The best mean; on a tie, the level 3 choice, then the earlier candidate.
        var best = plays.indexOf(fallback)
        for (index in plays.indices) if (totals[index] > totals[best]) best = index
        return Result(plays[best], done, plays.mapIndexed { index, play -> play to totals[index] / done })
    }

    /**
     * One deal of the hidden tiles: the other seats get their hand counts and the boneyard the
     * rest, in random order. A seat's hand holds no tile of a suit it showed it lacks; if the
     * constraints cannot be met after [RETRIES] tries, the deal ignores them.
     */
    fun sampleRound(view: DominoesView, unseen: List<Tile>, random: Random): DominoesRound {
        val others = (0 until view.playerCount).filter { it != view.seat }
        require(unseen.size == others.sumOf { view.handCounts[it] } + view.boneyardCount) { "the counts do not match the unseen tiles" }
        val hands = deal(view, others, unseen, random, constrained = true)
            ?: deal(view, others, unseen, random, constrained = false)!!
        return DominoesRound(
            number = 1,
            leader = view.seat,
            hands = List(view.playerCount) { seat -> if (seat == view.seat) view.hand else hands.first[seat]!! },
            boneyard = hands.second,
            line = view.line,
            toAct = view.seat,
            voids = view.voids,
            requiredLead = view.requiredLead,
        )
    }

    private fun deal(
        view: DominoesView,
        others: List<Int>,
        unseen: List<Tile>,
        random: Random,
        constrained: Boolean,
    ): Pair<Map<Int, List<Tile>>, List<Tile>>? {
        // The most constrained seats choose first.
        val order = if (constrained) others.sortedByDescending { view.voids[it].size } else others
        repeat(if (constrained) RETRIES else 1) {
            val pool = unseen.shuffled(random).toMutableList()
            val hands = HashMap<Int, List<Tile>>(others.size)
            var ok = true
            for (seat in order) {
                val need = view.handCounts[seat]
                val voids = if (constrained) view.voids[seat] else emptySet()
                val hand = ArrayList<Tile>(need)
                val iterator = pool.iterator()
                while (hand.size < need && iterator.hasNext()) {
                    val tile = iterator.next()
                    if (voids.none { tile.has(it) }) {
                        hand += tile
                        iterator.remove()
                    }
                }
                if (hand.size < need) {
                    ok = false
                    break
                }
                hands[seat] = hand
            }
            if (ok) return hands to pool
        }
        return null
    }

    /** [play] by the seat to act, then level 3 for every seat to the end of the round: the round score for [seat]. */
    fun playout(start: DominoesRound, play: DominoesMove.Play, seat: Int): Double {
        var round = DominoesRules.play(start, play)
        while (!round.isOver) {
            val move: DominoesMove = when {
                DominoesRules.canPlay(round) -> DominoesStrategy.club(DominoesView.of(round))
                DominoesRules.canDraw(round) -> DominoesMove.Draw
                else -> DominoesMove.Pass
            }
            round = DominoesRules.play(round, move)
        }
        val result = round.result!!
        return when (result.winner) {
            null -> 0.0
            seat -> result.points.toDouble()
            else -> -result.points.toDouble()
        }
    }

    private const val RETRIES = 12
}
