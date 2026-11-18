// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position/mixed_moves.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.math.max

/**
 * Returns all legal positions after rolling a double and then moving.
 * The return values have not switched sides yet.
 */
internal fun Position.allPositionsAfterMixedMove(dice: MixedDice): MutableList<Position> =
    when (pips[X_BAR]) {
        0 -> movesWith0CheckersOnBar(dice)
        1 -> movesWith1CheckerOnBar(dice)
        else -> movesWith2CheckersOnBar(dice)
    }

/** Mixed moves with exactly 1 checker on the bar. */
private fun Position.movesWith1CheckerOnBar(dice: MixedDice): MutableList<Position> {
    val moves = ArrayList<Position>(MOVES_CAPACITY)
    var enterBig: Position? = null
    var enterSmall: Position? = null

    if (canEnter(dice.big)) {
        val position = cloneAndEnterSingleChecker(dice.big)
        enterBig = position
        for (i in dice.small + 1 until X_BAR) {
            if (position.canMoveWhenBearoffIsLegal(i, dice.small)) {
                moves.add(position.cloneAndMoveSingleChecker(i, dice.small))
            }
        }
    }

    val differentOutcomes = pips[X_BAR - dice.big] < 0 || pips[X_BAR - dice.small] < 0
    if (canEnter(dice.small)) {
        val position = cloneAndEnterSingleChecker(dice.small)
        enterSmall = position
        val range: Sequence<Int> = if (differentOutcomes) {
            (dice.big + 1 until X_BAR).asSequence()
        } else {
            // In case move a single checker with both dice, we don't want to count that twice.
            (dice.big + 1 until X_BAR - dice.small).asSequence() + (X_BAR - dice.small + 1 until X_BAR).asSequence()
        }
        range.forEach { i ->
            if (position.canMoveWhenBearoffIsLegal(i, dice.big)) {
                moves.add(position.cloneAndMoveSingleChecker(i, dice.big))
            }
        }
    }

    if (moves.isEmpty()) {
        if (enterBig != null) {
            moves.add(enterBig)
        } else if (enterSmall != null) {
            moves.add(enterSmall)
        } else {
            moves.add(this)
        }
    }
    return moves
}

/** Mixed moves with no checkers on the bar. */
private fun Position.movesWith0CheckersOnBar(dice: MixedDice): MutableList<Position> {
    // Let's try to find moves where both dice are used.
    val moves = twoCheckerMoves(dice)
    if (moves.isEmpty()) {
        // No moves found with both dice used, so let's try the bigger die only.
        oneCheckerMoves(dice.big, moves)
        if (moves.isEmpty()) {
            // No moves found with the bigger die used, so let's try the smaller one.
            oneCheckerMoves(dice.small, moves)
            if (moves.isEmpty()) {
                // The player can't move any checker, so we return the identical position.
                moves.add(this)
            }
        }
    }
    return moves
}

/**
 * All positions after moving a single checker once. If no move is possible it returns `None`.
 * So if the return value is not `None`, the Vector is not empty.
 */
private fun Position.oneCheckerMoves(die: Int, moves: MutableList<Position>) {
    for (i in smallestPipToCheck(die) until X_BAR) {
        if (canMoveWhenBearoffIsLegal(i, die)) {
            moves.add(cloneAndMoveSingleChecker(i, die))
        }
    }
}

/** All moves with no checkers on the bar where two checkers can be moved. */
private fun Position.twoCheckerMoves(dice: MixedDice): MutableList<Position> {
    val moves = ArrayList<Position>(MOVES_CAPACITY)

    // All moves where the `small` die is moved first
    for (i in X_BAR - 1 downTo smallestPipToCheck(dice.small)) {
        if (canMoveWhenBearoffIsLegal(i, dice.small)) {
            val position = cloneAndMoveSingleChecker(i, dice.small)
            for (j in i downTo position.smallestPipToCheck(dice.big)) {
                if (position.canMoveWhenBearoffIsLegal(j, dice.big)) {
                    moves.add(position.cloneAndMoveSingleChecker(j, dice.big))
                }
            }
        }
    }

    // All moves where the `big` die is moved first
    val smallestPipToCheck = smallestPipToCheck(dice.big)
    if (smallestPipToCheck > dice.small) {
        // If the smallest pip to check is not bigger than the smaller dice, it's a bear off
        // where we are forced to bear off two checkers not matter with which die we start.
        // This case was already covered when `small` was moved first.
        for (i in smallestPipToCheck until X_BAR) {
            if (canMoveWhenBearoffIsLegal(i, dice.big)) {
                val position = cloneAndMoveSingleChecker(i, dice.big)
                val differentOutcomes = i >= dice.big &&
                    (pips[i - dice.big] < 0 || pips[i - dice.small] < 0)
                val smallestPip = position.smallestPipToCheck(dice.small)
                val range: Sequence<Int> = if (differentOutcomes) {
                    (smallestPip until i).asSequence()
                } else {
                    // If we move a single checker with both dice, this position was already
                    // included above when `small` was moved first. So we omit it here.
                    val omittedPip = max(0, i - dice.big) // Rust `saturating_sub`
                    (smallestPip until omittedPip).asSequence() + (max(smallestPip, omittedPip + 1) until i).asSequence()
                }
                range.forEach { j ->
                    if (position.canMoveWhenBearoffIsLegal(j, dice.small)) {
                        moves.add(position.cloneAndMoveSingleChecker(j, dice.small))
                    }
                }
            }
        }
    }

    return moves
}

/** All moves (well, exactly one) when at least two checkers are on the bar. */
private fun Position.movesWith2CheckersOnBar(dice: MixedDice): MutableList<Position> {
    var position = this
    if (position.canEnter(dice.big)) {
        position = position.cloneAndEnterSingleChecker(dice.big)
    }
    if (position.canEnter(dice.small)) {
        position = position.cloneAndEnterSingleChecker(dice.small)
    }
    return mutableListOf(position)
}

internal fun Position.canEnter(die: Int): Boolean = pips[X_BAR - die] > -2

/** Rust `clone_and_enter_single_checker` together with `enter_single_checker`, which mutated a copy. */
internal fun Position.cloneAndEnterSingleChecker(die: Int): Position {
    val newPips = pips.copyOf()
    newPips[X_BAR] -= 1
    if (newPips[X_BAR - die] == -1) {
        // hit opponent
        newPips[X_BAR - die] = 1
        newPips[O_BAR] -= 1
    } else {
        // no hitting
        newPips[X_BAR - die] += 1
    }
    return Position(newPips, xOff, oOff)
}
