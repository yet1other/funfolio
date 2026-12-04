package ge.yet.game.poker.ai

import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.engine.PokerRng
import ge.yet.game.poker.engine.PokerRules
import kotlin.random.Random

/** Seeded AI-only tables: every seat, seat 0 included, is played by [PokerStrategy]. */
internal object PokerSelfPlay {
    data class Outcome(val table: PokerTable, val hands: Int, val decisions: Int, val finished: Boolean)

    /**
     * Plays a table of `levels.size` seats from [seed] until one seat holds every chip or
     * [maxHands] hands are played. [rollouts] replaces each level's rollout count when given
     * (to keep long runs short). [onDecision] sees the table before each AI action, and
     * [onAction] the table before and after it.
     */
    fun playTable(
        seed: Long,
        levels: List<PokerAiLevel>,
        maxHands: Int,
        rollouts: Int? = null,
        stack: Int = PokerSetup.STARTING_STACK,
        onDecision: (PokerTable) -> Unit = {},
        onAction: (before: PokerTable, action: PokerAction, after: PokerTable) -> Unit = { _, _, _ -> },
    ): Outcome {
        var table = PokerRules.newTable(levels.size, seed, stack)
        var hands = 0
        var decisions = 0
        while (table.seats.count { it.stack > 0 } >= 2 && hands < maxHands) {
            table = PokerRules.startHand(table)
            hands++
            while (!table.hand!!.isComplete) {
                if (table.hand!!.phase == HandPhase.STREET_END) {
                    table = PokerRules.advance(table)
                    continue
                }
                onDecision(table)
                val view = PokerView.of(table)
                val level = levels[view.seat]
                val random = Random(PokerRng.mix(table.hand!!.seed + decisions))
                val action = PokerStrategy.choose(view, level, random, SearchBudget.Unlimited, rollouts ?: level.rollouts)
                val before = table
                table = PokerRules.apply(table, action)
                onAction(before, action, table)
                decisions++
            }
        }
        return Outcome(table, hands, decisions, finished = table.seats.count { it.stack > 0 } == 1)
    }
}
