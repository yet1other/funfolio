// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/traverse.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// the hashbrown TpTable is the original LongHashSet in the parent package.

package ge.yet.game.solitaire.engine.lonelybot

import ge.yet.game.solitaire.engine.LongHashSet

internal interface TranspositionTable {
    fun clear()
    fun insert(value: Encode): Boolean
}

internal enum class Control { Halt, Skip, Ok }

internal interface Callback<P : Pruner<P>> {
    fun onWin(game: Solitaire): Control

    fun onVisit(game: Solitaire, encode: Encode): Control = Control.Ok

    fun onBacktrack(game: Solitaire, encode: Encode): Control = Control.Ok

    fun onMoveGen(moveList: MoveMask, encode: Encode): Control = Control.Ok

    fun onDoMove(game: Solitaire, m: Move, encode: Encode, pruner: P): Control = Control.Ok

    fun onUndoMove(m: Move, encode: Encode, res: Control) {}
}

/** `TpTable = HashSet<Encode, MixHasherBuilder>`. */
internal class TpTable : TranspositionTable {
    private val set = LongHashSet()

    val size: Int get() = set.size

    override fun clear() = set.clear()

    override fun insert(value: Encode): Boolean = set.add(value)

    fun remove(value: Encode): Boolean = set.remove(value)
}

// it guarantee to return the state of g back into normal state
internal fun <P : Pruner<P>> traverse(
    game: Solitaire,
    pruneInfo: P,
    tp: TranspositionTable,
    callback: Callback<P>,
): Control {
    if (game.isWin()) return callback.onWin(game)

    val encode = game.encode()

    when (callback.onVisit(game, encode)) {
        Control.Halt -> return Control.Halt
        Control.Skip -> return Control.Skip
        Control.Ok -> {}
    }

    if (!tp.insert(encode)) return Control.Ok

    val moveList = game.genMoves(true).filter(pruneInfo.pruneMoves(game))

    when (callback.onMoveGen(moveList, encode)) {
        Control.Halt -> return Control.Halt
        Control.Skip -> return Control.Skip
        Control.Ok -> {}
    }

    val broke = moveList.iterMoves { m ->
        when (callback.onDoMove(game, m, encode, pruneInfo)) {
            Control.Halt -> return@iterMoves true
            Control.Skip -> return@iterMoves false
            Control.Ok -> {}
        }

        val revM = game.reverseMove(m)
        val packed = game.doMove(m)
        val newPruneInfo = pruneInfo.update(m, revM, extraInfoOf(packed))

        val res = traverse(game, newPruneInfo, tp, callback)

        game.undoMove(m, undoInfoOf(packed))
        callback.onUndoMove(m, encode, res)

        res == Control.Halt
    }

    if (broke) return Control.Halt

    return callback.onBacktrack(game, encode)
}
