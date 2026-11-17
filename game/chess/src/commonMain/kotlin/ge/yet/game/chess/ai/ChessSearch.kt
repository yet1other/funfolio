package ge.yet.game.chess.ai

import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.domain.rules.ChessRules
import kotlin.random.Random
import kotlin.time.TimeSource

/** What a search found. [move] is null only when the side to move has no legal move. */
internal data class ChessSearchResult(
    val move: ChessMove?,
    /** Score of [move] in centipawns for the side to move, before noise. */
    val score: Int,
    /** Deepest completed iteration. */
    val depth: Int,
    val nodes: Long,
    val elapsedMillis: Long,
    /** True when the time limit or cancellation ended the search. */
    val stopped: Boolean,
)

/**
 * The original Chess AI: negamax alpha-beta with iterative deepening, a
 * transposition table keyed by the port's Zobrist key, move ordering (the table
 * move, captures by MVV-LVA, promotions, two killer moves per ply, then the
 * rest) and a quiescence search on captures. It reads and changes the position
 * only through [ChessRules] (`playUnchecked`/`undoMove`).
 *
 * Time and [isActive] are checked every [CHECK_INTERVAL] nodes; when either says
 * stop, the search unwinds and returns the best move of the last completed
 * iteration. One instance is used by one search at a time.
 */
internal class ChessSearch(
    private val random: Random = Random.Default,
) {
    private class Stop : RuntimeException()

    private var table = TranspositionTable(12)
    private val killers = Array(MAX_PLY) { IntArray(2) }
    private var nodes = 0L
    private var start: TimeSource.Monotonic.ValueTimeMark = TimeSource.Monotonic.markNow()
    private var limitMillis = 0L
    private var active: () -> Boolean = { true }
    private var quiescence = true
    private val scratch = IntArray(64)

    fun search(
        rules: ChessRules,
        level: ChessAiLevel,
        isActive: () -> Boolean = { true },
        withNoise: Boolean = true,
    ): ChessSearchResult {
        start = TimeSource.Monotonic.markNow()
        limitMillis = level.maxThinkMillis
        active = isActive
        quiescence = level.quiescence
        nodes = 0
        if (table.bits != level.tableBits) table = TranspositionTable(level.tableBits) else table.clear()
        killers.forEach { it.fill(0) }

        val position = rules.copy()
        val rootMoves = position.legalMoves()
        if (rootMoves.isEmpty()) return result(null, 0, 0, stopped = false)
        if (rootMoves.size == 1) return result(rootMoves[0], 0, 0, stopped = false)

        val noisy = withNoise && (level.noiseCentipawns > 0 || level.topN > 1)
        var bestMove = rootMoves[0]
        var bestScore = -INF
        var completedDepth = 0
        var lastScores: IntArray? = null
        var order = rootMoves.toMutableList()
        var stopped = false

        try {
            for (depth in 1..level.maxDepth) {
                // Do not start an iteration that is unlikely to finish.
                if (depth > 1 && elapsedMillis() * 2 > limitMillis) break
                val scores = IntArray(order.size)
                var alpha = -INF
                var iterationBest = order[0]
                for ((index, move) in order.withIndex()) {
                    position.playUnchecked(move)
                    val score = try {
                        if (noisy) {
                            -negamax(position, depth - 1, -INF, INF, 1)
                        } else {
                            -negamax(position, depth - 1, -INF, -alpha, 1)
                        }
                    } finally {
                        position.undoMove()
                    }
                    scores[index] = score
                    if (score > alpha) {
                        alpha = score
                        iterationBest = move
                    }
                }
                bestMove = iterationBest
                bestScore = alpha
                completedDepth = depth
                // Search the best move first in the next iteration.
                val ranked = order.indices.sortedByDescending { scores[it] }
                order = ranked.map { order[it] }.toMutableList()
                lastScores = IntArray(ranked.size) { scores[ranked[it]] }
                if (bestScore >= MATE - MAX_PLY) break // found a forced mate
            }
        } catch (_: Stop) {
            stopped = true
        }

        if (noisy && lastScores != null) {
            val noise = level.noiseCentipawns
            val noisyScores = order.indices.map { index ->
                index to lastScores[index] + if (noise > 0) random.nextInt(-noise, noise + 1) else 0
            }.sortedByDescending { it.second }
            val pick = noisyScores[random.nextInt(minOf(level.topN, noisyScores.size))].first
            return result(order[pick], lastScores[pick], completedDepth, stopped)
        }
        return result(bestMove, bestScore, completedDepth, stopped)
    }

    private fun result(move: ChessMove?, score: Int, depth: Int, stopped: Boolean) = ChessSearchResult(
        move = move,
        score = score,
        depth = depth,
        nodes = nodes,
        elapsedMillis = elapsedMillis(),
        stopped = stopped,
    )

    private fun elapsedMillis(): Long = start.elapsedNow().inWholeMilliseconds

    private fun tick() {
        nodes++
        if (nodes and (CHECK_INTERVAL - 1).toLong() == 0L) {
            if (!active() || elapsedMillis() >= limitMillis) throw Stop()
        }
    }

    private fun negamax(position: ChessRules, depth: Int, alphaIn: Int, beta: Int, ply: Int): Int {
        tick()
        var alpha = alphaIn
        // Inside the search a position seen before is scored as a draw.
        if (position.repetitionCount() >= 2 || position.isInsufficientMaterial) return 0
        val inCheck = position.isCheck
        if (depth <= 0 && !inCheck) return if (quiescence) quiesce(position, alpha, beta, ply) else ChessEvaluation.evaluate(position, scratch)

        val key = position.zobristKey
        val entry = table.probe(key)
        var tableMove = 0
        if (entry >= 0) {
            tableMove = table.move(entry)
            if (table.depth(entry) >= depth) {
                val stored = fromTable(table.score(entry), ply)
                when (table.flag(entry)) {
                    TranspositionTable.EXACT -> return stored
                    TranspositionTable.LOWER -> if (stored >= beta) return stored
                    TranspositionTable.UPPER -> if (stored <= alpha) return stored
                }
            }
        }

        val moves = position.legalMoves()
        if (moves.isEmpty()) return if (inCheck) -MATE + ply else 0
        if (position.isFiftyMoveRule) return 0
        val searchDepth = if (inCheck) depth.coerceAtLeast(1) else depth // check extension at the horizon
        val ordered = order(position, moves, tableMove, ply)

        var best = -INF
        var bestCode = 0
        for (move in ordered) {
            position.playUnchecked(move)
            val score = try {
                -negamax(position, searchDepth - 1, -beta, -alpha, ply + 1)
            } finally {
                position.undoMove()
            }
            if (score > best) {
                best = score
                bestCode = encode(move)
            }
            if (score > alpha) alpha = score
            if (alpha >= beta) {
                if (!position.isCapture(move) && ply < MAX_PLY) {
                    val code = encode(move)
                    if (killers[ply][0] != code) {
                        killers[ply][1] = killers[ply][0]
                        killers[ply][0] = code
                    }
                }
                break
            }
        }
        val flag = when {
            best <= alphaIn -> TranspositionTable.UPPER
            best >= beta -> TranspositionTable.LOWER
            else -> TranspositionTable.EXACT
        }
        table.store(key, depth, toTable(best, ply), flag, bestCode)
        return best
    }

    private fun quiesce(position: ChessRules, alphaIn: Int, beta: Int, ply: Int): Int {
        tick()
        val standPat = ChessEvaluation.evaluate(position, scratch)
        if (standPat >= beta) return standPat
        var alpha = maxOf(alphaIn, standPat)
        if (ply >= MAX_PLY - 1) return alpha
        val captures = order(position, position.legalCaptures(), 0, ply)
        for (move in captures) {
            // Delta pruning: skip a capture that cannot lift the score to alpha even when free.
            val gain = (position.capturedBy(move)?.type?.value ?: 0) +
                (if (move.promotion != null) move.promotion.value - ChessPieceType.PAWN.value else 0)
            if (standPat + gain + DELTA_MARGIN <= alpha) continue
            position.playUnchecked(move)
            val score = try {
                -quiesce(position, -beta, -alpha, ply + 1)
            } finally {
                position.undoMove()
            }
            if (score >= beta) return score
            if (score > alpha) alpha = score
        }
        return alpha
    }

    /** Table move, then MVV-LVA captures, promotions, killers, the rest. Sorted in place, no boxing. */
    private fun order(position: ChessRules, moves: List<ChessMove>, tableMove: Int, ply: Int): List<ChessMove> {
        if (moves.size < 2) return moves
        val array = moves.toTypedArray()
        val scores = IntArray(array.size)
        val killer0 = if (ply < MAX_PLY) killers[ply][0] else 0
        val killer1 = if (ply < MAX_PLY) killers[ply][1] else 0
        for (index in array.indices) {
            val move = array[index]
            val code = encode(move)
            val victim = position.capturedBy(move)
            scores[index] = when {
                code == tableMove && tableMove != 0 -> 1_000_000
                victim != null -> {
                    val attacker = position.pieceAt(move.from)?.type?.value ?: 0
                    100_000 + victim.type.value * 10 - attacker / 10
                }
                move.promotion == ChessPieceType.QUEEN -> 90_000
                code == killer0 -> 50_000
                code == killer1 -> 49_000
                else -> 0
            }
        }
        // Insertion sort, stable, descending: move lists are short.
        for (i in 1 until array.size) {
            val move = array[i]
            val score = scores[i]
            var j = i - 1
            while (j >= 0 && scores[j] < score) {
                scores[j + 1] = scores[j]
                array[j + 1] = array[j]
                j--
            }
            scores[j + 1] = score
            array[j + 1] = move
        }
        return array.asList()
    }

    companion object {
        const val CHECK_INTERVAL = 2_048
        const val MATE = 100_000
        const val INF = 1_000_000
        const val MAX_PLY = 96
        private const val DELTA_MARGIN = 200

        private const val MATE_BOUND = MATE - MAX_PLY

        /** Mate scores are stored relative to the node, so a transposition at another ply reads the right distance. */
        fun toTable(score: Int, ply: Int): Int = when {
            score > MATE_BOUND -> score + ply
            score < -MATE_BOUND -> score - ply
            else -> score
        }

        fun fromTable(score: Int, ply: Int): Int = when {
            score > MATE_BOUND -> score - ply
            score < -MATE_BOUND -> score + ply
            else -> score
        }

        fun encode(move: ChessMove): Int =
            1 + move.from + (move.to shl 6) + ((move.promotion?.ordinal?.plus(1) ?: 0) shl 12)
    }
}

/**
 * A fixed-size replace-always transposition table: 2^[bits] entries keyed by
 * the port's Zobrist key.
 */
internal class TranspositionTable(val bits: Int) {
    private val size = 1 shl bits
    private val mask = (size - 1).toLong()
    private val keys = LongArray(size)
    private val scores = IntArray(size)
    private val depths = ByteArray(size)
    private val flags = ByteArray(size)
    private val moves = IntArray(size)
    private val used = BooleanArray(size)

    fun clear() {
        used.fill(false)
    }

    /** The entry index for [key], or -1. */
    fun probe(key: Long): Int {
        val index = (key and mask).toInt()
        return if (used[index] && keys[index] == key) index else -1
    }

    fun store(key: Long, depth: Int, score: Int, flag: Byte, move: Int) {
        val index = (key and mask).toInt()
        keys[index] = key
        scores[index] = score
        depths[index] = depth.coerceIn(0, 127).toByte()
        flags[index] = flag
        moves[index] = move
        used[index] = true
    }

    fun score(index: Int): Int = scores[index]
    fun depth(index: Int): Int = depths[index].toInt()
    fun flag(index: Int): Byte = flags[index]
    fun move(index: Int): Int = moves[index]

    companion object {
        const val EXACT: Byte = 0
        const val LOWER: Byte = 1
        const val UPPER: Byte = 2
    }
}
