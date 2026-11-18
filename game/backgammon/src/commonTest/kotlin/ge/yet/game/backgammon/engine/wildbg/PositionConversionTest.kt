// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position/conversion.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.test.Test
import kotlin.test.assertEquals

class PositionConversionTest {
    @Test
    fun startId() {
        val game = STARTING
        val id = game.positionId()
        assertEquals("4HPwATDgc/ABMA", id)
    }

    @Test
    fun matchingIds() {
        val pids = listOf(
            "4HPwATDgc/ABMA", // starting position
            "jGfkASjg8wcBMA", // random position
            "zGbiIQgxH/AAWA", // X bar
            "zGbiIYCYD3gALA", // O off
        )
        for (pid in pids) {
            val game = Position.fromId(pid)
            assertEquals(pid, game.positionId())
        }
    }

    @Test
    fun matchingPositions() {
        val pos1 = pos(x = mapOf(24 to 1, X_BAR to 2), o = mapOf(1 to 3, O_BAR to 4))
        val pos2 = pos(x = mapOf(2 to 10, 1 to 5), o = mapOf(24 to 9, 23 to 6))
        for (position in listOf(pos1, pos2)) {
            val id = position.positionId()
            assertEquals(position, Position.fromId(id))
        }
    }
}
