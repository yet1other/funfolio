// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position/mixed_moves.rs (module `tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.test.Test
import kotlin.test.assertEquals

class MixedMovesTest {
    // Two checkers on bar

    @Test
    fun cannotEnterWithTwoCheckersOnBar() {
        val position = pos(x = mapOf(X_BAR to 2, 10 to 2), o = mapOf(22 to 2, 20 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice(big = 5, small = 3))
        assertEquals(listOf(position), resultingPositions)
    }

    @Test
    fun canEnterBiggerDieWithTwoOnTheBar() {
        val position = pos(x = mapOf(X_BAR to 2, 10 to 2), o = mapOf(22 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(5, 3))
        val expected = pos(x = mapOf(X_BAR to 1, 20 to 1, 10 to 2), o = mapOf(22 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun canEnterSmallerDieWithTwoOnTheBar() {
        val position = pos(x = mapOf(X_BAR to 2, 10 to 2), o = mapOf(22 to 1, 20 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(5, 3))
        val expected = pos(x = mapOf(X_BAR to 1, 22 to 1, 10 to 2), o = mapOf(20 to 2, O_BAR to 1))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun canEnterBothWithThreeOnTheBar() {
        val position = pos(x = mapOf(X_BAR to 3, 10 to 2), o = mapOf(20 to 1))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(5, 3))
        val expected = pos(x = mapOf(X_BAR to 1, 22 to 1, 20 to 1, 10 to 2), o = mapOf(O_BAR to 1))
        assertEquals(listOf(expected), resultingPositions)
    }

    // One checker on bar

    @Test
    fun cannotEnterWithOneCheckerOnBar() {
        val position = pos(x = mapOf(X_BAR to 1, 10 to 2), o = mapOf(22 to 2, 20 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(5, 3))
        assertEquals(listOf(position), resultingPositions)
    }

    @Test
    fun canEnterWithBiggerDieButNoOtherMovement() {
        val position = pos(x = mapOf(X_BAR to 1, 10 to 2), o = mapOf(22 to 2, 20 to 1, 17 to 2, 7 to 3))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(5, 3))
        val expected = pos(x = mapOf(20 to 1, 10 to 2), o = mapOf(22 to 2, 17 to 2, 7 to 3, O_BAR to 1))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun canEnterWithSmallerDieButNoOtherMovement() {
        val position = pos(x = mapOf(X_BAR to 1), o = mapOf(19 to 2, 14 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(6, 5))
        val expected = pos(x = mapOf(20 to 1), o = mapOf(19 to 2, 14 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun couldEnterWithEitherDieButMustUseBiggerOne() {
        val position = pos(x = mapOf(X_BAR to 1), o = mapOf(20 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(3, 2))
        val expected = pos(x = mapOf(22 to 1), o = mapOf(20 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun onlyEnteringWithSmallerDieAllowsTwoCheckersToMove() {
        val position = pos(x = mapOf(X_BAR to 1, 12 to 1), o = mapOf(20 to 2, 10 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(3, 2))
        val expected = pos(x = mapOf(23 to 1, 9 to 1), o = mapOf(20 to 2, 10 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun onlyEnteringWithBiggerDieAllowsTwoCheckersToMove() {
        val position = pos(x = mapOf(X_BAR to 1, 12 to 1), o = mapOf(20 to 2, 9 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(3, 2))
        val expected = pos(x = mapOf(22 to 1, 10 to 1), o = mapOf(20 to 2, 9 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun enteringWithEitherDieAllowedButOnlyOneFinalPosition() {
        val position = pos(x = mapOf(X_BAR to 1), o = mapOf(9 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(3, 2))
        val expected = pos(x = mapOf(20 to 1), o = mapOf(9 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun finalPositionButDifferentMoveBecauseDie1HitsOpponent() {
        val position = pos(x = mapOf(X_BAR to 1), o = mapOf(22 to 1))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(3, 2))
        val expected1 = pos(x = mapOf(20 to 1), o = mapOf(O_BAR to 1))
        val expected2 = pos(x = mapOf(20 to 1), o = mapOf(22 to 1))
        assertEquals(listOf(expected1, expected2), resultingPositions)
    }

    @Test
    fun finalPositionButDifferentMoveBecauseDie2HitsOpponent() {
        val position = pos(x = mapOf(X_BAR to 1), o = mapOf(23 to 1))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(3, 2))
        val expected1 = pos(x = mapOf(20 to 1), o = mapOf(23 to 1))
        val expected2 = pos(x = mapOf(20 to 1), o = mapOf(O_BAR to 1))
        assertEquals(listOf(expected1, expected2), resultingPositions)
    }

    // No checkers on bar

    @Test
    fun cannotUserEitherDie() {
        val position = pos(x = mapOf(10 to 2, 2 to 3), o = mapOf(8 to 2, 6 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(4, 2))
        assertEquals(listOf(position), resultingPositions)
    }

    @Test
    fun forcedOnlySmallerDie() {
        val position = pos(x = mapOf(7 to 2), o = mapOf(2 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(5, 2))
        val expected = pos(x = mapOf(7 to 1, 5 to 1), o = mapOf(2 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun forcedSmallerDieFirstThenBearOff() {
        val position = pos(x = mapOf(8 to 1, 4 to 3), o = mapOf(1 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(4, 3))
        val expected = pos(x = mapOf(5 to 1, 4 to 2), o = mapOf(1 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun biggerDieCannotMoveInitially() {
        val position = pos(x = mapOf(20 to 1), o = mapOf(16 to 3))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(4, 3))
        val expected = pos(x = mapOf(13 to 1), o = mapOf(16 to 3))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun smallerFirstAllowsBearOff() {
        val position = pos(x = mapOf(9 to 1, 5 to 1), o = mapOf(20 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(5, 3))
        val expected1 = pos(x = mapOf(4 to 1, 2 to 1), o = mapOf(20 to 2))
        val expected2 = pos(x = mapOf(5 to 1, 1 to 1), o = mapOf(20 to 2))
        val expected3 = pos(x = mapOf(6 to 1), o = mapOf(20 to 2))
        assertEquals(listOf(expected2, expected3, expected1), resultingPositions)
    }

    @Test
    fun couldBearOffButCouldDoOtherMovesAsWell() {
        val position = pos(x = mapOf(5 to 2, 4 to 3, 3 to 1), o = mapOf(20 to 1))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(4, 3))
        val expected1 = pos(x = mapOf(4 to 3, 3 to 1, 2 to 1, 1 to 1), o = mapOf(20 to 1))
        val expected2 = pos(x = mapOf(5 to 1, 4 to 2, 3 to 1, 1 to 2), o = mapOf(20 to 1))
        val expected3 = pos(x = mapOf(5 to 1, 4 to 3, 1 to 1), o = mapOf(20 to 1))
        val expected4 = pos(x = mapOf(5 to 1, 4 to 2, 3 to 1, 2 to 1), o = mapOf(20 to 1))
        val expected5 = pos(x = mapOf(5 to 2, 4 to 1, 3 to 1, 1 to 1), o = mapOf(20 to 1))
        val expected6 = pos(x = mapOf(5 to 2, 4 to 2), o = mapOf(20 to 1))
        assertEquals(
            listOf(expected1, expected4, expected5, expected6, expected3, expected2),
            resultingPositions,
        )
    }

    @Test
    fun onlyOneMoveIfOrderIsNotImportant() {
        val position = pos(x = mapOf(20 to 1), o = mapOf(22 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(4, 3))
        val expected = pos(x = mapOf(13 to 1), o = mapOf(22 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun onlyOneMoveInHomeBoardIfOrderIsNotImportant() {
        val position = pos(x = mapOf(5 to 1), o = mapOf(22 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(2, 1))
        val expected = pos(x = mapOf(2 to 1), o = mapOf(22 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun twoMovesIfBiggerDieHitsOpponent() {
        val position = pos(x = mapOf(10 to 1), o = mapOf(6 to 1))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(4, 2))
        val expected1 = pos(x = mapOf(4 to 1), o = mapOf(O_BAR to 1))
        val expected2 = pos(x = mapOf(4 to 1), o = mapOf(6 to 1))
        assertEquals(listOf(expected2, expected1), resultingPositions)
    }

    @Test
    fun twoMovesIfSmallerDieHitsOpponent() {
        val position = pos(x = mapOf(5 to 1), o = mapOf(4 to 1))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(3, 1))
        val expected1 = pos(x = mapOf(1 to 1), o = mapOf(4 to 1))
        val expected2 = pos(x = mapOf(1 to 1), o = mapOf(O_BAR to 1))
        assertEquals(listOf(expected2, expected1), resultingPositions)
    }

    @Test
    fun twoBearOffsFromSamePip() {
        val position = pos(x = mapOf(1 to 5), o = mapOf(24 to 8))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(6, 4))
        val expected = pos(x = mapOf(1 to 3), o = mapOf(24 to 8))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun bearOffFromSamePipWithEitherBigOrSmallDie() {
        val position = pos(x = mapOf(2 to 1, 1 to 5))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(6, 1))
        val expected1 = pos(x = mapOf(1 to 4))
        val expected2 = pos(x = mapOf(1 to 5))
        assertEquals(listOf(expected2, expected1), resultingPositions)
    }

    @Test
    fun useSmallerDieFromBiggerPipCaseWhenBiggerPipInLastQuarter() {
        val position = pos(x = mapOf(7 to 1, 6 to 3), o = mapOf(2 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(5, 4))
        val expected = pos(x = mapOf(6 to 2, 3 to 1, 1 to 1), o = mapOf(2 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun useSmallerDieFromBiggerPipCaseWhenBiggerInFirstQuarter() {
        val position = pos(x = mapOf(24 to 1, 8 to 1, 6 to 5), o = mapOf(20 to 4, 19 to 3, 18 to 4, 16 to 2, 4 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(6, 2))
        val expected = pos(x = mapOf(22 to 1, 6 to 5, 2 to 1), o = mapOf(20 to 4, 19 to 3, 18 to 4, 16 to 2, 4 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun bearoffWithSameCheckerAfterMovingSmallFirst() {
        val position = pos(x = mapOf(9 to 1, 5 to 3, 3 to 2), o = mapOf(24 to 10, 23 to 3, 1 to 2))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(6, 4))
        val expected = pos(x = mapOf(5 to 3, 3 to 2), o = mapOf(24 to 10, 23 to 3, 1 to 2))
        assertEquals(listOf(expected), resultingPositions)
    }

    @Test
    fun forcedBearoff() {
        val position = pos(x = mapOf(4 to 1, 2 to 4), o = mapOf(24 to 1, 1 to 1))
        val resultingPositions = position.allPositionsAfterMixedMove(MixedDice.new(6, 4))
        val expected = pos(x = mapOf(2 to 3), o = mapOf(24 to 1, 1 to 1))
        assertEquals(listOf(expected), resultingPositions)
    }
}
