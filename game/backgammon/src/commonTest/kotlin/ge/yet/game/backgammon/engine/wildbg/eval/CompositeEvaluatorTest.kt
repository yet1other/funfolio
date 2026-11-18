// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/composite.rs (modules `composite_tests`, `game_over_tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase; OnnxEvaluator became MlpEvaluator over the converted networks;
// gameOverOngoing pins the value upstream wildbg gives with the same CC0 race net (see the test).

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.pos
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CompositeEvaluatorTest {
    @Test
    fun gameOver() {
        val evaluator = TestNetworks.composite()
        val pos1 = pos(x = mapOf(1 to 1))
        val pos2 = pos(x = mapOf(1 to 1), o = mapOf(24 to 1))

        val positionsAndProbabilities = evaluator.evalBatch(listOf(pos1, pos2))

        assertEquals(2, positionsAndProbabilities.size)
        val gameOverIndex = positionsAndProbabilities.indexOfFirst { (position, _) -> position.hasLost() }
        assertEquals(-1.0f, positionsAndProbabilities[gameOverIndex].second.equity())
    }

    @Test
    fun usesCorrectEvaluatorForRaceAndContact() {
        val evaluator = TestNetworks.composite()
        val contact = pos(x = mapOf(1 to 1, 24 to 1), o = mapOf(10 to 1))
        val race = pos(x = mapOf(1 to 1), o = mapOf(24 to 1))

        val positionsAndProbabilities = evaluator.evalBatch(listOf(contact, race))

        assertEquals(2, positionsAndProbabilities.size)
        val raceIndex = positionsAndProbabilities.indexOfFirst { (position, _) -> position == race }
        assertEquals(TestNetworks.race().eval(race), positionsAndProbabilities[raceIndex].second)
        val contactIndex = positionsAndProbabilities.indexOfFirst { (position, _) -> position == contact }
        assertEquals(TestNetworks.contact().eval(contact), positionsAndProbabilities[contactIndex].second)
    }

    // Module `game_over_tests`

    @Test
    fun gameOverLoseNormal() {
        val probabilities = TestNetworks.composite().eval(pos(x = mapOf(12 to 1)))
        assertEquals(1f, probabilities.loseNormal)
        assertEquals(-1f, probabilities.equity())
    }

    @Test
    fun gameOverLoseGammon() {
        val probabilities = TestNetworks.composite().eval(pos(x = mapOf(12 to 15)))
        assertEquals(1f, probabilities.loseGammon)
        assertEquals(-2f, probabilities.equity())
    }

    @Test
    fun gameOverLoseBg() {
        val probabilities = TestNetworks.composite().eval(pos(x = mapOf(20 to 15)))
        assertEquals(1f, probabilities.loseBg)
        assertEquals(-3f, probabilities.equity())
    }

    @Test
    fun gameOverWinNormal() {
        val probabilities = TestNetworks.composite().eval(pos(x = mapOf(12 to 1)).sidesSwitched())
        assertEquals(1f, probabilities.winNormal)
        assertEquals(1f, probabilities.equity())
    }

    @Test
    fun gameOverWinGammon() {
        val probabilities = TestNetworks.composite().eval(pos(x = mapOf(15 to 15)).sidesSwitched())
        assertEquals(1f, probabilities.winGammon)
        assertEquals(2f, probabilities.equity())
    }

    @Test
    fun gameOverWinBackgammon() {
        val probabilities = TestNetworks.composite().eval(pos(x = mapOf(22 to 15)).sidesSwitched())
        assertEquals(1f, probabilities.winBg)
        assertEquals(3f, probabilities.equity())
    }

    @Test
    fun gameOverOngoing() {
        val probabilities = TestNetworks.composite().eval(pos(x = mapOf(1 to 1), o = mapOf(2 to 2)).sidesSwitched())
        // The probabilities now come from the onnx evaluator (here: MlpEvaluator).
        // Funfolio deviation: upstream asserts -1 < equity < 0, which holds for the nets bundled with wildbg
        // (-0.8025). The CC0 race net #22 shipped here rates this out-of-distribution race at +0.7068, and
        // upstream wildbg built with the same net returns the same value (recorded 2026-11-18, see
        // MlpEvaluatorGoldenTest). So we pin the upstream-with-the-same-net value instead.
        assertTrue(abs(probabilities.equity() - 0.70683146f) < 0.005f, "equity ${probabilities.equity()}")
    }
}
