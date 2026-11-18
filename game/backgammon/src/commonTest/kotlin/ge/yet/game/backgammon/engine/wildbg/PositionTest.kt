// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position.rs (modules `tests` and `private_tests`).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: translated from Rust to common Kotlin, package renamed, test names in camelCase.

package ge.yet.game.backgammon.engine.wildbg

import ge.yet.game.backgammon.engine.wildbg.GameResult.LoseBg
import ge.yet.game.backgammon.engine.wildbg.GameResult.LoseGammon
import ge.yet.game.backgammon.engine.wildbg.GameResult.LoseNormal
import ge.yet.game.backgammon.engine.wildbg.GameResult.WinBg
import ge.yet.game.backgammon.engine.wildbg.GameResult.WinGammon
import ge.yet.game.backgammon.engine.wildbg.GameResult.WinNormal
import ge.yet.game.backgammon.engine.wildbg.GameState.GameOver
import ge.yet.game.backgammon.engine.wildbg.GameState.Ongoing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PositionTest {
    @Test
    fun xOff() {
        var given = pos(x = mapOf(3 to 15), o = mapOf(1 to 1))
        assertEquals(0, given.xOff)
        given = pos(x = mapOf(3 to 10), o = mapOf(1 to 1))
        assertEquals(5, given.xOff)
    }

    @Test
    fun oOff() {
        var given = pos(x = mapOf(1 to 1), o = mapOf(3 to 15))
        assertEquals(0, given.oOff)
        given = pos(x = mapOf(1 to 1), o = mapOf(3 to 10))
        assertEquals(5, given.oOff)
    }

    @Test
    fun gameStateBgWhenOnBar() {
        val given = pos(x = mapOf(25 to 1, 1 to 14))
        assertEquals(GameOver(LoseBg), given.gameState())
        assertEquals(GameOver(LoseBg.reverse()), given.sidesSwitched().gameState())
    }

    @Test
    fun gameStateBgWhenNotOnBar() {
        val given = pos(x = mapOf(19 to 15))
        assertEquals(GameOver(LoseBg), given.gameState())
        assertEquals(GameOver(LoseBg.reverse()), given.sidesSwitched().gameState())
    }

    @Test
    fun gameStateGammon() {
        val given = pos(x = mapOf(18 to 15))
        assertEquals(GameOver(LoseGammon), given.gameState())
        assertEquals(GameOver(LoseGammon.reverse()), given.sidesSwitched().gameState())
    }

    @Test
    fun gameStateNormal() {
        val given = pos(x = mapOf(19 to 14))
        assertEquals(GameOver(LoseNormal), given.gameState())
        assertTrue(given.hasLost())
        assertEquals(GameOver(LoseNormal.reverse()), given.sidesSwitched().gameState())
        assertFalse(given.sidesSwitched().hasLost())
    }

    @Test
    fun gameStateOngoing() {
        val given = pos(x = mapOf(19 to 14), o = mapOf(1 to 4))
        assertEquals(Ongoing, given.gameState())
        assertEquals(Ongoing, given.sidesSwitched().gameState())
    }

    @Test
    fun gamePhaseWinOrLoseNormal() {
        val given = pos(x = mapOf(1 to 1))
        assertEquals(GamePhase.GameOver(LoseNormal), given.gamePhase())
        assertEquals(GamePhase.GameOver(WinNormal), given.sidesSwitched().gamePhase())
    }

    @Test
    fun gamePhaseWinOrLoseGammon() {
        val given = pos(x = mapOf(12 to 15))
        assertEquals(GamePhase.GameOver(LoseGammon), given.gamePhase())
        assertEquals(GamePhase.GameOver(WinGammon), given.sidesSwitched().gamePhase())
    }

    @Test
    fun gamePhaseWinOrLoseBg() {
        val given = pos(x = mapOf(20 to 15))
        assertEquals(GamePhase.GameOver(LoseBg), given.gamePhase())
        assertEquals(GamePhase.GameOver(WinBg), given.sidesSwitched().gamePhase())
    }

    @Test
    fun gamePhaseContact() {
        val given = pos(x = mapOf(12 to 1), o = mapOf(2 to 1))
        assertEquals(GamePhase.Ongoing(OngoingPhase.Contact), given.gamePhase())
    }

    @Test
    fun gamePhaseContactEnclosing() {
        var given = pos(x = mapOf(12 to 1), o = mapOf(20 to 1, 2 to 1))
        assertEquals(GamePhase.Ongoing(OngoingPhase.Contact), given.gamePhase())

        given = pos(x = mapOf(20 to 1, 2 to 1), o = mapOf(12 to 1))
        assertEquals(GamePhase.Ongoing(OngoingPhase.Contact), given.gamePhase())
    }

    @Test
    fun gamePhaseContactWhenXOnBar() {
        val given = pos(x = mapOf(X_BAR to 1), o = mapOf(2 to 1))
        assertEquals(GamePhase.Ongoing(OngoingPhase.Contact), given.gamePhase())
    }

    @Test
    fun gamePhaseContactWhenOOnBar() {
        val given = pos(x = mapOf(1 to 1), o = mapOf(O_BAR to 1))
        assertEquals(GamePhase.Ongoing(OngoingPhase.Contact), given.gamePhase())
    }

    @Test
    fun gamePhaseRace() {
        val given = pos(x = mapOf(1 to 1), o = mapOf(2 to 1))
        assertEquals(GamePhase.Ongoing(OngoingPhase.Race), given.gamePhase())
    }

    @Test
    fun allPositionsAfterMovingDouble() {
        // Given
        val pos = pos(x = mapOf(X_BAR to 2, 4 to 1, 3 to 1), o = mapOf(24 to 2))
        // When
        val positions = pos.allPositionsAfterMoving(Dice.new(3, 3))
        // Then
        val expected1 = pos(x = mapOf(1 to 2), o = mapOf(6 to 2, 21 to 1, 22 to 1))
        val expected2 = pos(x = mapOf(1 to 2), o = mapOf(3 to 1, 9 to 1, 21 to 1, 22 to 1))
        val expected3 = pos(x = mapOf(1 to 2), o = mapOf(3 to 1, 6 to 1, 22 to 1, 24 to 1))
        assertEquals(listOf(expected3, expected2, expected1), positions)
    }

    @Test
    fun allPositionsAfterMovingMixed() {
        val pos = pos(x = mapOf(X_BAR to 1), o = mapOf(22 to 1))
        // When
        val positions = pos.allPositionsAfterMoving(Dice.new(2, 3))
        // Then
        val expected1 = pos(x = mapOf(X_BAR to 1), o = mapOf(5 to 1))
        val expected2 = pos(x = mapOf(3 to 1), o = mapOf(5 to 1))
        assertEquals(listOf(expected1, expected2), positions)
    }

    @Test
    fun switchSides() {
        // Given
        val original = Position(
            pips = intArrayOf(
                2, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, -2, 0, -2, 0, -2, 0, -2, 0, -2, 0, -2, 0,
            ),
            xOff = 0,
            oOff = 3,
        )
        // When
        val actual = original.sidesSwitched()
        // Then
        val expected = Position(
            pips = intArrayOf(
                0, 2, 0, 2, 0, 2, 0, 2, 0, 2, 0, 2, 0, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -2, -2,
            ),
            xOff = 3,
            oOff = 0,
        )
        assertEquals(expected, actual)
    }

    @Test
    fun from() {
        val actual = pos(x = mapOf(X_BAR to 2, 3 to 2, 1 to 1), o = mapOf(24 to 5, 23 to 4, 22 to 6))
        val expected = Position(
            pips = intArrayOf(
                0, 1, 0, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -6, -4, -5, 2,
            ),
            xOff = 10,
            oOff = 0,
        )
        assertEquals(expected, actual)
    }

    @Test
    fun tryFromLegal() {
        // Given
        val pips = IntArray(26)
        pips[X_BAR] = 2
        pips[10] = 10
        pips[11] = -11
        pips[O_BAR] = -3
        // When
        val position = Position.tryFrom(pips)
        // Then
        val unwrapped = position.getOrThrow()
        assertEquals(2, unwrapped.pip(X_BAR))
        assertEquals(10, unwrapped.pip(10))
        assertEquals(3, unwrapped.xOff)
        assertEquals(-11, unwrapped.pip(11))
        assertEquals(-3, unwrapped.pip(O_BAR))
        assertEquals(1, unwrapped.oOff)
    }

    @Test
    fun tryFromFailsTooManyXCheckers() {
        // Given
        val pips = IntArray(26)
        pips[X_BAR] = 10
        pips[10] = 10
        pips[11] = -10
        // When
        val position = Position.tryFrom(pips)
        // Then
        assertEquals("Player x has more than 15 checkers on the board.", position.exceptionOrNull()?.message)
    }

    @Test
    fun tryFromFailsTooManyOCheckers() {
        // Given
        val pips = IntArray(26)
        pips[10] = 10
        pips[11] = -10
        pips[O_BAR] = -10
        // When
        val position = Position.tryFrom(pips)
        // Then
        assertEquals("Player o has more than 15 checkers on the board.", position.exceptionOrNull()?.message)
    }

    @Test
    fun tryFromFailsOCheckerOnXBar() {
        // Given
        val pips = IntArray(26)
        pips[X_BAR] = -10
        pips[10] = 1
        pips[11] = -1
        // When
        val position = Position.tryFrom(pips)
        // Then
        assertEquals(
            "Index 25 is the bar for player x, number of checkers needs to be positive.",
            position.exceptionOrNull()?.message,
        )
    }

    @Test
    fun tryFromFailsXCheckerOnOBar() {
        // Given
        val pips = IntArray(26)
        pips[10] = 1
        pips[11] = -1
        pips[O_BAR] = 10
        // When
        val position = Position.tryFrom(pips)
        // Then
        assertEquals(
            "Index 0 is the bar for player o, number of checkers needs to be negative.",
            position.exceptionOrNull()?.message,
        )
    }

    @Test
    fun debug() {
        val actual = pos(x = mapOf(X_BAR to 2, 3 to 5, 1 to 1), o = mapOf(24 to 7, 23 to 4, O_BAR to 3)).toString()
        val expected = "Position:\nx: {bar:2, 3:5, 1:1, off:7}\no: {off:1, 24:7, 23:4, bar:3}"
        assertEquals(expected, actual)
    }

    @Test
    fun numberOfMovesForVariousPositionsAndDice() {
        // Thanks to Øystein for his test positions
        val positions = listOf(
            Triple("4HPwATDgc/ABMA", 4 to 4, 52),
            Triple("4HPwATDgc/ABMA", 3 to 1, 16),
            Triple("4HPwATDgc/ABMA", 1 to 3, 16),
            Triple("0HPwATDgc/ABMA", 6 to 4, 15),
            Triple("0HPwATDgc/ABMA", 4 to 6, 15),
            Triple("4DnyATDgc/ABMA", 6 to 4, 14),
            Triple("4DnyATDgc/ABMA", 4 to 6, 14),
            Triple("AACAkCRJqqoAAA", 1 to 1, 2220),
            // From The Bar
            Triple("4HPwATDgc/ABUA", 6 to 6, 0),
            Triple("4HPwATDgc/ABUA", 5 to 6, 4),
            Triple("4HPwATDgc/ABUA", 5 to 2, 7),
            Triple("0HPwATDgc/ABUA", 5 to 2, 8),
            Triple("4HPwATDgc/ABYA", 5 to 2, 1),
            Triple("sHPwATDgc/ABYA", 5 to 2, 1),
            Triple("hnPwATDgc/ABYA", 5 to 2, 1),
            Triple("sHPwATDgc/ABYA", 2 to 2, 12),
            Triple("sHPwATDgOfgAcA", 2 to 2, 4),
            Triple("sHPwATDgHHwAeA", 2 to 2, 1),
            Triple("sHPwATDgHDwAfA", 2 to 2, 1),
            Triple("sHPwATDgHDwAfA", 2 to 1, 1),
            Triple("sHPwATDgHDwAfA", 6 to 1, 1),
            Triple("xOfgATDgc/ABUA", 4 to 3, 10),
            Triple("lOfgATDgc/ABUA", 4 to 3, 10),
            // Unable to play full roll
            Triple("sNvBATBw38ABMA", 6 to 6, 1),
            Triple("YNsWADZsuzsAAA", 6 to 5, 1),
            Triple("YNsWADNm7zkAAA", 6 to 5, 1),
            Triple("4BwcMBvgAYABAA", 4 to 3, 1),
            Triple("4DgcMBvgAYABAA", 4 to 3, 1),
            Triple("wAYAMBsAAAQAAA", 4 to 3, 1),
            Triple("GBsAmA0EACAAAA", 4 to 3, 2),
            Triple("MBsAsA0EACAAAA", 4 to 3, 2),
            // Bearoff
            Triple("2G4bADDOAgAAAA", 5 to 1, 2),
            Triple("2G4bADDObgAAAA", 4 to 2, 7),
            Triple("AwAACAAAAAAAAA", 4 to 2, 1),
            Triple("AwAAYDsAAAAAAA", 6 to 5, 1),
            Triple("AwAAYDsAAAAAAA", 6 to 2, 3),
            Triple("2+4OAADs3hcAAA", 4 to 3, 12),
            Triple("tN0dAATb3AMAAA", 4 to 2, 9),
            Triple("tN0dAATb3AMAAA", 2 to 2, 38),
            Triple("2L07AAC274YAAA", 6 to 5, 3),
            Triple("2L07AAC23wYBAA", 6 to 5, 2),
            Triple("27ZFAAR7swEAAA", 6 to 2, 4),
            Triple("27ZFAAR7swEAAA", 2 to 6, 4),
            Triple("v0MChgK7HwgAAA", 5 to 6, 1),
            Triple("u20DAAP77hEAAA", 6 to 3, 3),
            Triple("u20DYAD77hEAAA", 6 to 3, 3),
            Triple("ABDAEBIAAAAAAA", 6 to 2, 1),
        )

        fun numberOfMoves(position: Position, dice: Dice): Int {
            val all = position.allPositionsAfterMoving(dice)
            return if (all.size == 1 && all.first().sidesSwitched() == position) 0 else all.size
        }
        for ((id, dice, number) in positions) {
            val position = Position.fromId(id)
            assertEquals(number, numberOfMoves(position, Dice.new(dice.first, dice.second)), "failing position is $id")
        }
    }

    // Module `private_tests`

    @Test
    fun startingPositionIsCorrectAndSymmetric() {
        val expected = pos(x = mapOf(24 to 2, 13 to 5, 8 to 3, 6 to 5), o = mapOf(19 to 5, 17 to 3, 12 to 5, 1 to 2))
        assertEquals(expected, STARTING)
        assertEquals(STARTING.sidesSwitched(), STARTING)
    }

    @Test
    fun moveSingleCheckerMixedMove() {
        val before = pos(x = mapOf(4 to 10))
        val actual = before.cloneAndMoveSingleChecker(4, 2)
        val expected = pos(x = mapOf(4 to 9, 2 to 1))
        assertEquals(expected, actual)
    }

    @Test
    fun moveSingleCheckerHitOpponent() {
        val before = pos(x = mapOf(4 to 10), o = mapOf(2 to 1))
        val actual = before.cloneAndMoveSingleChecker(4, 2)
        val expected = pos(x = mapOf(4 to 9, 2 to 1), o = mapOf(O_BAR to 1))
        assertEquals(expected, actual)
    }

    @Test
    fun moveSingleCheckerBearoffMixed() {
        val before = pos(x = mapOf(4 to 10))
        val actual = before.cloneAndMoveSingleChecker(4, 4)
        val expected = pos(x = mapOf(4 to 9))
        assertEquals(expected, actual)
    }

    @Test
    fun moveSingleCheckerBearoffFromLowerPip() {
        val before = pos(x = mapOf(4 to 10))
        val actual = before.cloneAndMoveSingleChecker(4, 5)
        val expected = pos(x = mapOf(4 to 9))
        assertEquals(expected, actual)
    }

    @Test
    fun cannotMoveNoChecker() {
        val given = pos(x = mapOf(4 to 10))
        assertFalse(given.canMove(5, 2))
    }

    @Test
    fun cannotMoveOpposingChecker() {
        val given = Position.fromHashMaps(emptyMap(), mapOf(4 to 10))
        assertFalse(given.canMove(4, 2))
    }

    @Test
    fun cannotMoveWouldLandOnTwoOpposingCheckers() {
        val given = pos(x = mapOf(4 to 10), o = mapOf(2 to 2))
        assertFalse(given.canMove(4, 2))
    }

    @Test
    fun canMoveWillLandOnOneOpposingChecker() {
        val given = pos(x = mapOf(4 to 10), o = mapOf(2 to 1))
        assertTrue(given.canMove(4, 2))
    }

    @Test
    fun canMoveWillLandOnCheckers() {
        val given = pos(x = mapOf(4 to 10), o = mapOf(2 to 1))
        assertTrue(given.canMove(4, 2))
    }

    @Test
    fun cannotMoveWhileStillPiecesOnBar() {
        val given = pos(x = mapOf(X_BAR to 1, 4 to 10, 10 to 2))
        assertFalse(given.canMove(4, 2))
    }

    @Test
    fun cannotMoveBearOffIllegalBecauseOtherCheckers() {
        val given = pos(x = mapOf(10 to 2, 4 to 10))
        assertFalse(given.canMove(4, 4))
    }

    @Test
    fun canMoveWillBearOffExactly() {
        val given = pos(x = mapOf(4 to 10))
        assertTrue(given.canMove(4, 4))
    }

    @Test
    fun cannotMoveBearOffSkippingIllegalBecauseOtherCheckers() {
        val given = pos(x = mapOf(10 to 2, 4 to 10))
        assertFalse(given.canMove(4, 6))
    }

    @Test
    fun canMoveWillBearOffSkipping() {
        val given = pos(x = mapOf(4 to 10))
        assertTrue(given.canMove(4, 6))
    }
}
