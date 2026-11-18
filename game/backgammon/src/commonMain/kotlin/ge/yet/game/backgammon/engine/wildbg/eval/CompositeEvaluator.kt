// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/composite.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in the parent directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// the ONNX file loading was replaced by the two evaluators being passed in (MlpEvaluator over the
// moko file resources, see ge.yet.game.backgammon.engine.MlpEvaluator).

package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.wildbg.GamePhase
import ge.yet.game.backgammon.engine.wildbg.OngoingPhase
import ge.yet.game.backgammon.engine.wildbg.Position

/**
 * Evaluates each position with the matching of two evaluators (contact and race) plus game_over evaluations.
 *
 * This is pretty much the same as the "Composite" GoF design pattern.
 */
internal class CompositeEvaluator(
    private val contactEvaluator: Evaluator,
    private val raceEvaluator: Evaluator,
) : BatchEvaluator {
    override fun evalPositions(positions: List<Position>): List<Pair<Position, Probabilities>> {
        val length = positions.size
        val gameOver = ArrayList<Pair<Position, Probabilities>>(length)
        val contact = ArrayList<Position>()
        val race = ArrayList<Position>()

        for (position in positions) {
            when (val phase = position.gamePhase()) {
                is GamePhase.Ongoing -> when (phase.phase) {
                    OngoingPhase.Contact -> contact.add(position)
                    OngoingPhase.Race -> race.add(position)
                }
                is GamePhase.GameOver -> gameOver.add(position to Probabilities.from(phase.result))
            }
        }
        val contactResults = contactEvaluator.evalBatch(contact)
        val raceResults = raceEvaluator.evalBatch(race)
        gameOver.addAll(contactResults)
        gameOver.addAll(raceResults)

        return gameOver
    }
}
