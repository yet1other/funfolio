// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/Engine.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * A small computer opponent: alpha-beta search with iterative deepening; forced captures extend
 * the search. Evaluation is simple (material, advancement of men, centre control); there is no
 * transposition table and no opening book. Good enough to beat beginners and to play quickly on
 * slow phones.
 *
 * A search stops at the depth limit, the time limit ([setTimeLimitMillis]), the node limit
 * ([setNodeLimit]) or [cancel], whichever comes first, and returns the best move of
 * the last finished iteration. One instance runs one search at a time; [cancel] may be
 * called from another thread or coroutine.
 *
 * Port notes: `System.nanoTime()` became [TimeSource.Monotonic]; `java.util.Random` became
 * [kotlin.random.Random] (same algorithm shape, different number sequence).
 */
internal class Engine(private val rules: Rules, private val random: Random) {
    /** Playing strength presets: search depth and a chance of a careless (random legal) move. */
    enum class Level(internal val depth: Int, internal val careless: Float, internal val nodes: Long) {
        BEGINNER(1, .45f, 800_000),
        NOVICE(2, .18f, 800_000),
        INTERMEDIATE(4, 0f, 800_000),
        ADVANCED(6, 0f, 800_000),
        STRONG(9, 0f, 3_000_000);

        /** Maximum search depth in plies (captures extend it). */
        fun depth(): Int {
            return depth
        }

        /** Probability of playing a random legal move instead of searching. */
        fun carelessness(): Float {
            return careless
        }
    }

    @Volatile
    private var cancelled = false
    private var timeLimitMillis: Long = 2500
    private var nodeLimit: Long = -1
    private var nodes: Long = 0
    private var limit: Long = 0
    private var deadline: TimeSource.Monotonic.ValueTimeMark = TimeSource.Monotonic.markNow()
    private var lastDepth = 0

    constructor(rules: Rules) : this(rules, Random.Default)

    /** Thinking time cap per move in milliseconds (default 2500). */
    fun setTimeLimitMillis(millis: Long): Engine {
        timeLimitMillis = millis
        return this
    }

    /** Node cap per move; -1 (default) uses the level's cap, or no cap for [bestMove] with a depth. */
    fun setNodeLimit(nodes: Long): Engine {
        nodeLimit = nodes
        return this
    }

    /** Stops the running search and makes this engine return null from now on. Thread-safe. */
    fun cancel() {
        cancelled = true
    }

    fun isCancelled(): Boolean {
        return cancelled
    }

    /** Nodes visited by the last search. */
    fun lastNodeCount(): Long {
        return nodes
    }

    /** Deepest fully searched iteration of the last search (0 if the move was forced or random). */
    fun lastDepth(): Int {
        return lastDepth
    }

    /** A move for the side to move at the given level, or null when there is none or the engine was cancelled. */
    fun bestMove(p: Position, level: Level): Move? {
        val moves = rules.legalMoves(p)
        lastDepth = 0
        nodes = 0
        if (moves.isEmpty() || cancelled) return null
        if (moves.size == 1) return moves[0]
        if (random.nextFloat() < level.careless) return moves[random.nextInt(moves.size)]
        return search(p, moves, level.depth, if (nodeLimit >= 0) nodeLimit else level.nodes)
    }

    fun bestMove(game: Game, level: Level): Move? {
        return bestMove(game.position(), level)
    }

    /** The best move found within `maxDepth` plies (plus capture extensions) and the time limit. */
    fun bestMove(p: Position, maxDepth: Int): Move? {
        val moves = rules.legalMoves(p)
        lastDepth = 0
        nodes = 0
        if (moves.isEmpty() || cancelled) return null
        if (moves.size == 1) return moves[0]
        return search(p, moves, maxDepth, if (nodeLimit >= 0) nodeLimit else Long.MAX_VALUE)
    }

    private fun search(p: Position, legal: List<Move>, maxDepth: Int, nodeCap: Long): Move? {
        val moves: MutableList<Move> = ArrayList(legal)
        limit = nodeCap
        nodes = 0
        deadline = TimeSource.Monotonic.markNow() + timeLimitMillis.milliseconds
        moves.shuffle(random)
        var best = moves[0]
        var depth = 1
        while (depth <= maxDepth && !cancelled) {
            var found: Move? = null
            var alpha = -INF
            for (m in moves) {
                val score = -negamax(p.play(m), depth - 1, -INF, -alpha, 1)
                if (stopped()) break
                if (found == null || score > alpha) {
                    alpha = score
                    found = m
                }
            }
            if (stopped()) {
                if (found != null && depth > 1) best = found
                break
            }
            if (found != null) {
                best = found
                lastDepth = depth
                moves.remove(found)
                moves.add(0, found)
            }
            depth++
        }
        return if (cancelled) null else best
    }

    private fun stopped(): Boolean {
        return cancelled || nodes > limit
    }

    private fun negamax(p: Position, depth: Int, alpha: Int, beta: Int, ply: Int): Int {
        var alpha = alpha
        nodes++
        if ((nodes and 1023L) == 0L && deadline.hasPassedNow()) limit = 0
        if (stopped()) return 0
        val moves = rules.legalMoves(p)
        if (moves.isEmpty()) return -WIN + ply
        if (p.quietPlies() >= 2 * rules.kingMovesDrawLimit()) return 0
        val forced = moves[0].isCapture() || moves.size == 1
        if (depth <= 0 && (!forced || ply > 24)) return evaluate(p)
        val next = if (forced && depth <= 0) 0 else if (forced) depth else depth - 1
        for (m in moves) {
            val s = -negamax(p.play(m), next, -beta, -alpha, ply + 1)
            if (s > alpha) {
                alpha = s
                if (alpha >= beta) break
            }
        }
        return alpha
    }

    companion object {
        private const val INF = 1_000_000
        private const val WIN = 100_000

        /** Static score from the side to move's point of view (100 = one man). */
        fun evaluate(p: Position): Int {
            var score = 0
            for (sq in 0 until 64) {
                val v = p.board[sq]
                if (v == 0) continue
                val color = if (v > 0) 1 else -1
                val own = if (color == 1) Square.row(sq) else 7 - Square.row(sq)
                val c = Square.column(sq)
                var s = if (abs(v) == 2) 320 else 100 + own * own
                if (abs(v) == 1 && own == 0) s += 8
                if (c >= 2 && c <= 5 && own >= 2 && own <= 5) s += 4
                score += color * s
            }
            return score * p.side.sign()
        }
    }
}
