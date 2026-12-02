// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/card.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.solitaire.engine.lonelybot

import kotlin.jvm.JvmInline

internal const val N_SUITS: Int = 4
internal const val N_RANKS: Int = 13
internal const val N_CARDS: Int = N_SUITS * N_RANKS
internal const val KING_RANK: Int = N_RANKS - 1

internal val SUIT_MASK: LongArray = longArrayOf(
    0x4141_4141_4141_4141L,
    0x8282_8282_8282_8282uL.toLong(),
    0x1414_1414_1414_1414L,
    0x2828_2828_2828_2828L,
)

internal const val KING_MASK: Long = 0xFL shl (N_SUITS * KING_RANK)

internal const val HALF_MASK: Long = 0x3333_3333_3333_3333L
internal const val ALT_MASK: Long = 0x5555_5555_5555_5555L
internal const val RANK_MASK: Long = 0x1111_1111_1111_1111L

internal val COLOR_MASK: LongArray = longArrayOf(SUIT_MASK[0] or SUIT_MASK[1], SUIT_MASK[2] or SUIT_MASK[3])

private fun suitXorColor(v: Int): Int = v xor ((v ushr 1) and 2)

/** A card as its 6-bit mask index (`value`): rank * 4 + suit, with the colour/suit XOR layout. */
@JvmInline
internal value class Card(val value: Int) {
    val rank: Int get() = value / N_SUITS

    // actually this function check if it is king or fake card
    val isKing: Boolean get() = rank >= KING_RANK

    val suit: Int get() = suitXorColor(value) % N_SUITS

    // keeping the color of the suit and switch to the other type; also keeping the rank
    fun swapSuit(): Card = Card(value xor 1)

    fun swapColor(): Card = Card(value xor 2)

    fun increaseRankSwapColor(): Card = Card(value + N_SUITS)

    fun reduceRankSwapColor(): Card = Card(maxOf(value - N_SUITS, 0))

    /** `go_after(Some(other))`. */
    fun goAfter(other: Card): Boolean = ((value + N_SUITS) xor other.value) < 2

    /** `go_after(other)` with `None` as null: only a King goes on an empty pile. */
    fun goAfterOrEmpty(other: Card?): Boolean = if (other != null) goAfter(other) else isKing

    val maskIndex: Int get() = value

    val mask: Long get() = 1L shl value

    override fun toString(): String = "Card(rank=$rank, suit=$suit)"

    companion object {
        fun of(rank: Int, suit: Int): Card = Card(suitXorColor(rank * N_SUITS + suit))

        val DEFAULT: Card = of(0, 0)
        val INVALID: Card = of(N_RANKS, 0)

        /** The `None` of a hot-path `Option<Card>`. */
        val NONE: Card = Card(-1)

        fun fromMaskIndex(idx: Int): Card = Card(idx)

        /** `from_mask`: the lowest set card, or null. */
        fun fromMask(v: Long): Card? {
            val idx = v.countTrailingZeroBits()
            return if (idx < N_CARDS) Card(idx) else null
        }
    }
}
