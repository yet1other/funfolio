// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/inputs/expert.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.test.Test
import kotlin.test.assertEquals

class PipCountTest {
    @Test
    fun pipCountStartingPos() {
        assertEquals(167f, STARTING.pipCount())
    }

    @Test
    fun pipCountSomePipsOnBar() {
        assertEquals(37f, pos(x = mapOf(1 to 13, 24 to 1), o = mapOf(10 to 1)).pipCount())
    }

    @Test
    fun pipCountWithAllPipsOnBar() {
        // We have to switch sides because the macro can't handle all of x checkers being on the bar.
        assertEquals(375f, pos(x = mapOf(X_BAR to 15), o = mapOf(10 to 15)).pipCount())
    }
}
