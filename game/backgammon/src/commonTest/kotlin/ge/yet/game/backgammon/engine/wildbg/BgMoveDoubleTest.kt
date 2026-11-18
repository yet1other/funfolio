// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/logic/src/bg_move/double.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.test.Test
import kotlin.test.assertEquals

class BgMoveDoubleTest {
    @Test
    fun couldNotMove() {
        val old = pos(x = mapOf(20 to 4), o = mapOf(16 to 2))
        val new = old
        val bgMove = BgMove.newDouble(old, new, 4)
        assertEquals(emptyList(), bgMove.details)
    }

    @Test
    fun couldMoveOnlyTwoPieces() {
        val old = pos(x = mapOf(20 to 2), o = mapOf(12 to 2))
        val new = pos(x = mapOf(16 to 2), o = mapOf(12 to 2))
        val bgMove = BgMove.newDouble(old, new, 4)
        assertEquals(listOf(MoveDetail(from = 20, to = 16), MoveDetail(from = 20, to = 16)), bgMove.details)
    }

    @Test
    fun bearOff() {
        val old = pos(x = mapOf(5 to 1, 4 to 1, 3 to 2), o = mapOf(12 to 2))
        val new = pos(x = mapOf(1 to 1), o = mapOf(12 to 2))
        val bgMove = BgMove.newDouble(old, new, 4)
        assertEquals(
            listOf(
                MoveDetail(from = 5, to = 1),
                MoveDetail(from = 4, to = 0),
                MoveDetail(from = 3, to = 0),
                MoveDetail(from = 3, to = 0),
            ),
            bgMove.details,
        )
    }
}
