// Ported from https://github.com/cvb941/kchesslib at commit 06e174023e4bcbf5a5ebb4c1ad4a32c3093d1149
// (a Kotlin Multiplatform fork of bhlangonijr/chesslib), file src/commonMain/kotlin/com/github/bhlangonijr/chesslib/util/XorShiftRandom.kt.
// Licensed under the Apache License, Version 2.0; see LICENSE and NOTICE in this directory.
// Modified: package renamed, declarations made internal.
package ge.yet.game.chess.engine.chesslib.util

import kotlin.jvm.JvmOverloads
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * A utility class that is used to generate pseudorandom numbers bases on XOR and bit shifts operations.
 * [Xorshift random generators](https://en.wikipedia.org/wiki/Xorshift) are simple and efficient software
 * implementations of number generators.
 */
internal class XorShiftRandom
/**
 * Constructs a new random number generator.
 */ @OptIn(ExperimentalTime::class)
@JvmOverloads constructor(private var seed: Long = Clock.System.now().nanosecondsOfSecond.toLong()) {
    /**
     * Constructs a new random number generator using a custom long seed.
     *
     * @param seed the initial seed
     */

    /**
     * Returns the next pseudorandom long value from this random number generator's sequence.
     *
     * @return the next pseudorandom long value
     */
    fun nextLong(): Long {
        seed = seed xor (seed ushr 12)
        seed = seed xor (seed shl 25)
        seed = seed xor (seed ushr 27)
        return seed * 0x2545F4914F6CDD1DL
    }
}
