// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/inputs.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the parent directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// Rust slices became a FloatArray plus an offset.

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.Position
import ge.yet.game.backgammon.engine.wildbg.X_BAR

internal interface InputsGen {
    /** The number of inputs for the neural network. */
    val numInputs: Int

    /**
     * Fill the given slice with the neural net inputs for a single position.
     * The slice `inputs[offset until offset + numInputs]` is expected to be zeroed.
     *
     * This is the only method that needs to be implemented.
     */
    fun fillInputs(pos: Position, inputs: FloatArray, offset: Int)

    /**
     * The neural net inputs for a single position.
     *
     * The length of the returned vector matches `NUM_INPUTS`.
     */
    fun inputsForSingle(pos: Position): FloatArray = inputsForAll(listOf(pos))

    /**
     * A single vector with neural net inputs for all positions. This is useful for batch evaluation.
     *
     * The length of the returned vector is `NUM_INPUTS * positions.len()`.
     */
    fun inputsForAll(positions: List<Position>): FloatArray {
        val vec = FloatArray(numInputs * positions.size)
        positions.forEachIndexed { index, pos -> fillInputs(pos, vec, index * numInputs) }
        return vec
    }
}

/**
 * Inputs for one pip. One entry for every legal number of checkers (-15 to 15).
 *
 * Custom format, probably same as GnuBG
 * For ideas see https://stackoverflow.com/questions/32428237/board-encoding-in-tesauros-td-gammon
 */
private val TD_INPUTS: Array<FloatArray> = Array(31) { index ->
    when (val checkers = index - 15) {
        1 -> floatArrayOf(1f, 0f, 0f, 0f) // own checker (1)
        2 -> floatArrayOf(0f, 1f, 0f, 0f) // own checkers (2)
        in 3..15 -> floatArrayOf(0f, 0f, 1f, (checkers - 3).toFloat()) // own checkers (3) .. (15)
        else -> floatArrayOf(0f, 0f, 0f, 0f) // opponent checkers (-15 .. -1) and no checker
    }
}

/** 4 inputs representing a single pip from the point of view of one player. */
internal fun tdInputs(numberOfCheckers: Int): FloatArray {
    // We need to add `15` to `pip` to make sure that the index is non negative.
    val arrayIndex = numberOfCheckers + 15
    require(arrayIndex in 0 until 31) { "number of pips needs to be between -15 and 15" }
    // Using a lookup table for the 31 different cases (-15 to 15) is much faster than for example a match statement.
    return TD_INPUTS[arrayIndex]
}

/**
 * Copies TD inputs for all pips into the given slice.
 * [sign] is 1 for player `x` and -1 for the opponent `o`.
 */
private fun fillTdInputs(inputs: FloatArray, offset: Int, pips: IntArray, from: Int, until: Int, sign: Int) {
    for (index in (until - from - 1) downTo 0) {
        tdInputs(sign * pips[from + index]).copyInto(inputs, offset + 4 * index)
    }
}

internal class ContactInputsGen : InputsGen {
    override val numInputs: Int = 202

    override fun fillInputs(pos: Position, inputs: FloatArray, offset: Int) {
        inputs[offset + X_OFF] = pos.xOff.toFloat()
        inputs[offset + O_OFF] = pos.oOff.toFloat()

        // The inputs for the own player `x`
        // In an earlier implementation we messed up the order of the inputs
        // If one day there will be more inputs, streamline the next few lines:
        tdInputs(pos.pips[X_BAR]).copyInto(inputs, offset + X_BAR_PIPS)
        fillTdInputs(inputs, offset + X_PIPS, pos.pips, from = 1, until = X_BAR, sign = 1)

        // The inputs for the opponent `o`.
        fillTdInputs(inputs, offset + O_PIPS, pos.pips, from = 0, until = X_BAR, sign = -1)
    }

    /** The slice indices for the inputs */
    private companion object {
        const val X_OFF = 0
        const val O_OFF = X_OFF + 1
        const val X_BAR_PIPS = O_OFF + 1
        const val X_PIPS = X_BAR_PIPS + 4
        const val O_PIPS = X_PIPS + 24 * 4
    }
}

internal class RaceInputsGen : InputsGen {
    override val numInputs: Int = 186

    override fun fillInputs(pos: Position, inputs: FloatArray, offset: Int) {
        inputs[offset + X_OFF] = pos.xOff.toFloat()
        inputs[offset + O_OFF] = pos.oOff.toFloat()

        // The inputs for the own player `x`. No checkers on bar or on 24 during race.
        fillTdInputs(inputs, offset + X_PIPS, pos.pips, from = 1, until = 24, sign = 1)

        // The inputs for the opponent `o`. No checkers on bar or on 1 during race.
        fillTdInputs(inputs, offset + O_PIPS, pos.pips, from = 2, until = X_BAR, sign = -1)
    }

    /** The slice indices for the inputs */
    private companion object {
        const val X_OFF = 0
        const val O_OFF = X_OFF + 1
        const val X_PIPS = O_OFF + 1
        const val O_PIPS = X_PIPS + 23 * 4
    }
}
