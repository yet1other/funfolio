// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/stack.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// the mutating push/pop return the new value.

package ge.yet.game.solitaire.engine.lonelybot

import kotlin.jvm.JvmInline

/** The foundation heights, one nibble per suit. */
@JvmInline
internal value class Stack(val value: Int) {
    fun mask(): Long {
        var m = 0L
        for (suit in 0 until N_SUITS) m = m or (SUIT_MASK[suit] and (0b1111L shl (get(suit) * 4)))
        return m
    }

    fun dominanceMask(): Long {
        val d0 = min(get(0), get(1))
        val d1 = min(get(2), get(3))
        val e0 = min(d0 + 1, d1) + 2
        val e1 = min(d0, d1 + 1) + 2
        return (COLOR_MASK[0] and fullMask(e0 * 4)) or (COLOR_MASK[1] and fullMask(e1 * 4))
    }

    fun push(suit: Int): Stack = Stack(value + (1 shl (suit * 4)))

    fun pop(suit: Int): Stack = Stack(value - (1 shl (suit * 4)))

    fun get(suit: Int): Int = (value ushr (4 * suit)) and 0xF

    fun stackable(card: Card): Boolean = get(card.suit) == card.rank

    fun isValid(): Boolean = (0 until N_SUITS).all { get(it) <= N_RANKS }

    fun isFull(): Boolean = value == N_RANKS * 0x1111

    fun encode(): Int = value

    fun len(): Int = get(0) + get(1) + get(2) + get(3)

    fun isEmpty(): Boolean = value == 0

    companion object {
        // packs one foundation height per nibble; values above 15 would bleed
        // into the neighbouring suit (see the validation in from_midgame)
        fun fromS(s: IntArray): Stack = Stack(s[0] or (s[1] shl 4) or (s[2] shl 8) or (s[3] shl 12))

        fun decode(encode: Int): Stack = Stack(encode)

        val EMPTY: Stack = Stack(0)
    }
}
