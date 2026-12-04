package ge.yet.game.poker.ai

import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.engine.PokerRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Whole tables played by the AI at every seat: 200 seeded tables of 2 to 6 seats, every level
 * at the table (Loose, Steady and Sharp, each with [ROLLOUTS] rollouts to keep the run short),
 * at most [MAX_HANDS] hands each. Every action must be legal, every chip must stay at the
 * table, every hand must complete with its pots paid out, and a table that ends must end
 * with one seat holding every chip.
 */
class PokerFullGameTest {
    @Test
    fun twoHundredSeededTablesPlayLegallyAndKeepEveryChip() {
        var finished = 0
        var hands = 0
        var decisions = 0
        var showdowns = 0
        var allIns = 0
        val levels = PokerAiLevel.entries
        for (seed in 1L..TABLES) {
            val seats = PokerSetup.MIN_SEATS + (seed % (PokerSetup.MAX_SEATS - PokerSetup.MIN_SEATS + 1)).toInt()
            val atTable = List(seats) { levels[((seed + it) % levels.size).toInt()] }
            val chips = seats * PokerSetup.STARTING_STACK
            val outcome = PokerSelfPlay.playTable(
                seed = seed,
                levels = atTable,
                maxHands = MAX_HANDS,
                rollouts = ROLLOUTS,
                onAction = { before, action, after ->
                    assertTrue(PokerRules.isLegal(before, action), "seed $seed: illegal $action")
                    assertEquals(chips, after.totalChips, "seed $seed: chips after $action")
                    val hand = after.hand!!
                    assertTrue(hand.players.all { it.stack >= 0 && it.committed >= 0 }, "seed $seed: negative chips")
                    if (action is PokerAction.RaiseTo && hand.player(before.hand!!.toAct!!).allIn) allIns++
                },
            )
            val table = outcome.table
            val last = table.hand!!
            assertTrue(last.isComplete, "seed $seed: the last hand completes")
            val result = last.result!!
            assertEquals(last.pot, result.pots.sumOf { it.amount }, "seed $seed: the pots hold every chip put in")
            assertEquals(last.pot, result.winnings.sum(), "seed $seed: every pot paid")
            assertEquals(chips, table.seats.sumOf { it.stack }, "seed $seed: the stacks hold every chip")
            assertEquals(outcome.hands, table.handsPlayed)
            if (result.showdown) showdowns++
            if (outcome.finished) {
                finished++
                assertEquals(1, table.seats.count { it.stack > 0 }, "seed $seed: one seat left")
                assertTrue(table.seats.any { it.stack == chips }, "seed $seed: the winner holds every chip")
                val end = PokerRules.outcome(table)
                assertEquals(if (table.seats[PokerRecord.HUMAN].stack == 0) TableEnd.BUST else TableEnd.WON, end, "seed $seed")
            }
            hands += outcome.hands
            decisions += outcome.decisions
        }
        println("full game: $TABLES tables, $finished finished, $hands hands, $decisions decisions, $showdowns last-hand showdowns, $allIns all-in raises")
        assertTrue(finished >= TABLES / 4, "tables that reach an end: $finished")
        assertTrue(allIns > 0)
    }

    private companion object {
        const val TABLES = 200L
        const val MAX_HANDS = 250
        const val ROLLOUTS = 24
    }
}
