// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/multiply.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase; OnnxEvaluator became MlpEvaluator over the converted networks.

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.pos
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MultiPlyEvaluatorTest {
    @Test
    fun equityIsAverageOf1plyAheadEquities() {
        val evaluator = TestNetworks.composite()

        // From this position `x` will always win, unless the roll is 2-1, 3-1 or 1-1.
        val position = pos(x = mapOf(5 to 1), o = mapOf(24 to 1))

        // That's the position after the roll 2-1. We switch sides to see it from the perspective of `o`.
        val loserPosition1 = pos(x = mapOf(2 to 1), o = mapOf(24 to 1)).sidesSwitched()
        val loserEquity1 = evaluator.eval(loserPosition1).equity()

        // That's the position after the roll 3-1 or 1-1. We switch sides to see it from the perspective of `o`.
        val loserPosition2 = pos(x = mapOf(1 to 1), o = mapOf(24 to 1)).sidesSwitched()
        val loserEquity2 = evaluator.eval(loserPosition2).equity()

        val multi = MultiPlyEvaluator(evaluator)

        val probabilitiesMulti = multi.eval(position)
        val multiEquity = probabilitiesMulti.equity()
        // In 31 of 36 cases the equity is 1.0 because we win. In the other cases the reversed loser_equity is taken.
        val expectedEquity = ((-2.0f * loserEquity1 - 3.0f * loserEquity2) + 31.0f) / 36.0f

        assertTrue(abs(multiEquity - expectedEquity) < 0.0000001f, "$multiEquity vs $expectedEquity")
    }

    @Test
    fun gameOverPositionDoesNotPanic() {
        val multi = MultiPlyEvaluator(TestNetworks.composite())

        // Position where x has lost (o has borne off all checkers)
        val gameOverPos = pos(x = mapOf(1 to 1))
        val probabilities = multi.eval(gameOverPos)
        assertEquals(-1.0f, probabilities.equity())
    }
}
