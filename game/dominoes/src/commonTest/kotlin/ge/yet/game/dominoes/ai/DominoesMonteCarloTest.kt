package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.LineEnd.LEFT
import ge.yet.game.dominoes.domain.model.LineEnd.RIGHT
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.dominoes.lineOf
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DominoesMonteCarloTest {
    private val position = testRound(
        hands = listOf(
            listOf(t(3, 1), t(6, 2), t(1, 1), t(5, 5)),
            listOf(t(4, 4), t(0, 5), t(0, 0)),
            listOf(t(2, 2), t(4, 6), t(0, 3)),
        ),
        line = lineOf(t(6, 3) to RIGHT, t(3, 2) to LEFT, t(6, 6) to RIGHT),
        voids = listOf(emptySet(), setOf(2), setOf(1, 5)),
    )

    @Test
    fun aFullSearchUsesTwoHundredDealsAndPlaysALegalTile() {
        val result = DominoesMonteCarlo.search(DominoesView.of(position), Random(1), SearchBudget.Unlimited)
        assertEquals(DominoesMonteCarlo.DEALS, result.deals)
        assertTrue(DominoesRules.isLegal(position, result.play))
        assertEquals(DominoesRules.legalPlays(position).size, result.means.size)
        assertEquals(result.means.maxOf { it.second }, result.means.first { it.first == result.play }.second)
    }

    @Test
    fun theSearchStopsWhenTheBudgetIsSpentAndKeepsItsBestSoFar() {
        var checks = 0
        val budget = SearchBudget { ++checks > 7 }
        val result = DominoesMonteCarlo.search(DominoesView.of(position), Random(1), budget)
        assertEquals(7, result.deals)
        assertTrue(DominoesRules.isLegal(position, result.play))
    }

    @Test
    fun withNoTimeAtAllTheSearchFallsBackToLevelThree() {
        val view = DominoesView.of(position)
        val result = DominoesMonteCarlo.search(view, Random(1), SearchBudget { true })
        assertEquals(0, result.deals)
        assertEquals(DominoesStrategy.club(view), result.play)
    }

    @Test
    fun theSameSeedMakesTheSameChoice() {
        val view = DominoesView.of(position)
        val a = DominoesMonteCarlo.search(view, Random(9), SearchBudget.Unlimited)
        val b = DominoesMonteCarlo.search(view, Random(9), SearchBudget.Unlimited)
        assertEquals(a, b)
    }

    @Test
    fun dealsKeepTheCountsAndTheKnownPasses() {
        val view = DominoesView.of(position)
        val unseen = view.unseenTiles()
        val random = Random(4)
        repeat(300) {
            val round = DominoesMonteCarlo.sampleRound(view, unseen, random)
            assertEquals(position.handCounts(), round.handCounts())
            assertEquals(position.boneyard.size, round.boneyard.size)
            assertEquals(position.hands[0], round.hands[0])
            val all = round.hands.flatten() + round.boneyard + round.line.placements.map { it.tile }
            assertEquals(Tile.DoubleSix.toSet(), all.toSet())
            assertEquals(28, all.size)
            assertTrue(round.hands[1].none { it.has(2) }, "seat 1 lacks 2s: ${round.hands[1]}")
            assertTrue(round.hands[2].none { it.has(1) || it.has(5) }, "seat 2 lacks 1s and 5s: ${round.hands[2]}")
        }
    }

    @Test
    fun impossibleConstraintsFallBackToAFreeDeal() {
        // Seat 1 "lacks" every suit: no hand can satisfy it, so the deal ignores the constraint.
        val view = DominoesView.of(position.copy(voids = listOf(emptySet(), (0..6).toSet(), emptySet())))
        val round = DominoesMonteCarlo.sampleRound(view, view.unseenTiles(), Random(2))
        assertEquals(3, round.hands[1].size)
    }

    @Test
    fun aPlayoutEndsTheRoundAndScoresItForTheSeat() {
        val view = DominoesView.of(position)
        val round = DominoesMonteCarlo.sampleRound(view, view.unseenTiles(), Random(5))
        for (play in view.legalPlays) {
            val score = DominoesMonteCarlo.playout(round, play, seat = 0)
            assertTrue(score in -168.0..168.0)
        }
    }

    @Test
    fun aSingleLegalPlayNeedsNoSearch() {
        val round = testRound(hands = listOf(listOf(t(3, 1), t(4, 5)), listOf(t(0, 0))), line = lineOf(t(6, 3) to RIGHT))
        val result = DominoesMonteCarlo.search(DominoesView.of(round), Random(1), SearchBudget.Unlimited)
        assertEquals(DominoesMove.Play(t(3, 1), LEFT), result.play)
        assertEquals(0, result.deals)
    }
}
