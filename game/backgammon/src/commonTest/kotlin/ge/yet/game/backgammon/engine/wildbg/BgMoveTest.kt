// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/logic/src/bg_move.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.test.Test
import kotlin.test.assertEquals

class BgMoveTest {
    @Test
    fun doubleCouldMoveOnlyOnePieces() {
        val old = pos(x = mapOf(20 to 1), o = mapOf(12 to 2))
        val new = pos(x = mapOf(16 to 2), o = mapOf(12 to 2))
        val bgMove = BgMove.newDouble(old, new, 4)
        assertEquals(listOf(MoveDetail(from = 20, to = 16)), bgMove.details)
    }

    @Test
    fun mixed() {
        val old = pos(x = mapOf(20 to 2), o = mapOf(12 to 2))
        val new = pos(x = mapOf(18 to 1, 15 to 1), o = mapOf(12 to 2))
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(5, 2))
        assertEquals(listOf(MoveDetail(from = 20, to = 15), MoveDetail(from = 20, to = 18)), bgMove.details)
    }

    @Test
    fun bearOffOneDieUsed() {
        val old = pos(x = mapOf(1 to 1), o = mapOf(23 to 4, 24 to 3))
        val new = pos(x = mapOf(1 to 3, 2 to 4)).sidesSwitched() // The macro only works when `x` has checkers
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(5, 2))
        assertEquals(listOf(MoveDetail(from = 1, to = 0)), bgMove.details)
    }

    @Test
    fun bearOffUseTwoDiceInsteadOfOne() {
        val old = pos(x = mapOf(4 to 1), o = mapOf(23 to 4, 24 to 3))
        val new = pos(x = mapOf(1 to 3, 2 to 4)).sidesSwitched() // The macro only works when `x` has checkers
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(5, 2))
        assertEquals(listOf(MoveDetail(from = 4, to = 2), MoveDetail(from = 2, to = 0)), bgMove.details)
    }
}
