// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position/double_moves.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.test.Test
import kotlin.test.assertEquals

class DoubleMovesTest {
    @Test
    fun cannotEnterFromTheBar() {
        val position = pos(x = mapOf(X_BAR to 4), o = mapOf(22 to 2))
        val resultingPositions = position.allPositionsAfterDoubleMove(3)
        assertEquals(listOf(position), resultingPositions)
    }

    @Test
    fun enterAllFourFromTheBar() {
        val actual = pos(x = mapOf(X_BAR to 4), o = mapOf(22 to 2, 20 to 2))
        val resultingPositions = actual.allPositionsAfterDoubleMove(4)
        val expected = pos(x = mapOf(21 to 4), o = mapOf(22 to 2, 20 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun enterOneAndMoveOneMoreAndNoBearoff() {
        val actual = pos(
            x = mapOf(X_BAR to 1, 15 to 1, 10 to 1, 4 to 1),
            o = mapOf(22 to 2, 20 to 2, 17 to 3, 11 to 2, 6 to 1, 2 to 2),
        )
        val resultingPositions = actual.allPositionsAfterDoubleMove(4)
        val expected = pos(
            x = mapOf(21 to 1, 15 to 1, 6 to 1, 4 to 1),
            o = mapOf(22 to 2, 20 to 2, 17 to 3, 11 to 2, 2 to 2, O_BAR to 1),
        )
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun enterTwoAndMoveTwoOutOfMany() {
        val position = pos(x = mapOf(X_BAR to 2, 4 to 1, 3 to 1), o = mapOf(24 to 2))
        val resultingPositions = position.allPositionsAfterDoubleMove(3)
        val expected1 = pos(x = mapOf(19 to 2, 4 to 1, 3 to 1), o = mapOf(24 to 2))
        val expected2 = pos(x = mapOf(22 to 1, 16 to 1, 4 to 1, 3 to 1), o = mapOf(24 to 2))
        val expected3 = pos(x = mapOf(22 to 1, 19 to 1, 3 to 1, 1 to 1), o = mapOf(24 to 2))
        assertEquals(listOf(expected3, expected2, expected1), resultingPositions)
    }

    @Test
    fun bearoff4OrBearoffLess() {
        val position = pos(x = mapOf(4 to 1, 3 to 1, 2 to 4), o = mapOf(22 to 2))
        val resultingPositions = position.allPositionsAfterDoubleMove(2)
        val expected1 = pos(x = mapOf(2 to 3, 1 to 1), o = mapOf(22 to 2))
        val expected2 = pos(x = mapOf(3 to 1, 2 to 2), o = mapOf(22 to 2))
        val expected3 = pos(x = mapOf(4 to 1, 2 to 1, 1 to 1), o = mapOf(22 to 2))
        val expected4 = pos(x = mapOf(4 to 1, 3 to 1), o = mapOf(22 to 2))
        assertEquals(listOf(expected4, expected3, expected2, expected1), resultingPositions)
    }

    @Test
    fun noCheckersOnTheBarButWouldHitOpponentIfEntering() {
        val actual = pos(x = mapOf(10 to 4), o = mapOf(22 to 1, 4 to 2))
        val resultingPositions = actual.allPositionsAfterDoubleMove(3)
        val expected = pos(x = mapOf(7 to 4), o = mapOf(22 to 1, 4 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun hitsOpponentWhenEnteringAndCannotMoveAfterwards() {
        val actual = pos(x = mapOf(X_BAR to 2), o = mapOf(22 to 1, 19 to 2))
        val resultingPositions = actual.allPositionsAfterDoubleMove(3)
        val expected = pos(x = mapOf(22 to 2), o = mapOf(19 to 2, O_BAR to 1))
        assertEquals(listOf(expected), resultingPositions)
    }
}
