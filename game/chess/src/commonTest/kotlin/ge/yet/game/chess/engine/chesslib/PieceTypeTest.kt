// Ported from https://github.com/cvb941/kchesslib at commit 06e174023e4bcbf5a5ebb4c1ad4a32c3093d1149
// (a Kotlin Multiplatform fork of bhlangonijr/chesslib), file src/commonTest/kotlin/com/github/bhlangonijr/chesslib/PieceTypeTest.kt.
// Licensed under the Apache License, Version 2.0; see LICENSE and NOTICE in this directory.
// Modified: package renamed, declarations made internal.
package ge.yet.game.chess.engine.chesslib

import ge.yet.game.chess.engine.chesslib.PieceType.Companion.fromSanSymbol
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class PieceTypeTest {
    @Test
    fun fromSanSymbol() {
        assertEquals(PieceType.PAWN, fromSanSymbol(""))
        assertEquals(PieceType.KNIGHT, fromSanSymbol("N"))
        assertEquals(PieceType.BISHOP, fromSanSymbol("B"))
        assertEquals(PieceType.ROOK, fromSanSymbol("R"))
        assertEquals(PieceType.QUEEN, fromSanSymbol("Q"))
        assertEquals(PieceType.KING, fromSanSymbol("K"))
        assertEquals(PieceType.NONE, fromSanSymbol("NONE"))

        try {
            fromSanSymbol("X")
            fail("There should have been an exception")
        } catch (expected: Exception) {
            assertTrue(expected is IllegalArgumentException)
            assertEquals("Unknown piece 'X'", expected.message)
        }
    }
}