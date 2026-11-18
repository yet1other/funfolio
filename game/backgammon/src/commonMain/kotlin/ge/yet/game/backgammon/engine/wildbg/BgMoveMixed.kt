// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/logic/src/bg_move/mixed.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.math.max

internal fun BgMove.Companion.newMixed(old: Position, new: Position, dice: MixedDice): BgMove {
    val from = moreCheckers(old, new)
    val first = from[0]
    val second = from[1]
    val details: List<MoveDetail> = when {
        first == null && second == null -> emptyList()
        first == null -> error("BgMove: If index 0 is None, index 1 must also be None.")
        second == null -> {
            val fromPip: Int = first
            // Let's assume one checker was moved twice. Where was the stopover?
            for ((die1, die2) in listOf(dice.small() to dice.big(), dice.big() to dice.small())) {
                val position = canMoveBoth(old, fromPip, die1, fromPip - die1, die2)
                if (position != null && position == new) {
                    // In case of bear off, we want 0, not negative numbers
                    val to = max(0, fromPip - (die1 + die2))
                    return BgMove(
                        listOf(
                            MoveDetail(from = fromPip, to = fromPip - die1),
                            MoveDetail(from = fromPip - die1, to = to),
                        ),
                    )
                }
            }
            // We couldn't find one checker being moved twice. So it must have been a checker only moved once.
            for (die in listOf(dice.small(), dice.big())) {
                val position = old.tryMoveSingleChecker(fromPip, die)
                if (position != null && position == new) {
                    val to = max(0, fromPip - die)
                    return BgMove(listOf(MoveDetail(from = fromPip, to = to)))
                }
            }
            error("One of the previous if/else branches should have returned something.")
        }
        else -> {
            // Two different checkers were moved. But how exactly?
            // There are four different combinations, let's try them out:
            val combinations = listOf(
                Quad(first, dice.big(), second, dice.small()),
                Quad(first, dice.small(), second, dice.big()),
                Quad(second, dice.big(), first, dice.small()),
                Quad(second, dice.small(), first, dice.big()),
            )
            val (from1, die1, from2, die2) = combinations
                .firstOrNull { (from1, die1, from2, die2) -> canMoveBoth(old, from1, die1, from2, die2) == new }
                ?: error("some move combination should work")
            val to1 = max(0, from1 - die1)
            val to2 = max(0, from2 - die2)
            listOf(MoveDetail(from = from1, to = to1), MoveDetail(from = from2, to = to2))
        }
    }
    return BgMove(details)
}

private data class Quad(val from1: Int, val die1: Int, val from2: Int, val die2: Int)

/**
 * Checks whether it's legal to move from `from1` with `die1` and after that from `from2`
 * with `die2`. Returns the resulting position if legal.
 */
internal fun canMoveBoth(position: Position, from1: Int, die1: Int, from2: Int, die2: Int): Position? {
    if (from2 < 0) {
        return null
    }
    return position.tryMoveSingleChecker(from1, die1)?.tryMoveSingleChecker(from2, die2)
}
