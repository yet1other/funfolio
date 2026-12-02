// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/tracking.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.solitaire.engine.lonelybot

internal interface SearchStatistics {
    fun hitAState(depth: Int)
    fun hitUniqueState(depth: Int, nMoves: Int)
    fun finishMove(depth: Int)
}

internal object EmptySearchStats : SearchStatistics {
    override fun hitAState(depth: Int) {}
    override fun hitUniqueState(depth: Int, nMoves: Int) {}
    override fun finishMove(depth: Int) {}
}

internal interface TerminateSignal {
    fun terminate() {}
    fun isTerminated(): Boolean = false
}

internal object DefaultTerminateSignal : TerminateSignal
