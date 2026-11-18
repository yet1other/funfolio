// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/multiply.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the parent directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.ALL_21
import ge.yet.game.backgammon.engine.wildbg.GamePhase
import ge.yet.game.backgammon.engine.wildbg.Position

/**
 * Looks one more ply ahead
 *
 * It calculates for all 21 possible dice rolls the best response of the opponent and then takes
 * the average of the resulting evaluations (reversed of course to see it from 'x' side again).
 *
 * Currently all possible moves are evaluated.
 * In the future we could speed things up by not evaluating really bad moves multi-ply.
 */
internal class MultiPlyEvaluator<T : Evaluator>(val evaluator: T) : Evaluator {
    override fun eval(pos: Position): Probabilities {
        val phase = pos.gamePhase()
        if (phase is GamePhase.GameOver) {
            return Probabilities.from(phase.result)
        }

        var winNormal = 0f
        var winGammon = 0f
        var winBg = 0f
        var loseNormal = 0f
        var loseGammon = 0f
        var loseBg = 0f
        ALL_21
            .map { (dice, number) ->
                val probabilities = evaluator.positionsAndProbabilitiesByEquity(pos, dice).first().second
                probabilities to number.toFloat()
            }
            .forEach { (probabilities, number) ->
                winNormal += probabilities.winNormal * number
                winGammon += probabilities.winGammon * number
                winBg += probabilities.winBg * number
                loseNormal += probabilities.loseNormal * number
                loseGammon += probabilities.loseGammon * number
                loseBg += probabilities.loseBg * number
            }
        return Probabilities(
            winNormal = winNormal / 36f,
            winGammon = winGammon / 36f,
            winBg = winBg / 36f,
            loseNormal = loseNormal / 36f,
            loseGammon = loseGammon / 36f,
            loseBg = loseBg / 36f,
        )
    }
}
