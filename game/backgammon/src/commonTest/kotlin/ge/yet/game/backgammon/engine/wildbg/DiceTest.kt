// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/dice.rs (module `dice_tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiceTest {
    /** Test that all doubles are in there once and mixed in there twice. */
    @Test
    fun all36() {
        val bla = Dice.all36()
        for (dice in bla) {
            val frequency = when (dice) {
                is Dice.Double -> 1
                is Dice.Mixed -> 2
            }
            assertEquals(frequency, bla.count { it == dice })
        }
    }

    @Test
    fun all441() {
        val all441 = ALL_441
        val sumOfNumbers = all441.sumOf { it.second }
        assertEquals(1296, sumOfNumbers)
        for ((dice, number) in all441) {
            val expected = when {
                dice[0] is Dice.Mixed && dice[1] is Dice.Mixed -> 4
                dice[0] is Dice.Double && dice[1] is Dice.Double -> 1
                else -> 2
            }
            assertEquals(expected, number)
        }
    }

    @Test
    fun all441HasDistinctDice() {
        val all441 = ALL_441
        val diceSet = HashSet<List<Dice>>()
        for ((dice, _) in all441) {
            when (val first = dice[0]) {
                is Dice.Mixed -> assertTrue(first.dice.small > 0 && first.dice.big < 7)
                is Dice.Double -> assertTrue(first.die > 0 && first.die < 7)
            }
            diceSet.add(dice)
        }
        assertEquals(441, diceSet.size)
    }
}
