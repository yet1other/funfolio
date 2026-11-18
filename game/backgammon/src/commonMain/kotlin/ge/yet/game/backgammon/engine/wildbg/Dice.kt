// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/dice.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg

/** Contains a legal pair of dice (values between 1 and 6). */
internal sealed interface Dice {
    data class Mixed(val dice: MixedDice) : Dice

    data class Double(val die: Int) : Dice

    companion object {
        fun new(die1: Int, die2: Int): Dice =
            if (die1 == die2) Double(die1) else Mixed(MixedDice.new(die1, die2))

        /** 36 Dice, all double moves appear once, all mixed moves appear twice */
        fun all36(): List<Dice> = buildList {
            for (i in 0 until 6) {
                for (j in 0 until 6) add(new(i + 1, j + 1))
            }
        }

        private fun all441(): List<Pair<List<Dice>, Int>> {
            val dice21 = ALL_21
            return buildList {
                for (i in 0 until 21) {
                    for (j in 0 until 21) {
                        val a = dice21[i]
                        val b = dice21[j]
                        add(listOf(a.first, b.first) to a.second * b.second)
                    }
                }
            }
        }

        /** All 6 double rolls. Used in tests. */
        fun all6Double(): List<Dice> = List(6) { new(it + 1, it + 1) }

        /** All 15 rolls with mixed dice (no doubles). Used in tests. */
        fun all15Mixed(): List<Dice> = buildList {
            for (i in 0 until 6) {
                for (j in i + 1 until 6) add(new(i + 1, j + 1))
            }
        }

        private fun all21(): List<Pair<Dice, Int>> = buildList {
            for (i in 0 until 6) {
                add(new(i + 1, i + 1) to 1)
                for (j in i + 1 until 6) add(new(i + 1, j + 1) to 2)
            }
        }

        /** Rust `TryFrom<(usize, usize)> for Dice`. */
        fun tryFrom(value: Pair<Int, Int>): Result<Dice> =
            if (value.first < 1 || value.first > 6 || value.second < 1 || value.second > 6) {
                Result.failure(IllegalArgumentException("Dice values must be between 1 and 6."))
            } else {
                Result.success(new(value.first, value.second))
            }

        internal val ALL_21_INTERNAL: List<Pair<Dice, Int>> by lazy { all21() }
        internal val ALL_441_INTERNAL: List<Pair<List<Dice>, Int>> by lazy { all441() }
    }
}

/**
 * Contains all 441 possibilities of for two rolls of dice.
 *
 * As `usize` is also returned how often those dice on average appear in 1296 rolls.
 * Two double rolls appear 1 time, two mixed rolls appear 4 times.
 * A combination of a double and a mixed roll appears 2 times.
 */
internal val ALL_441: List<Pair<List<Dice>, Int>> get() = Dice.ALL_441_INTERNAL

/**
 * Contains all 21 possibilities of dice and a number of how often they appear in 36 rolls.
 *
 * So doubles appear 1 time, mixed rolls appear 2 times.
 */
internal val ALL_21: List<Pair<Dice, Int>> get() = Dice.ALL_21_INTERNAL

/** Contains two different values between 1 and six. `big` is bigger than `small`. */
internal data class MixedDice(val big: Int, val small: Int) {
    fun small(): Int = small

    fun big(): Int = big

    companion object {
        fun new(die1: Int, die2: Int): MixedDice =
            if (die1 > die2) MixedDice(big = die1, small = die2) else MixedDice(big = die2, small = die1)
    }
}
