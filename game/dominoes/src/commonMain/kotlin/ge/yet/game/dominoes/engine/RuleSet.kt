package ge.yet.game.dominoes.engine

import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.RoundEndKind
import ge.yet.game.dominoes.domain.model.RoundResult
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.domain.model.pipCount

/**
 * The parts of a domino game that differ between games (the deal, the lead, drawing and the
 * scoring). The line of play, end matching and turn order are common and live in
 * [DominoesRules]. v1 has one implementation, [DrawGame]; Block and All Fives are for v2.
 */
internal interface RuleSet {
    /** The match is won at this score or more. */
    val target: Int

    /** True when a seat that cannot play draws from the boneyard before it may pass. */
    val drawsFromBoneyard: Boolean

    fun handSize(playerCount: Int): Int

    /** Round 1: the seat that leads and the tile it must lead. */
    fun openingLead(hands: List<List<Tile>>): Pair<Int, Tile>

    /** A later round's leader, from the round that just ended. */
    fun nextLeader(previous: DominoesRound): Int

    /** [winner] emptied its hand: the points it scores. */
    fun dominoPoints(hands: List<List<Tile>>, winner: Int): Int

    /** No seat can play and nothing can be drawn: who scores, and how much. */
    fun blockResult(hands: List<List<Tile>>): RoundResult

    /** The match winner after a round, or null to play on (including an exact tie at the top). */
    fun matchWinner(scores: List<Int>): Int?
}

/**
 * The Draw game (pagat.com "Draw Game"; Wikipedia "Dominoes", "Draw game"): 7 tiles each for
 * two players, 5 for three or four; draw until you can play; the domino scores every other
 * hand's pips; a block scores the lowest hand all the others' pips, a tie for lowest scores
 * nothing; first to 100, an exact tie at the top plays another round.
 */
internal object DrawGame : RuleSet {
    override val target: Int = 100
    override val drawsFromBoneyard: Boolean = true

    override fun handSize(playerCount: Int): Int = when (playerCount) {
        2 -> 7
        3, 4 -> 5
        else -> throw IllegalArgumentException("players $playerCount")
    }

    /** The highest double leads; with no double, the highest pip total (ties: the higher single end). */
    override fun openingLead(hands: List<List<Tile>>): Pair<Int, Tile> {
        val all = hands.flatMapIndexed { seat, hand -> hand.map { seat to it } }
        val doubles = all.filter { it.second.isDouble }
        return if (doubles.isNotEmpty()) {
            doubles.maxBy { it.second.high }
        } else {
            all.maxWith(compareBy<Pair<Int, Tile>> { it.second.pips }.thenBy { it.second.high })
        }
    }

    override fun nextLeader(previous: DominoesRound): Int {
        val result = requireNotNull(previous.result) { "the round is not over" }
        return result.winner ?: previous.nextSeat(previous.leader)
    }

    override fun dominoPoints(hands: List<List<Tile>>, winner: Int): Int =
        hands.withIndex().filter { it.index != winner }.sumOf { it.value.pipCount() }

    override fun blockResult(hands: List<List<Tile>>): RoundResult {
        val pips = hands.map { it.pipCount() }
        val lowest = pips.min()
        val holders = pips.indices.filter { pips[it] == lowest }
        if (holders.size > 1) return RoundResult(RoundEndKind.BLOCK, winner = null, points = 0, pipsLeft = pips)
        val winner = holders.single()
        return RoundResult(RoundEndKind.BLOCK, winner, points = pips.sum() - lowest, pipsLeft = pips)
    }

    override fun matchWinner(scores: List<Int>): Int? {
        val top = scores.max()
        if (top < target) return null
        val leaders = scores.indices.filter { scores[it] == top }
        return leaders.singleOrNull()
    }
}
