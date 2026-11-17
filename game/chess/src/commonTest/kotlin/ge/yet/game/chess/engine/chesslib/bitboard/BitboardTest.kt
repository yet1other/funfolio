// Ported from https://github.com/cvb941/kchesslib at commit 06e174023e4bcbf5a5ebb4c1ad4a32c3093d1149
// (a Kotlin Multiplatform fork of bhlangonijr/chesslib), file src/commonTest/kotlin/com/github/bhlangonijr/chesslib/bitboard/BitboardTest.kt.
// Licensed under the Apache License, Version 2.0; see LICENSE and NOTICE in this directory.
// Modified: package renamed, declarations made internal.
package ge.yet.game.chess.engine.chesslib.bitboard

import ge.yet.game.chess.engine.chesslib.Bitboard
import ge.yet.game.chess.engine.chesslib.Bitboard.bitScanForward
import ge.yet.game.chess.engine.chesslib.Bitboard.bitScanReverse
import ge.yet.game.chess.engine.chesslib.Bitboard.bitboardToString
import ge.yet.game.chess.engine.chesslib.Bitboard.extractLsb
import ge.yet.game.chess.engine.chesslib.Bitboard.getBishopAttacks
import ge.yet.game.chess.engine.chesslib.Bitboard.getRookAttacks
import ge.yet.game.chess.engine.chesslib.Bitboard.hasOnly1Bit
import ge.yet.game.chess.engine.chesslib.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue


/**
 * The type Bitboard test.
 */
class BitboardTest {
    /**
     * Test bb functions.
     */
    @Test
    fun testBBFunctions() {
        for (x in 0..63) {
            assertEquals(bitScanForward(1L shl x).toLong(), x.toLong())
            assertEquals(bitScanReverse(1L shl x).toLong(), x.toLong())
        }
        val t = (1L shl 10) or (1L shl 20)
        var lsb = extractLsb(t)

        assertEquals(1L shl 20, lsb)

        lsb = extractLsb(0L)

        assertEquals(0L, lsb)

        val ba = getBishopAttacks(0L, Square.D5)

        assertEquals(
            bitboardToString(ba),
            """
                00000001
                10000010
                01000100
                00101000
                00000000
                00101000
                01000100
                10000010
                
                """.trimIndent()
        )

        val ra = getRookAttacks(0L, Square.D5)

        assertEquals(
            bitboardToString(ra),
            """
                00010000
                00010000
                00010000
                00010000
                11101111
                00010000
                00010000
                00010000
                
                """.trimIndent()
        )
    }

    @Test
    fun testHasOnlyOneBit() {
        for (i in 0 until Square.entries.size - 1) {
            assertTrue(hasOnly1Bit(Square.squareAt(i).bitboard))
        }
    }
}
