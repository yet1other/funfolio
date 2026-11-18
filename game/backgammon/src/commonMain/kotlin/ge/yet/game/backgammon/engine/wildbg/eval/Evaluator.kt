// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/evaluator.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the parent directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// fastrand was replaced by kotlin.random.Random.

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.Dice
import ge.yet.game.backgammon.engine.wildbg.Position
import kotlin.random.Random

/**
 * [Evaluator] is one of the central parts of the engine. Implementing structs only have to
 * implement the function [Evaluator.eval], Examples are `OnnxEvaluator` and `RolloutEvaluator`.
 *
 * The function [Evaluator.evalBatch] is implemented by default, building on `eval`.
 * If there is way to optimize evaluations by looking at all legal moves at once, then don't
 * implement `eval_batch` yourself, instead implement [BatchEvaluator].
 */
internal interface Evaluator {
    /**
     * Returns a cubeless evaluation of a position.
     * Implementing types will calculate the probabilities with different strategies.
     * Examples of such strategies are a rollout or 1-ply inference of a neural net.
     */
    fun eval(pos: Position): Probabilities

    /**
     * Evaluates several positions at once. For optimization it's assumed that those positions
     * are the result of *all* legal moves following a certain position/dice combination.
     * The positions have to be switched, so they are from the point of view of the opponent, not
     * the player who would move.
     */
    fun evalBatch(positions: List<Position>): List<Pair<Position, Probabilities>> =
        positions.map { pos -> pos to eval(pos) }

    /**
     * Returns the position after applying the *best* move by equity to `pos`.
     * The returned `Position` has already switched sides.
     * This means the returned position will have the *lowest* equity of possible positions.
     */
    fun bestPositionByEquity(pos: Position, dice: Dice): Position = bestPosition(pos, dice) { it.equity() }

    /**
     * Returns the position after applying the *best* movea according to the `value` closure to `pos`.
     * The returned `Position` has already switched sides.
     * This means the returned position will have the *lowest* value of possible positions.
     */
    fun bestPosition(pos: Position, dice: Dice, value: (Probabilities) -> Float): Position {
        val positions = pos.allPositionsAfterMoving(dice)

        // Two optimizations so that we don't have to call eval_batch that often.
        // The function would also work without the next 6 lines.
        if (positions.size == 1) {
            return positions.removeAt(positions.lastIndex)
        }
        val endOfGame = positions.indexOfFirst { it.hasLost() }
        if (endOfGame >= 0) {
            return positions[endOfGame]
        }
        return evalBatch(positions)
            .map { (position, probabilities) -> position to value(probabilities) }
            .minBy { it.second }
            .first
    }

    /**
     * All legal positions after moving with the given dice.
     * Sorted, the best move/position by equity is first in the vector.
     * The positions are again from the perspective of player `x`.
     * The probabilities have switched sides, so they are from the perspective of player `x` who has to move.
     */
    fun positionsAndProbabilitiesByEquity(position: Position, dice: Dice): List<Pair<Position, Probabilities>> =
        positionsAndProbabilities(position, dice) { it.equity() }

    /**
     * All legal positions after moving with the given dice.
     * Sorted, the best move/position is first in the vector.
     * The positions are again from the perspective of player `x`.
     * The probabilities have switched sides, so they are from the perspective of player `x` who has to move.
     */
    fun positionsAndProbabilities(
        position: Position,
        dice: Dice,
        value: (Probabilities) -> Float,
    ): List<Pair<Position, Probabilities>> {
        val afterMoving = position.allPositionsAfterMoving(dice)
        return evalBatch(afterMoving)
            .map { (pos, probabilities) -> pos.sidesSwitched() to probabilities.switchSides() }
            .sortedByDescending { value(it.second) }
    }
}

/**
 * [BatchEvaluator] is a subtrait of [Evaluator]. The function [Evaluator.evalBatch] is
 * implemented by default. This trait is meant for evaluating all legal moves at once.
 *
 * An example is `OnnxEvaluator` (here: `MlpEvaluator`), where feeding several positions at once to the
 * neural net is more performant than evaluating them one by one.
 *
 * In the future, also multiply evaluators could implement this trait, deciding which positions
 * are worth to look more into at deeper plies, while others don't have to be considered further.
 */
internal interface BatchEvaluator : Evaluator {
    /** Evaluate all legal moves following a certain position/dice combination. */
    fun evalPositions(positions: List<Position>): List<Pair<Position, Probabilities>>

    override fun eval(pos: Position): Probabilities = evalPositions(listOf(pos)).last().second

    override fun evalBatch(positions: List<Position>): List<Pair<Position, Probabilities>> = evalPositions(positions)
}

internal class RandomEvaluator(private val random: Random = Random.Default) : Evaluator {
    /** Returns random probabilities. Each call will return different values. */
    override fun eval(pos: Position): Probabilities {
        val winNormal = random.nextFloat()
        val winGammon = random.nextFloat()
        val winBg = random.nextFloat()
        val loseNormal = random.nextFloat()
        val loseGammon = random.nextFloat()
        val loseBg = random.nextFloat()

        // Now we like to make sure that the different probabilities add up to 1
        val sum = winNormal + winGammon + winBg + loseNormal + loseGammon + loseBg
        return Probabilities(
            winNormal = winNormal / sum,
            winGammon = winGammon / sum,
            winBg = winBg / sum,
            loseNormal = loseNormal / sum,
            loseGammon = loseGammon / sum,
            loseBg = loseBg / sum,
        )
    }
}

/** Double for unit tests. */
internal class EvaluatorFake private constructor(private val defaultValue: Probabilities?) : Evaluator {
    private val values = HashMap<Position, Probabilities>()

    override fun eval(pos: Position): Probabilities =
        values[pos]
            // If there is no default value, it will crash, and we want that.
            ?: checkNotNull(defaultValue) { "Use of non specified position." }

    fun insert(position: Position, probabilities: Probabilities) {
        values[position] = probabilities
    }

    companion object {
        fun withNoDefault(): EvaluatorFake = EvaluatorFake(null)

        fun withDefault(probabilities: Probabilities): EvaluatorFake = EvaluatorFake(probabilities)
    }
}
