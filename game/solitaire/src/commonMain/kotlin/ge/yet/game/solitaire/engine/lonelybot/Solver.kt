// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/solver.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// solveWithTracking takes the root pruner as a parameter (FullPruner by default).

package ge.yet.game.solitaire.engine.lonelybot

// before every progress you'd do at most 2*N_RANKS move
// and there would only be N_FULL_DECK + N_HIDDEN progress step
internal const val N_PLY_MAX: Int = 1024

internal enum class SearchResult { Terminated, Solved, Unsolvable, Crashed }

private class SolverCallback<P : Pruner<P>>(
    private val stats: SearchStatistics,
    private val sign: TerminateSignal,
) : Callback<P> {
    val history = IntArray(N_PLY_MAX)
    var historyLen = 0
    var result = SearchResult.Unsolvable

    override fun onWin(game: Solitaire): Control {
        result = SearchResult.Solved
        return Control.Halt
    }

    override fun onVisit(game: Solitaire, encode: Encode): Control {
        if (sign.isTerminated()) {
            result = SearchResult.Terminated
            return Control.Halt
        }

        stats.hitAState(historyLen)
        return Control.Ok
    }

    override fun onMoveGen(moveList: MoveMask, encode: Encode): Control {
        stats.hitUniqueState(historyLen, moveList.len())
        return Control.Ok
    }

    override fun onDoMove(game: Solitaire, m: Move, encode: Encode, pruner: P): Control {
        check(historyLen < N_PLY_MAX) { "history overflow" }
        history[historyLen++] = m.value
        return Control.Ok
    }

    override fun onUndoMove(m: Move, encode: Encode, res: Control) {
        if (res == Control.Ok) historyLen -= 1
        stats.finishMove(historyLen)
    }
}

/** Returns the result and, when solved, the solver moves (as `Move.value`). */
internal fun <P : Pruner<P>> solveWithTracking(
    game: Solitaire,
    stats: SearchStatistics,
    sign: TerminateSignal,
    rootPruner: P,
): Pair<SearchResult, List<Move>?> {
    val tp = TpTable()
    val callback = SolverCallback<P>(stats, sign)

    traverse(game, rootPruner, tp, callback)

    val result = callback.result
    return if (result == SearchResult.Solved) {
        result to List(callback.historyLen) { Move(callback.history[it]) }
    } else {
        result to null
    }
}

internal fun solveWithTracking(
    game: Solitaire,
    stats: SearchStatistics,
    sign: TerminateSignal,
): Pair<SearchResult, List<Move>?> = solveWithTracking(game, stats, sign, FullPruner())

internal fun solve(game: Solitaire): Pair<SearchResult, List<Move>?> =
    solveWithTracking(game, EmptySearchStats, DefaultTerminateSignal)
