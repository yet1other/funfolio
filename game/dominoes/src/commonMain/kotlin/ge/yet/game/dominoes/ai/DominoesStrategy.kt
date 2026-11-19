package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.Tile
import kotlin.random.Random

/**
 * Chooses a play for the seat in a [DominoesView]. Every level reads only the view; levels 1–4
 * are deterministic for a given [Random] state, so two deals that differ only in hidden tiles
 * get the same choice. Draw and Pass are forced moves and are never chosen here.
 */
internal object DominoesStrategy {
    fun choose(view: DominoesView, level: DominoesAiLevel, random: Random, budget: SearchBudget): DominoesMove.Play {
        val plays = view.legalPlays
        require(plays.isNotEmpty()) { "no legal play" }
        if (plays.size == 1) return plays.single()
        return when (level) {
            DominoesAiLevel.NOVICE -> plays[random.nextInt(plays.size)]
            DominoesAiLevel.CASUAL -> plays.maxWith(heaviest)
            DominoesAiLevel.CLUB -> best(plays) { DominoesHeuristics.club(view, it) }
            DominoesAiLevel.STRONG -> best(plays) { DominoesHeuristics.strong(view, it) }
            DominoesAiLevel.EXPERT -> best(plays) { DominoesHeuristics.strong(view, it) } // Monte Carlo follows
        }
    }

    /** The level 3 choice; the Monte Carlo playouts use it for every seat. */
    fun club(view: DominoesView): DominoesMove.Play {
        val plays = view.legalPlays
        return if (plays.size == 1) plays.single() else best(plays) { DominoesHeuristics.club(view, it) }
    }

    private inline fun best(plays: List<DominoesMove.Play>, score: (DominoesMove.Play) -> Double): DominoesMove.Play {
        var best = plays.first()
        var bestScore = score(best)
        for (index in 1 until plays.size) {
            val play = plays[index]
            val value = score(play)
            if (value > bestScore || (value == bestScore && tieBreak.compare(play, best) > 0)) {
                best = play
                bestScore = value
            }
        }
        return best
    }

    /** Heavier tile, then the higher single end, then the right end: a total order on plays from one hand. */
    private val tieBreak: Comparator<DominoesMove.Play> =
        compareBy<DominoesMove.Play>({ it.tile.pips }, { it.tile.high }, { it.end == LineEnd.RIGHT })

    private val heaviest: Comparator<DominoesMove.Play> = tieBreak
}

/** The hand-weighted features of levels 3 and 4. Higher is better for the seat to act. */
internal object DominoesHeuristics {
    /**
     * Level 3: shed pips, keep a spread of suits in hand, play doubles while the hand is still
     * large (they fit only one suit), and keep tiles that follow on the new ends.
     */
    fun club(view: DominoesView, play: DominoesMove.Play): Double {
        val tile = play.tile
        val remaining = view.hand - tile
        val (left, right) = endsAfter(view, play)
        var score = tile.pips * PIP_WEIGHT
        score += distinctSuits(remaining) * SPREAD_WEIGHT
        if (tile.isDouble) score += if (remaining.size >= EARLY_HAND) DOUBLE_EARLY else DOUBLE_LATE
        score += remaining.count { it.has(left) || it.has(right) } * FOLLOW_WEIGHT
        return score
    }

    /**
     * Level 4: level 3, plus blocking. An opponent that showed it lacks both new ends is shut
     * out (more so for the next seat and for a seat close to dominoing); a suit with no unseen
     * tile left can be followed only by this seat.
     */
    fun strong(view: DominoesView, play: DominoesMove.Play): Double {
        var score = club(view, play)
        val (left, right) = endsAfter(view, play)
        val ends = setOf(left, right)
        for (offset in 1 until view.playerCount) {
            val seat = (view.seat + offset) % view.playerCount
            val voids = view.voids[seat]
            if (voids.isEmpty()) continue
            val shut = ends.count { it in voids }
            var weight = if (shut == ends.size) BLOCK_ALL else if (shut > 0) BLOCK_ONE else 0.0
            if (offset == 1) weight *= NEXT_SEAT_FACTOR
            if (view.handCounts[seat] <= DANGER_HAND) weight *= DANGER_FACTOR
            score += weight
        }
        val unseen = view.unseenTiles()
        val remaining = view.hand - play.tile
        for (end in ends) {
            if (unseen.none { it.has(end) } && remaining.any { it.has(end) }) score += LOCK_WEIGHT
        }
        return score
    }

    /** The open ends after [play]. */
    fun endsAfter(view: DominoesView, play: DominoesMove.Play): Pair<Int, Int> {
        val line = view.line
        if (line.isEmpty) return play.tile.low to play.tile.high
        val left = line.leftEnd!!
        val right = line.rightEnd!!
        return when (play.end) {
            LineEnd.LEFT -> play.tile.other(left) to right
            LineEnd.RIGHT -> left to play.tile.other(right)
        }
    }

    private fun distinctSuits(tiles: List<Tile>): Int {
        var mask = 0
        for (tile in tiles) mask = mask or (1 shl tile.low) or (1 shl tile.high)
        return mask.countOneBits()
    }

    private const val PIP_WEIGHT = 1.0
    private const val SPREAD_WEIGHT = 1.2
    private const val EARLY_HAND = 3
    private const val DOUBLE_EARLY = 3.0
    private const val DOUBLE_LATE = 0.5
    private const val FOLLOW_WEIGHT = 0.8
    private const val BLOCK_ALL = 3.0
    private const val BLOCK_ONE = 0.8
    private const val NEXT_SEAT_FACTOR = 1.5
    private const val DANGER_HAND = 2
    private const val DANGER_FACTOR = 2.0
    private const val LOCK_WEIGHT = 2.0
}
