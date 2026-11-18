// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/inputs/expert.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg

/**
 * Expert features, for later usage as inputs for the neural nets.
 *
 * The current neural nets don't use expert features yet.
 */
internal fun Position.pipCount(): Float {
    // The biggest pip count would be 15 * 25 = 375.
    var sum = 0
    for (i in pips.indices) {
        val pip = pips[i]
        if (pip >= 0) sum += i * pip
    }
    return sum.toFloat()
}
