// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/logic/src/bg_move.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.math.max

/**
 * `BgMove` is not used during rollouts or evaluation but only when returning moves via an API
 * This is why a new `BgMove` is always calculated based on a `old` and a resulting `new` position.
 */
internal data class BgMove(internal val details: List<MoveDetail>) {
    fun intoDetails(): List<MoveDetail> = details

    companion object {
        fun new(old: Position, new: Position, dice: Dice): BgMove = when (dice) {
            is Dice.Mixed -> newMixed(old, new, dice.dice)
            is Dice.Double -> newDouble(old, new, dice.die)
        }

        /**
         * Finds up to two pips where `more[pip] > less[pip]`.
         * Only looks at positive pips, so it ignores the opponent.
         * If `less[pip]` is negative (the opponent had a checker there), it will treat at 0, not as -1.
         */
        internal fun moreCheckers(more: Position, less: Position): Array<Int?> {
            val from = arrayOfNulls<Int>(2)
            var fromIndex = 0
            for (i in 25 downTo 1) {
                when (more.pip(i) - max(0, less.pip(i))) {
                    2 -> return arrayOf(i, i)
                    1 -> {
                        from[fromIndex] = i
                        fromIndex += 1
                    }
                    else -> Unit
                }
            }
            return from
        }
    }
}

/**
 * Single movement of one checker. We always move from bigger pips to smaller pips.
 *
 * If the same checker is moved more than once, multiple `MoveDetail`s are given.
 * Therefore: `from > to` and `from - to <= 6`.
 */
internal data class MoveDetail(
    /** The bar is represented by `25`. */
    internal val from: Int,
    /** bear off is represented by `0`. */
    internal val to: Int,
) {
    fun from(): Int = from

    fun to(): Int = to
}
