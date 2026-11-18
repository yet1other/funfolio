// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/probabilities.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.GameResult.LoseBg
import ge.yet.game.backgammon.engine.wildbg.GameResult.LoseGammon
import ge.yet.game.backgammon.engine.wildbg.GameResult.LoseNormal
import ge.yet.game.backgammon.engine.wildbg.GameResult.WinBg
import ge.yet.game.backgammon.engine.wildbg.GameResult.WinGammon
import ge.yet.game.backgammon.engine.wildbg.GameResult.WinNormal
import kotlin.test.Test
import kotlin.test.assertEquals

class ProbabilitiesTest {
    @Test
    fun fromArray() {
        val expected = Probabilities(winNormal = 0.04f, winGammon = 0.06f, winBg = 0.1f, loseNormal = 0.2f, loseGammon = 0.25f, loseBg = 0.35f)
        val actual = Probabilities.from(floatArrayOf(0.04f, 0.06f, 0.1f, 0.2f, 0.25f, 0.35f))
        assertEquals(expected, actual)
    }

    @Test
    fun fromGameResult() {
        assertEquals(1.0f, Probabilities.from(WinNormal).equity())
        assertEquals(2.0f, Probabilities.from(WinGammon).equity())
        assertEquals(3.0f, Probabilities.from(WinBg).equity())
        assertEquals(-1.0f, Probabilities.from(LoseNormal).equity())
        assertEquals(-2.0f, Probabilities.from(LoseGammon).equity())
        assertEquals(-3.0f, Probabilities.from(LoseBg).equity())
    }

    @Test
    fun fromResultCounter() {
        // sum of `results is 32, a power of 2. Makes fractions easier to handle.
        val counter = ResultCounter()
        counter.add(WinGammon)
        counter.addResults(WinBg, 3)
        counter.addResults(LoseNormal, 4)
        counter.addResults(LoseGammon, 8)
        counter.addResults(LoseBg, 16)

        val probabilities = Probabilities.from(counter)
        assertEquals(0.0f, probabilities.winNormal)
        assertEquals(0.03125f, probabilities.winGammon)
        assertEquals(0.09375f, probabilities.winBg)
        assertEquals(0.125f, probabilities.loseNormal)
        assertEquals(0.25f, probabilities.loseGammon)
        assertEquals(0.5f, probabilities.loseBg)
    }

    @Test
    fun toStringTest() {
        val probabilities = Probabilities(
            winNormal = 1.0f / 21.0f,
            winGammon = 2.0f / 21.0f,
            winBg = 3.0f / 21.0f,
            loseNormal = 4.0f / 21.0f,
            loseGammon = 5.0f / 21.0f,
            loseBg = 6.0f / 21.0f,
        )
        assertEquals("0.04761905;0.0952381;0.14285715;0.1904762;0.23809524;0.2857143", probabilities.toString())
    }

    @Test
    fun equityWinNormal() {
        assertEquals(1.0f, Probabilities(winNormal = 1.0f).equity())
    }

    @Test
    fun equityWinGammon() {
        assertEquals(2.0f, Probabilities(winGammon = 1.0f).equity())
    }

    @Test
    fun equityWinBg() {
        assertEquals(3.0f, Probabilities(winBg = 1.0f).equity())
    }

    @Test
    fun equityLoseNormal() {
        assertEquals(-1.0f, Probabilities(loseNormal = 1.0f).equity())
    }

    @Test
    fun equityLoseGammon() {
        assertEquals(-2.0f, Probabilities(loseGammon = 1.0f).equity())
    }

    @Test
    fun equityLoseBg() {
        assertEquals(-3.0f, Probabilities(loseBg = 1.0f).equity())
    }

    @Test
    fun equityBalanced() {
        val probabilities = Probabilities(winNormal = 0.3f, winGammon = 0.1f, winBg = 0.1f, loseNormal = 0.3f, loseGammon = 0.1f, loseBg = 0.1f)
        assertEquals(0.0f, probabilities.equity())
    }

    @Test
    fun win() {
        val probabilities = Probabilities(winNormal = 0.5f, winGammon = 0.2f, winBg = 0.12f, loseNormal = 0.1f, loseGammon = 0.07f, loseBg = 0.1f)
        assertEquals(0.82f, probabilities.win())
    }
}
