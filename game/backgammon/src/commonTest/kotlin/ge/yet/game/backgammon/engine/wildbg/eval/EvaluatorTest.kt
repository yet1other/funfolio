// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/evaluator.rs (modules `evaluator_trait_tests`, `random_evaluator_tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.Dice
import ge.yet.game.backgammon.engine.wildbg.Position
import ge.yet.game.backgammon.engine.wildbg.STARTING
import ge.yet.game.backgammon.engine.wildbg.pos
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class EvaluatorTest {
    private fun positionWithLowestEquity(): Position = pos(x = mapOf(5 to 1, 3 to 1), o = mapOf(20 to 2)).sidesSwitched()

    // Test double. Returns not so good probabilities for `expected_pos`, better for everything else.
    private fun evaluatorFake(): EvaluatorFake {
        val fake = EvaluatorFake.withDefault(Probabilities.from(floatArrayOf(0.38f, 0.2f, 0.1f, 0.12f, 0.1f, 0.1f)))
        fake.insert(positionWithLowestEquity(), Probabilities.from(floatArrayOf(0.5f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f)))
        return fake
    }

    @Test
    fun bestPositionByEquity() {
        val givenPos = pos(x = mapOf(7 to 2), o = mapOf(20 to 2))
        val evaluator = evaluatorFake()
        val bestPos = evaluator.bestPositionByEquity(givenPos, Dice.new(4, 2))
        val expected = pos(x = mapOf(5 to 1, 3 to 1), o = mapOf(20 to 2))
        assertEquals(expected.sidesSwitched(), bestPos)
    }

    /** This is basically the same test as the one above (best_position_by_equity), but with different outcome for 1 ptrs. */
    @Test
    fun bestPositionFor1ptr() {
        val givenPos = pos(x = mapOf(7 to 2), o = mapOf(20 to 2))
        val evaluator = evaluatorFake()
        val bestPos = evaluator.bestPosition(givenPos, Dice.new(4, 2)) { it.win() }
        val expected = pos(x = mapOf(7 to 1, 1 to 1), o = mapOf(20 to 2))
        assertEquals(expected.sidesSwitched(), bestPos)
    }

    @Test
    fun positionsAndProbabilitiesByEquity() {
        val givenPos = pos(x = mapOf(7 to 2), o = mapOf(20 to 2))
        val evaluator = evaluatorFake()
        val values = evaluator.positionsAndProbabilitiesByEquity(givenPos, Dice.new(4, 2))
        val (bestPosRaw, bestProbability) = values.first()
        val bestPos = bestPosRaw.sidesSwitched()
        assertEquals(evaluator.bestPositionByEquity(givenPos, Dice.new(4, 2)), bestPos)
        assertEquals(evaluator.eval(bestPos), bestProbability.switchSides())
    }

    /** This is basically the same test as the one above (positions_and_probabilities_by_equity), but with different outcome for 1 ptrs. */
    @Test
    fun positionsAndProbabilitiesFor1ptr() {
        val givenPos = pos(x = mapOf(7 to 2), o = mapOf(20 to 2))
        val evaluator = evaluatorFake()
        val values = evaluator.positionsAndProbabilities(givenPos, Dice.new(4, 2)) { it.win() }
        assertNotEquals(values.last().first, values.first().first)
        val (worstPosRaw, worstProbability) = values.last()
        val worstPos = worstPosRaw.sidesSwitched()
        assertEquals(evaluator.bestPositionByEquity(givenPos, Dice.new(4, 2)), worstPos)
        assertEquals(evaluator.eval(worstPos), worstProbability.switchSides())
    }

    @Test
    fun evalBatchEmpty() {
        val evaluator = evaluatorFake()
        val values = evaluator.evalBatch(emptyList())
        assertTrue(values.isEmpty())
    }

    @Test
    fun evalBatch() {
        val pos1 = pos(x = mapOf(7 to 2), o = mapOf(20 to 2))
        val pos2 = positionWithLowestEquity()
        val evaluator = evaluatorFake()
        val values = evaluator.evalBatch(listOf(pos1, pos2))
        assertEquals(2, values.size)
        assertEquals(pos1, values[0].first)
        assertEquals(pos2, values[1].first)
        assertEquals(evaluator.eval(pos1), values[0].second)
        assertEquals(evaluator.eval(pos2), values[1].second)
        assertNotEquals(evaluator.eval(pos2), evaluator.eval(pos1))
    }

    // Module `random_evaluator_tests`

    @Test
    fun sumIs1() {
        val evaluator = RandomEvaluator()
        val p = evaluator.eval(STARTING)
        val sum = p.winNormal + p.winGammon + p.winBg + p.loseNormal + p.loseGammon + p.loseBg
        assertTrue(abs(sum - 1.0f) < 0.0001f)
    }
}
