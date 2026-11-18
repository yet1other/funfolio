// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position/conversion.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// the pos! macro is the test helper `pos(x = …, o = …)` in commonTest; the base64 crate was replaced by
// kotlin.io.encoding.Base64.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.io.encoding.Base64

private val STANDARD_NO_PAD: Base64 = Base64.Default.withPadding(Base64.PaddingOption.ABSENT)

/**
 * GnuBG Position ID.
 * Details: https://www.gnu.org/software/gnubg/manual/html_node/A-technical-description-of-the-Position-ID.html
 */
internal fun Position.positionId(): String = STANDARD_NO_PAD.encode(encode())

internal fun Position.Companion.fromId(id: String): Position {
    val decoded = STANDARD_NO_PAD.decode(id)
    val bytes = ByteArray(10)
    require(decoded.size <= 10) { "Position encoding expects valid id." }
    decoded.copyInto(bytes)
    return decode(bytes)
}

private fun Position.encode(): ByteArray {
    val key = ByteArray(10)
    var bitIndex = 0

    // Encoding the position for the player not on roll
    for (point in X_BAR - 1 downTo O_BAR) {
        repeat(-pips[point]) {
            key[bitIndex / 8] = (key[bitIndex / 8].toInt() or (1 shl (bitIndex % 8))).toByte()
            bitIndex += 1 // Appending a 1
        }
        bitIndex += 1 // Appending a 0
    }

    // Encoding the position for the player on roll
    for (point in O_BAR + 1 until X_BAR + 1) {
        repeat(pips[point]) {
            key[bitIndex / 8] = (key[bitIndex / 8].toInt() or (1 shl (bitIndex % 8))).toByte()
            bitIndex += 1 // Appending a 1
        }
        bitIndex += 1 // Appending a 0
    }

    return key
}

private fun decode(key: ByteArray): Position {
    var bitIndex = 0
    val pips = IntArray(26)

    var xPieces = 0
    var oPieces = 0

    fun bit(): Int = (key[bitIndex / 8].toInt() ushr (bitIndex % 8)) and 1

    for (point in X_BAR - 1 downTo O_BAR) {
        while (bit() == 1) {
            pips[point] -= 1
            oPieces += 1
            bitIndex += 1
        }
        bitIndex += 1 // Appending a 0
    }

    for (point in O_BAR + 1 until X_BAR + 1) {
        while (bit() == 1) {
            pips[point] += 1
            xPieces += 1
            bitIndex += 1
        }
        bitIndex += 1 // Appending a 0
    }

    return Position(
        pips = pips,
        xOff = NUM_OF_CHECKERS - xPieces,
        oOff = NUM_OF_CHECKERS - oPieces,
    )
}

internal fun Position.Companion.fromHashMaps(x: Map<Int, Int>, o: Map<Int, Int>): Position {
    val pips = IntArray(26)
    for ((i, v) in x) {
        pips[i] = v
    }
    for ((i, v) in o) {
        pips[i] = -v
    }
    return Position.tryFrom(pips).getOrElse { throw IllegalArgumentException("Need legal position", it) }
}
