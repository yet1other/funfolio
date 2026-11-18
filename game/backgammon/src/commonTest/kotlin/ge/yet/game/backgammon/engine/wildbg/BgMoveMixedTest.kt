// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/logic/src/bg_move/mixed.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.test.Test
import kotlin.test.assertEquals

class BgMoveMixedTest {
    @Test
    fun couldNotMove() {
        val old = pos(x = mapOf(20 to 4), o = mapOf(16 to 2, 13 to 2))
        val new = pos(x = mapOf(20 to 4), o = mapOf(16 to 2, 14 to 1))
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(6, 4))
        assertEquals(emptyList(), bgMove.details)
    }

    @Test
    fun movedOneCheckerFromBar() {
        val old = pos(x = mapOf(X_BAR to 2), o = mapOf(21 to 2))
        val new = pos(x = mapOf(X_BAR to 1, 19 to 1), o = mapOf(21 to 2))
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(6, 4))
        assertEquals(listOf(MoveDetail(from = X_BAR, to = 19)), bgMove.details)
    }

    @Test
    fun hitPieceMidway() {
        val old = pos(x = mapOf(20 to 4, 10 to 1), o = mapOf(24 to 1, 14 to 1))
        val new = pos(x = mapOf(20 to 3, 10 to 2), o = mapOf(24 to 1, O_BAR to 1))
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(6, 4))
        assertEquals(listOf(MoveDetail(from = 20, to = 14), MoveDetail(from = 14, to = 10)), bgMove.details)
    }

    @Test
    fun hitNothingMidway() {
        val old = pos(x = mapOf(20 to 4, 10 to 1), o = mapOf(24 to 1, 14 to 1))
        val new = pos(x = mapOf(20 to 3, 10 to 2), o = mapOf(24 to 1, 14 to 1))
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(6, 4))
        assertEquals(listOf(MoveDetail(from = 20, to = 16), MoveDetail(from = 16, to = 10)), bgMove.details)
    }

    @Test
    fun hitNothingAndBearOff() {
        val old = pos(x = mapOf(8 to 1, 1 to 10), o = mapOf(2 to 2))
        val new = pos(x = mapOf(1 to 10), o = mapOf(2 to 2))
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(6, 4))
        assertEquals(listOf(MoveDetail(from = 8, to = 4), MoveDetail(from = 4, to = 0)), bgMove.details)
    }

    @Test
    fun twoBearOffsFromDifferentPoints() {
        val old = pos(x = mapOf(4 to 1, 3 to 1, 1 to 1), o = mapOf(2 to 2))
        val new = pos(x = mapOf(1 to 1), o = mapOf(2 to 2))
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(6, 4))
        assertEquals(listOf(MoveDetail(from = 4, to = 0), MoveDetail(from = 3, to = 0)), bgMove.details)
    }

    @Test
    fun twoPartialMovesLookLikeOneBearoff() {
        val old = pos(x = mapOf(4 to 1, 2 to 1), o = mapOf(24 to 2))
        val new = pos(x = mapOf(2 to 1), o = mapOf(24 to 2))
        val bgMove = BgMove.newMixed(old, new, MixedDice.new(4, 2))
        assertEquals(listOf(MoveDetail(from = 4, to = 2), MoveDetail(from = 2, to = 0)), bgMove.details)
    }
}
