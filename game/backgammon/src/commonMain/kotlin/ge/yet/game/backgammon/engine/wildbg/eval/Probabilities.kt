// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/probabilities.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the parent directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.GameResult

/** Sum of all six fields will always be 1.0 */
internal data class Probabilities(
    val winNormal: Float = 0f,
    val winGammon: Float = 0f,
    val winBg: Float = 0f,
    val loseNormal: Float = 0f,
    val loseGammon: Float = 0f,
    val loseBg: Float = 0f,
) {
    /** Rust `impl fmt::Debug for Probabilities`. */
    fun debugString(): String =
        "Probabilities: wn ${pct(winNormal)}%; wg ${pct(winGammon)}%; wb ${pct(winBg)}%; " +
            "ln ${pct(loseNormal)}%; lg ${pct(loseGammon)}%; lb ${pct(loseBg)}%"

    /** Used when writing CSV data to a file (Rust `impl fmt::Display`). */
    override fun toString(): String = "$winNormal;$winGammon;$winBg;$loseNormal;$loseGammon;$loseBg"

    fun win(): Float = winNormal + winGammon + winBg

    fun switchSides(): Probabilities = Probabilities(
        winNormal = loseNormal,
        winGammon = loseGammon,
        winBg = loseBg,
        loseNormal = winNormal,
        loseGammon = winGammon,
        loseBg = winBg,
    )

    /** Cubeless equity */
    fun equity(): Float =
        winNormal - loseNormal +
            2.0f * (winGammon - loseGammon) +
            3.0f * (winBg - loseBg)

    companion object {
        fun csvHeader(): String = "win_normal;win_gammon;win_bg;lose_normal;lose_gammon;lose_bg"

        /** Rust `impl From<[f32; 6]> for Probabilities`. */
        fun from(value: FloatArray): Probabilities = Probabilities(
            winNormal = value[0],
            winGammon = value[1],
            winBg = value[2],
            loseNormal = value[3],
            loseGammon = value[4],
            loseBg = value[5],
        )

        /** Rust `impl From<&ResultCounter> for Probabilities`. Typically used from rollouts. */
        fun from(value: ResultCounter): Probabilities {
            val sum = value.sum().toFloat()
            return Probabilities(
                winNormal = value.numOf(GameResult.WinNormal) / sum,
                winGammon = value.numOf(GameResult.WinGammon) / sum,
                winBg = value.numOf(GameResult.WinBg) / sum,
                loseNormal = value.numOf(GameResult.LoseNormal) / sum,
                loseGammon = value.numOf(GameResult.LoseGammon) / sum,
                loseBg = value.numOf(GameResult.LoseBg) / sum,
            )
        }

        /** Rust `impl From<GameResult> for Probabilities`. */
        fun from(value: GameResult): Probabilities = when (value) {
            GameResult.WinNormal -> Probabilities(winNormal = 1f)
            GameResult.WinGammon -> Probabilities(winGammon = 1f)
            GameResult.WinBg -> Probabilities(winBg = 1f)
            GameResult.LoseNormal -> Probabilities(loseNormal = 1f)
            GameResult.LoseGammon -> Probabilities(loseGammon = 1f)
            GameResult.LoseBg -> Probabilities(loseBg = 1f)
        }

        private fun pct(value: Float): String {
            val hundredths = kotlin.math.round(100.0 * value * 100.0).toLong()
            val whole = hundredths / 100
            val fraction = (hundredths % 100).toString().padStart(2, '0')
            return "$whole.$fraction"
        }
    }
}

internal class ResultCounter(results: IntArray = IntArray(6)) {
    private val results: IntArray = results.copyOf()

    fun add(result: GameResult) {
        results[result.ordinal] += 1
    }

    fun addResults(result: GameResult, amount: Int) {
        results[result.ordinal] += amount
    }

    fun sum(): Int = results.sum()

    // This works because the enum has associated integer values (discriminant), starting with zero.
    fun numOf(result: GameResult): Int = results[result.ordinal]

    fun combine(counter: ResultCounter): ResultCounter =
        ResultCounter(IntArray(6) { results[it] + counter.results[it] })

    companion object {
        /** Convenience method, mainly for tests */
        fun new(winNormal: Int, winGammon: Int, winBg: Int, loseNormal: Int, loseGammon: Int, loseBg: Int) =
            ResultCounter(intArrayOf(winNormal, winGammon, winBg, loseNormal, loseGammon, loseBg))
    }
}
