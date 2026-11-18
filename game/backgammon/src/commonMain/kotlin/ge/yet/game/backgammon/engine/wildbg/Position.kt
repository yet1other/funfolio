// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.math.min

internal const val NUM_OF_CHECKERS: Int = 15
internal const val X_BAR: Int = 25
internal const val O_BAR: Int = 0

/**
 * It helps performance during move generation to initialize vectors with a given capacity.
 * It also helps the compiler optimizing, when this number is the same in all places.
 * A good capacity is 128 or 256 on Apple silicon. Smaller numbers mean more reallocations.
 * Bigger numbers mean too much memory wasted.
 */
internal const val MOVES_CAPACITY: Int = 128

internal val STARTING: Position = Position(
    pips = intArrayOf(
        0, -2, 0, 0, 0, 0, 5, 0, 3, 0, 0, 0, -5, 5, 0, 0, 0, -3, 0, -5, 0, 0, 0, 0, 2, 0,
    ),
    xOff = 0,
    oOff = 0,
)

internal enum class GameResult {
    WinNormal,
    WinGammon,
    WinBg,
    LoseNormal,
    LoseGammon,
    LoseBg,
    ;

    fun reverse(): GameResult = when (this) {
        WinNormal -> LoseNormal
        WinGammon -> LoseGammon
        WinBg -> LoseBg
        LoseNormal -> WinNormal
        LoseGammon -> WinGammon
        LoseBg -> WinBg
    }
}

internal sealed interface GameState {
    data object Ongoing : GameState
    data class GameOver(val result: GameResult) : GameState
}

internal enum class OngoingPhase {
    Contact,
    Race,
}

internal sealed interface GamePhase {
    data class Ongoing(val phase: OngoingPhase) : GamePhase
    data class GameOver(val result: GameResult) : GamePhase
}

/**
 * A single position in backgammon without match information.
 * We assume two players "x" and "o".
 *
 * Array positions 25 and 0 are the bar.
 * The other array positions are the pips from the point of view of x, moving from 24 to 0.
 * A positive number means x has that many checkers on that point. Negative for o.
 * Both x_off and o_off are never negative.
 *
 * Kotlin: the Rust `Copy` value type becomes an immutable class; [pips] is never mutated after
 * construction outside this package's move helpers, which always work on a copy.
 */
internal class Position internal constructor(
    internal val pips: IntArray,
    internal val xOff: Int,
    internal val oOff: Int,
) {
    /** Will return positive value for checkers of `x`, negative value for checkers of `o`. */
    fun pip(pip: Int): Int = pips[pip]

    fun hasLost(): Boolean = oOff == NUM_OF_CHECKERS

    fun gameState(): GameState {
        if (xOff == NUM_OF_CHECKERS) {
            return if (oOff > 0) {
                GameState.GameOver(GameResult.WinNormal)
            } else if ((O_BAR until 7).any { pips[it] < 0 }) {
                GameState.GameOver(GameResult.WinBg)
            } else {
                GameState.GameOver(GameResult.WinGammon)
            }
        } else if (oOff == NUM_OF_CHECKERS) {
            return if (xOff > 0) {
                GameState.GameOver(GameResult.LoseNormal)
            } else if ((19 until X_BAR + 1).any { pips[it] > 0 }) {
                GameState.GameOver(GameResult.LoseBg)
            } else {
                GameState.GameOver(GameResult.LoseGammon)
            }
        } else {
            return GameState.Ongoing
        }
    }

    /**
     * Returns more info than `game_state` - not only whether the game is still ongoing, but also
     * whether we are already in the race phase.
     *
     * This is important for choosing the proper neural net.
     */
    fun gamePhase(): GamePhase = when (val state = gameState()) {
        is GameState.GameOver -> GamePhase.GameOver(state.result)
        GameState.Ongoing -> {
            // The index of my checker which is closest to pip 24
            val lastOwnChecker = pips.indexOfLast { it > 0 }
            check(lastOwnChecker >= 0) { "There must be a checker on a pip, otherwise the game is over" }
            // The index of opponent's checker which is closest to 1
            val lastOpponentChecker = pips.indexOfFirst { it < 0 }
            check(lastOpponentChecker >= 0) { "There must be a checker on a pip, otherwise the game is over" }
            if (lastOwnChecker > lastOpponentChecker) {
                GamePhase.Ongoing(OngoingPhase.Contact)
            } else {
                GamePhase.Ongoing(OngoingPhase.Race)
            }
        }
    }

    /** The return values have switched the sides of the players. */
    fun allPositionsAfterMoving(dice: Dice): MutableList<Position> {
        val newPositions = when (dice) {
            is Dice.Double -> allPositionsAfterDoubleMove(dice.die)
            is Dice.Mixed -> allPositionsAfterMixedMove(dice.dice)
        }
        for (i in newPositions.indices) {
            newPositions[i] = newPositions[i].sidesSwitched()
        }
        return newPositions
    }

    fun sidesSwitched(): Position {
        val switched = IntArray(26)
        for (i in 0 until 26) {
            switched[25 - i] = -pips[i]
        }
        return Position(pips = switched, xOff = oOff, oOff = xOff)
    }

    /** Rust `From<Position> for [i8; 26]`. */
    fun toPipsArray(): IntArray = pips.copyOf()

    override fun equals(other: Any?): Boolean =
        other is Position && xOff == other.xOff && oOff == other.oOff && pips.contentEquals(other.pips)

    override fun hashCode(): Int = (pips.contentHashCode() * 31 + xOff) * 31 + oOff

    /** Rust `impl fmt::Debug for Position`. */
    override fun toString(): String {
        val out = StringBuilder("Position:\n")

        // Write x:
        val x = StringBuilder("x: {")
        if (pips[X_BAR] > 0) x.append("bar:${pips[X_BAR]}, ")
        for (i in X_BAR - 1 downTo 1) {
            if (pips[i] > 0) x.append("$i:${pips[i]}, ")
        }
        if (xOff > 0) x.append("off:$xOff, ")
        x.setLength(x.length - 2) // remove last ", "
        x.append("}\n")
        out.append(x)

        // Write o:
        val o = StringBuilder("o: {")
        if (oOff > 0) o.append("off:$oOff, ")
        for (i in X_BAR - 1 downTo 1) {
            if (pips[i] < 0) o.append("$i:${-pips[i]}, ")
        }
        if (pips[O_BAR] < 0) o.append("bar:${-pips[O_BAR]}, ")
        o.setLength(o.length - 2) // remove last ", "
        o.append("}")
        out.append(o)
        return out.toString()
    }

    // Private helper methods (module-internal so the sibling files can use them, as in Rust's `pub(super)`).

    /** Only call if this move is legal. */
    internal fun cloneAndMoveSingleChecker(from: Int, die: Int): Position {
        val newPips = pips.copyOf()
        var newXOff = xOff
        newPips[from] -= 1
        if (from > die) {
            if (newPips[from - die] == -1) {
                // hit opponent
                newPips[from - die] = 1
                newPips[O_BAR] -= 1
            } else {
                // mixed move
                newPips[from - die] += 1
            }
        } else {
            // bear off
            newXOff += 1
        }
        return Position(newPips, newXOff, oOff)
    }

    /** Works for all of moves, including those from the bar */
    internal fun canMove(from: Int, die: Int): Boolean {
        return if (pips[from] < 1) {
            // no checker to move
            false
        } else if ((from == X_BAR) != (pips[X_BAR] > 0)) {
            // either trying to move from the bar without pieces there or to move elsewhere while still pieces on the bar
            false
        } else if (from > die) {
            // mixed move, no bear off
            val numberOfOpposingCheckers = pips[from - die]
            numberOfOpposingCheckers > -2
        } else if (from == die) {
            // bear off
            val checkerOutOfHomeboard = (7 until X_BAR).any { pips[it] > 0 }
            !checkerOutOfHomeboard
        } else {
            // from < die, bear off
            val checkerOnBiggerPip = (from + 1 until X_BAR).any { pips[it] > 0 }
            !checkerOnBiggerPip
        }
    }

    /**
     * Tests whether we can move a checker from a certain pip.
     * This method only does proper checks for non bearoff moves.
     * It returns `true` for all possible bear offs.
     */
    internal fun canMoveWhenBearoffIsLegal(from: Int, die: Int): Boolean {
        return if (pips[from] < 1) {
            // no checker to move
            false
        } else if (from > die) {
            // mixed move, no bear off
            val numberOfOpposingCheckers = pips[from - die]
            numberOfOpposingCheckers > -2
        } else {
            true
        }
    }

    /**
     * When iterating over the pips to find checkers to move, we can ignore certain pips because
     * moving from them is impossible.
     *
     * An example is: If there is a checker out of the home board, we can't bear off.
     * So for example with a die of 4, the smallest pip to check is the 5.
     */
    internal fun smallestPipToCheck(die: Int): Int {
        val biggestChecker = pips.indexOfLast { it > 0 }
        return if (biggestChecker < 0) {
            X_BAR + 1 // no checkers on the board
        } else if (biggestChecker > 6) {
            // bear off is impossible
            die + 1
        } else {
            // bear off might be possible
            min(biggestChecker, die)
        }
    }

    fun tryMoveSingleChecker(from: Int, die: Int): Position? =
        if (canMove(from, die)) cloneAndMoveSingleChecker(from, die) else null

    companion object {
        /**
         * Rust `impl TryFrom<[i8; 26]> for Position`.
         *
         * Use positive numbers for checkers of `x`. Use negative number for checkers of `o`.
         * Index `25` is the bar for `x`, index `0` is the the bar for `o`.
         * Checkers already off the board are calculated based on the input array.
         * Will return an error if the sum of checkers for `x` or `o` is bigger than 15.
         */
        fun tryFrom(pips: IntArray): Result<Position> {
            require(pips.size == 26)
            val xOff = NUM_OF_CHECKERS - pips.filter { it > 0 }.sum()
            val oOff = NUM_OF_CHECKERS + pips.filter { it < 0 }.sum()
            return if (xOff < 0) {
                Result.failure(IllegalArgumentException("Player x has more than 15 checkers on the board."))
            } else if (oOff < 0) {
                Result.failure(IllegalArgumentException("Player o has more than 15 checkers on the board."))
            } else if (pips[X_BAR] < 0) {
                Result.failure(IllegalArgumentException("Index 25 is the bar for player x, number of checkers needs to be positive."))
            } else if (pips[O_BAR] > 0) {
                Result.failure(IllegalArgumentException("Index 0 is the bar for player o, number of checkers needs to be negative."))
            } else {
                Result.success(Position(pips.copyOf(), xOff, oOff))
            }
        }
    }
}
