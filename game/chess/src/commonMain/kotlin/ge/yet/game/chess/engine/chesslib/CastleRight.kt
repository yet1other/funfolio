// Ported from https://github.com/cvb941/kchesslib at commit 06e174023e4bcbf5a5ebb4c1ad4a32c3093d1149
// (a Kotlin Multiplatform fork of bhlangonijr/chesslib), file src/commonMain/kotlin/com/github/bhlangonijr/chesslib/CastleRight.kt.
// Licensed under the Apache License, Version 2.0; see LICENSE and NOTICE in this directory.
// Modified: package renamed, declarations made internal.
/*
 * Copyright 2017 Ben-Hur Carlos Vieira Langoni Junior
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package ge.yet.game.chess.engine.chesslib

/**
 * The different combinations of castle rights for a side in a chess game. A side can castle only king-side (short
 * castle), only queen-side (long castle), both, or neither king-side nor queen-side.
 */
internal enum class CastleRight {
    /**
     * The king-side castle right (short castle).
     */
    KING_SIDE,

    /**
     * The queen-side castle right (long castle).
     */
    QUEEN_SIDE,

    /**
     * Both king and queen-side castle right.
     */
    KING_AND_QUEEN_SIDE,

    /**
     * No castle right, i.e. it is no possible to castle.
     */
    NONE;

    /**
     * Returns the name of the castle right.
     *
     * @return the name of the castle right
     */
    fun value(): String {
        return name
    }

    companion object {
        /**
         * Returns a castle right given its name.
         *
         *
         * Same as invoking [CastleRight.valueOf].
         *
         * @param v name of the castle right
         * @return the castle right with the specified name
         * @throws IllegalArgumentException if the name does not correspond to any castle right
         */
        fun fromValue(v: String?): CastleRight {
            return valueOf(v!!)
        }
    }
}


