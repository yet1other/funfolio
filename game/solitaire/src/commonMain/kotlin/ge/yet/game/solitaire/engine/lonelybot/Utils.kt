// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/utils.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// MixHasher is the plain function mixHash (used by the original hash set in the parent package).

package ge.yet.game.solitaire.engine.lonelybot

// finding min value between 2 value
internal fun min(a: Int, b: Int): Int = if (a < b) a else b

// return 2^i - 1 (i bits 1)
internal fun fullMask(i: Int): Long = (1L shl i) - 1

/** The mixer from fasthash64 (https://github.com/rurban/smhasher/), as upstream's MixHasher. */
internal fun mixHash(value: Long): Long {
    var h = value
    h = h xor (h ushr 23)
    h *= 0x2127_599b_f432_5c37L
    h = h xor (h ushr 47)
    return h
}

/** `u64::isolate_lowest_one`. */
internal fun isolateLowestOne(x: Long): Long = x and -x
