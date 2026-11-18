// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position/conversion.rs (the pos! macro).
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the engine directory.
// Modified: the Rust macro became a Kotlin test helper.

package ge.yet.game.backgammon.engine.wildbg

/**
 * Simple way to create positions for testing.
 *
 * The starting position would be:
 * pos(x = mapOf(24 to 2, 13 to 5, 8 to 3, 6 to 5), o = mapOf(19 to 5, 17 to 3, 12 to 5, 1 to 2))
 */
internal fun pos(x: Map<Int, Int>, o: Map<Int, Int> = emptyMap()): Position = Position.fromHashMaps(x, o)
