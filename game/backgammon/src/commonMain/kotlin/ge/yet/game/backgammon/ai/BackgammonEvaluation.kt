package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonSide
import kotlin.math.max

/**
 * Original hand-weighted features of a board for levels 1–3 (brief "AI"): pip count,
 * blots in reach over the 36 rolls, made points, primes, anchors, checkers on the
 * bar, home-board points and the race/contact phase.
 *
 * Everything is measured in [side]'s own numbering: [side] travels 24 → 1, its home is
 * 1..6, the opponent's home is 19..24 and the opponent's bar is point 0.
 */
internal class BackgammonFeatures(board: BackgammonBoard, side: BackgammonSide) {
    /** [side]'s checkers on its own points 0 (off) .. 25 (bar). */
    val own: IntArray = board.slots(side).toIntArray()

    /** The opponent's checkers on [side]'s points 1..24, with its bar at 0. */
    val opponent: IntArray = IntArray(26).also { array ->
        val slots = board.slots(side.opponent)
        for (n in 1..24) array[n] = slots[25 - n]
        array[0] = slots[BackgammonBoard.BAR]
    }

    val pips: Int = (1..25).sumOf { it * own[it] }

    /** The opponent's pips, in its own travel: from [side]'s point n it still has n to go; its bar is 25. */
    val opponentPips: Int = (1..24).sumOf { (25 - it) * opponent[it] } + 25 * opponent[0]

    /** Contact while [side]'s rearmost checker is still behind the opponent's rearmost one. */
    val isContact: Boolean = run {
        val rearOwn = (25 downTo 1).firstOrNull { own[it] > 0 } ?: return@run false
        val rearOpponent = (0..24).firstOrNull { opponent[it] > 0 } ?: return@run false
        rearOwn > rearOpponent
    }

    fun made(point: Int): Boolean = own[point] >= 2

    val madePoints: Int = (1..24).count { made(it) }

    /** Made points in [side]'s home board (1..6). */
    val homePoints: Int = (1..6).count { made(it) }

    /** Made points in the opponent's home board (19..24). */
    val anchors: Int = (19..24).count { made(it) }

    /** The longest run of consecutive made points. */
    val longestPrime: Int = run {
        var best = 0
        var run = 0
        for (point in 1..24) {
            run = if (made(point)) run + 1 else 0
            best = max(best, run)
        }
        best
    }

    val blots: List<Int> = (1..24).filter { own[it] == 1 }

    val bar: Int = own[BackgammonBoard.BAR]
    val opponentBar: Int = opponent[0]
    val off: Int = own[BackgammonBoard.OFF]
    val opponentOff: Int = 15 - opponent.sum()

    /**
     * Blots in reach: over the 36 rolls, the number of rolls on which the opponent can hit
     * at least one blot, and the expected pips [side] loses (a blot on n sent back costs 25 − n).
     */
    val exposure: Exposure by lazy { exposure() }

    data class Exposure(val shots: Int, val expectedLoss: Float)

    private fun exposure(): Exposure {
        if (blots.isEmpty() || !isContact) return Exposure(0, 0f)
        val attackers = (0..23).filter { opponent[it] > 0 }
        var shots = 0
        var loss = 0f
        for (d1 in 1..6) {
            for (d2 in 1..6) {
                var worst = 0
                for (blot in blots) {
                    if (attackers.any { from -> from < blot && canReach(from, blot - from, d1, d2) }) {
                        worst = max(worst, 25 - blot)
                    }
                }
                if (worst > 0) {
                    shots++
                    loss += worst
                }
            }
        }
        return Exposure(shots, loss / 36f)
    }

    /** Whether an opponent checker [distance] pips behind a blot reaches it with (d1, d2) through open points. */
    private fun canReach(from: Int, distance: Int, d1: Int, d2: Int): Boolean {
        if (distance == d1 || distance == d2) return true
        if (d1 == d2) {
            var at = from
            for (step in 1..4) {
                at += d1
                if (at == from + distance) return true
                if (at > 24 || made(at)) return false
            }
            return false
        }
        if (distance != d1 + d2) return false
        return !made(from + d1) || !made(from + d2)
    }
}

/**
 * Original weights of the level-3 evaluation; higher is better for the side evaluated.
 * Tuned against level 4 in seeded self-play duels (R7; figures in acceptance.md): the
 * point-building set won 19.6% of 1,000 games, the first draft 18.3% of 400.
 */
internal data class BackgammonWeights(
    val pip: Float = 1.0f,
    val expectedLoss: Float = 1.3f,
    val shot: Float = 0.25f,
    val madePoint: Float = 2.5f,
    val homePoint: Float = 3.5f,
    val prime: Float = 1.8f,
    val anchor: Float = 3.0f,
    val opponentOnBar: Float = 6.0f,
    val ownOnBar: Float = 7.0f,
    val raceBearOff: Float = 4.0f,
    val raceGap: Float = 8.0f,
)

internal object BackgammonEvaluation {
    val DefaultWeights = BackgammonWeights()

    /** The level-3 score of [board] for [side] after [side] has played. */
    fun score(board: BackgammonBoard, side: BackgammonSide, weights: BackgammonWeights = DefaultWeights): Float {
        val f = BackgammonFeatures(board, side)
        if (f.off == 15) return 10_000f
        val pipLead = (f.opponentPips - f.pips).toFloat()
        if (!f.isContact) {
            // Race: the opponent rolls next, so its turn is worth about 8 pips; bear-offs count.
            return weights.pip * (pipLead - weights.raceGap) + weights.raceBearOff * (f.off - f.opponentOff)
        }
        val exposure = f.exposure
        return weights.pip * pipLead -
            weights.expectedLoss * exposure.expectedLoss -
            weights.shot * exposure.shots +
            weights.madePoint * f.madePoints +
            weights.homePoint * f.homePoints +
            weights.prime * f.longestPrime * f.longestPrime +
            weights.anchor * f.anchors +
            weights.opponentOnBar * f.opponentBar -
            weights.ownOnBar * f.bar
    }
}
