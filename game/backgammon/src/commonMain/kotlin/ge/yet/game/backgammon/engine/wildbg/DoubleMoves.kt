// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position/double_moves.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.math.min

/** Returns a vector of all possible moves when rolling a double. */
internal fun Position.allPositionsAfterDoubleMove(die: Int): MutableList<Position> {
    if (pips[X_BAR] > 0 && pips[X_BAR - die] < -1) {
        // Has at least one checker on the bar but can't move it
        return mutableListOf(this)
    }

    val (position, numberOfEnteredCheckers) = positionAfterEnteringCheckers(die)
    val maxToMove = 4 - numberOfEnteredCheckers
    for (checkers in maxToMove downTo 1) {
        // Let's try to use as many dice as possible. If this doesn't work, try with less dice
        val moves = position.doubleMovesAfterEntering(die, checkers)
        if (moves.isNotEmpty()) {
            return moves
        }
    }
    return mutableListOf(position)
}

/** Returns the position after entering all possible checkers and the number of entered checkers (0 to 4) */
private fun Position.positionAfterEnteringCheckers(die: Int): Pair<Position, Int> {
    if (pips[X_BAR] == 0) {
        return this to 0
    }
    val numberOfCheckersToEnter = min(4, pips[X_BAR])
    val newPips = pips.copyOf()
    if (numberOfCheckersToEnter > 0) {
        newPips[X_BAR] -= numberOfCheckersToEnter
        if (pips[X_BAR - die] == -1) {
            newPips[O_BAR] -= 1
            newPips[X_BAR - die] = numberOfCheckersToEnter
        } else {
            newPips[X_BAR - die] += numberOfCheckersToEnter
        }
    }
    return Position(newPips, xOff, oOff) to numberOfCheckersToEnter
}

/**
 * Returns a vector of all possible moves after entering the checkers from the bar.
 * It takes into account the number of checkers that can be moved (1 to 4).
 */
private fun Position.doubleMovesAfterEntering(die: Int, nrMovableCheckers: Int): MutableList<Position> {
    val moves = ArrayList<Position>(MOVES_CAPACITY)
    for (i1 in smallestPipToCheck(die) until X_BAR) {
        if (!canMoveWhenBearoffIsLegal(i1, die)) continue
        val pos1 = cloneAndMoveSingleChecker(i1, die)
        if (nrMovableCheckers == 1) {
            moves.add(pos1)
            continue
        }
        for (i2 in pos1.smallestPipToCheck(die) until i1 + 1) {
            if (!pos1.canMoveWhenBearoffIsLegal(i2, die)) continue
            val pos2 = pos1.cloneAndMoveSingleChecker(i2, die)
            if (nrMovableCheckers == 2) {
                moves.add(pos2)
                continue
            }
            for (i3 in pos2.smallestPipToCheck(die) until i2 + 1) {
                if (!pos2.canMoveWhenBearoffIsLegal(i3, die)) continue
                val pos3 = pos2.cloneAndMoveSingleChecker(i3, die)
                if (nrMovableCheckers == 3) {
                    moves.add(pos3)
                    continue
                }
                for (i4 in pos3.smallestPipToCheck(die) until i3 + 1) {
                    if (pos3.canMoveWhenBearoffIsLegal(i4, die)) {
                        moves.add(pos3.cloneAndMoveSingleChecker(i4, die))
                    }
                }
            }
        }
    }
    return moves
}
