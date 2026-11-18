// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/logic/src/bg_move/double.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg

import kotlin.math.max

internal fun BgMove.Companion.newDouble(old: Position, new: Position, die: Int): BgMove {
    val details = ArrayList<MoveDetail>(4)
    var index = 25
    var position = old
    while (index > 0) {
        if (position.pip(index) > new.pip(index)) {
            // We could speed this up by replacing the next line with the private method `move_single_checker`
            position = checkNotNull(position.tryMoveSingleChecker(index, die))
            val to = max(0, index - die)
            details.add(MoveDetail(from = index, to = to))
        } else {
            index -= 1
        }
    }
    return BgMove(details)
}
