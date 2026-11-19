package ge.yet.game.dominoes.engine

import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesMove.Draw
import ge.yet.game.dominoes.domain.model.DominoesMove.Pass
import ge.yet.game.dominoes.domain.model.DominoesMove.Play
import ge.yet.game.dominoes.domain.model.LineEnd.LEFT
import ge.yet.game.dominoes.domain.model.LineEnd.RIGHT
import ge.yet.game.dominoes.domain.model.RoundEndKind
import ge.yet.game.dominoes.domain.model.SeatPosition
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.domain.model.TileOrientation
import ge.yet.game.dominoes.lineOf
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DominoesRulesTest {
    // ---- the set and the deal ----

    @Test
    fun theSetHas28DistinctTiles() {
        assertEquals(28, Tile.DoubleSix.size)
        assertEquals(28, Tile.DoubleSix.toSet().size)
        assertEquals(7, Tile.DoubleSix.count { it.isDouble })
        assertEquals(168, Tile.DoubleSix.sumOf { it.pips })
        Tile.DoubleSix.forEach { assertEquals(it, Tile.fromCode(it.code)) }
    }

    @Test
    fun twoPlayersGetSevenTilesAndThreeOrFourGetFive() {
        for ((players, size) in listOf(2 to 7, 3 to 5, 4 to 5)) {
            val round = DominoesRules.newMatch(players, seed = 3).round
            assertEquals(List(players) { size }, round.handCounts())
            assertEquals(28 - players * size, round.boneyard.size)
            val all = round.hands.flatten() + round.boneyard
            assertEquals(Tile.DoubleSix.toSet(), all.toSet())
            assertEquals(28, all.size)
        }
    }

    @Test
    fun seatsGoClockwiseFromYou() {
        assertEquals(listOf(SeatPosition.YOU, SeatPosition.TOP), SeatPosition.of(2))
        assertEquals(listOf(SeatPosition.YOU, SeatPosition.LEFT, SeatPosition.RIGHT), SeatPosition.of(3))
        assertEquals(listOf(SeatPosition.YOU, SeatPosition.LEFT, SeatPosition.TOP, SeatPosition.RIGHT), SeatPosition.of(4))
        val round = testRound(hands = listOf(listOf(t(1, 2)), listOf(t(3, 4)), listOf(t(5, 6))), line = lineOf(t(2, 2) to RIGHT))
        assertEquals(1, round.nextSeat(0))
        assertEquals(0, round.nextSeat(2))
    }

    // ---- the lead ----

    @Test
    fun roundOneIsLedByTheHighestDouble() {
        val hands = listOf(listOf(t(6, 5), t(3, 3)), listOf(t(5, 5), t(0, 1)), listOf(t(2, 2), t(6, 4)))
        assertEquals(1 to t(5, 5), DrawGame.openingLead(hands))
        for (seed in 1L..30L) {
            val round = DominoesRules.newMatch(4, seed).round
            val (seat, tile) = round.leader to round.requiredLead!!
            assertEquals(round.toAct, seat)
            assertTrue(tile in round.hands[seat])
            val doubles = round.hands.flatten().filter { it.isDouble }
            if (doubles.isNotEmpty()) assertEquals(doubles.maxBy { it.high }, tile)
            // Only the required tile may be led.
            assertEquals(listOf(Play(tile, RIGHT)), DominoesRules.legalPlays(round))
        }
    }

    @Test
    fun withNoDoubleTheHighestTileLeadsAndTiesGoToTheHigherEnd() {
        assertEquals(0 to t(6, 5), DrawGame.openingLead(listOf(listOf(t(6, 5), t(0, 1)), listOf(t(6, 4), t(5, 4)))))
        // 6|3 and 5|4 both total 9: the higher single end (6) wins.
        assertEquals(1 to t(6, 3), DrawGame.openingLead(listOf(listOf(t(5, 4), t(0, 1)), listOf(t(6, 3), t(1, 2)))))
    }

    @Test
    fun laterRoundsAreLedByTheWinnerWithAnyTile() {
        var match = DominoesRules.newMatch(2, seed = 9)
        match = playOut(match)
        val result = match.round.result!!
        val next = DominoesRules.nextRound(match)
        val expected = result.winner ?: match.round.nextSeat(match.round.leader)
        assertEquals(expected, next.round.leader)
        assertEquals(expected, next.round.toAct)
        assertNull(next.round.requiredLead)
        assertEquals(next.round.hands[expected].size, DominoesRules.legalPlays(next.round).size)
        assertEquals(2, next.round.number)
    }

    @Test
    fun afterATiedBlockTheLeadersNextSeatLeads() {
        // Seats 0 and 1 both hold 4 pips; nothing can be played on 6|6 and the boneyard is empty.
        val round = testRound(
            hands = listOf(listOf(t(1, 3)), listOf(t(2, 2)), listOf(t(4, 5))),
            line = lineOf(t(6, 6) to RIGHT),
            boneyard = emptyList(),
            leader = 2,
        )
        val blocked = round.copy(result = DrawGame.blockResult(round.hands))
        assertNull(blocked.result!!.winner)
        assertEquals(0, DrawGame.nextLeader(blocked))
    }

    // ---- end matching ----

    @Test
    fun aTileMatchesAnOpenEndWithTheTouchingHalf() {
        val line = lineOf(t(6, 3) to RIGHT)
        assertEquals(3, line.leftEnd)
        assertEquals(6, line.rightEnd)
        val round = testRound(hands = listOf(listOf(t(3, 1), t(6, 2), t(4, 5)), listOf(t(0, 0))), line = line)
        assertEquals(listOf(Play(t(3, 1), LEFT), Play(t(6, 2), RIGHT)), DominoesRules.legalPlays(round))
        val after = DominoesRules.play(round, Play(t(3, 1), LEFT))
        assertEquals(1, after.line.leftEnd)
        assertEquals(6, after.line.rightEnd)
        assertEquals("[1|3] [3|6]", after.line.toString())
        val placed = after.line.last!!
        assertEquals(LEFT, placed.end)
        assertEquals(1, placed.outer)
        assertEquals(3, placed.inner)
    }

    @Test
    fun aDoubleIsCrosswiseAndIsStillOneEnd() {
        val round = testRound(hands = listOf(listOf(t(6, 6), t(2, 4)), listOf(t(0, 0))), line = lineOf(t(6, 3) to RIGHT))
        val after = DominoesRules.play(round, Play(t(6, 6), RIGHT))
        assertEquals(TileOrientation.CROSSWISE, after.line.last!!.orientation)
        assertEquals(TileOrientation.HORIZONTAL, after.line.lead!!.orientation)
        // No spinner: the double leaves one open end of 6 and the line still has two ends.
        assertEquals(3, after.line.leftEnd)
        assertEquals(6, after.line.rightEnd)
        assertEquals(2, after.line.size)
    }

    @Test
    fun whenBothEndsMatchThePlayerChoosesTheEnd() {
        val round = testRound(hands = listOf(listOf(t(3, 5), t(1, 1)), listOf(t(0, 0))), line = lineOf(t(3, 3) to RIGHT))
        assertEquals(listOf(LEFT, RIGHT), DominoesRules.legalEnds(round, t(3, 5)))
        assertEquals("[5|3] [3|3]", DominoesRules.play(round, Play(t(3, 5), LEFT)).line.toString())
        assertEquals("[3|3] [3|5]", DominoesRules.play(round, Play(t(3, 5), RIGHT)).line.toString())
    }

    @Test
    fun aPlayOnAWrongEndIsRefused() {
        val round = testRound(hands = listOf(listOf(t(3, 1), t(4, 5)), listOf(t(0, 0))), line = lineOf(t(6, 3) to RIGHT))
        assertFalse(DominoesRules.isLegal(round, Play(t(3, 1), RIGHT)))
        assertFalse(DominoesRules.isLegal(round, Play(t(4, 5), LEFT)))
        assertFailsWith<IllegalArgumentException> { DominoesRules.play(round, Play(t(3, 1), RIGHT)) }
        assertFailsWith<IllegalArgumentException> { DominoesRules.play(round, Play(t(0, 0), RIGHT)) } // not in hand
        assertEquals(emptyList(), DominoesRules.legalEnds(round, t(4, 5)))
    }

    // ---- draw and pass ----

    @Test
    fun aSeatThatCannotPlayDrawsOneTileAtATimeUntilItCan() {
        val line = lineOf(t(6, 6) to RIGHT)
        val boneyard = listOf(t(0, 1), t(2, 3), t(6, 4), t(5, 5))
        val round = testRound(hands = listOf(listOf(t(1, 2)), listOf(t(0, 0))), line = line, boneyard = boneyard)
        assertTrue(DominoesRules.canDraw(round))
        assertFalse(DominoesRules.canPass(round))
        assertFalse(DominoesRules.isLegal(round, Pass))

        val first = DominoesRules.play(round, Draw)
        assertEquals(listOf(t(1, 2), t(0, 1)), first.hands[0])
        assertEquals(0, first.toAct) // still the same seat
        assertEquals(setOf(6), first.voids[0])
        assertTrue(DominoesRules.canDraw(first))

        val second = DominoesRules.play(first, Draw)
        val third = DominoesRules.play(second, Draw)
        assertEquals(t(6, 4), third.hands[0].last())
        assertFalse(DominoesRules.canDraw(third)) // now it can play: it must play, not draw
        assertEquals(listOf(Play(t(6, 4), LEFT), Play(t(6, 4), RIGHT)), DominoesRules.legalPlays(third))
        assertEquals(listOf(t(5, 5)), third.boneyard)
        assertFailsWith<IllegalArgumentException> { DominoesRules.play(third, Draw) }
    }

    @Test
    fun aSeatThatCannotPlayWithAnEmptyBoneyardPasses() {
        val round = testRound(
            hands = listOf(listOf(t(1, 2)), listOf(t(6, 0), t(4, 4)), listOf(t(3, 3))),
            line = lineOf(t(6, 5) to RIGHT),
            boneyard = emptyList(),
        )
        assertFalse(DominoesRules.canDraw(round))
        assertTrue(DominoesRules.canPass(round))
        val after = DominoesRules.play(round, Pass)
        assertEquals(1, after.toAct)
        assertEquals(1, after.passesInRow)
        assertEquals(setOf(5, 6), after.voids[0])
        assertNull(after.result)
        assertFailsWith<IllegalArgumentException> { DominoesRules.play(after, Pass) } // seat 1 can play 6|0
    }

    // ---- scoring ----

    @Test
    fun theDominoScoresEveryOtherHandsPips() {
        val match = DominoesRules.newMatch(3, seed = 1).let {
            it.copy(
                round = testRound(
                    hands = listOf(listOf(t(3, 1)), listOf(t(6, 6), t(0, 2)), listOf(t(5, 4))),
                    line = lineOf(t(6, 3) to RIGHT),
                ),
                scores = listOf(10, 20, 30),
            )
        }
        val after = DominoesRules.apply(match, Play(t(3, 1), LEFT))
        val result = after.round.result!!
        assertEquals(RoundEndKind.DOMINO, result.kind)
        assertEquals(0, result.winner)
        assertEquals(12 + 2 + 9, result.points)
        assertEquals(listOf(0, 14, 9), result.pipsLeft)
        assertEquals(listOf(33, 20, 30), after.scores)
        assertNull(after.result)
    }

    @Test
    fun aBlockScoresTheLowestHandAllTheOthersPips() {
        // 6|6 open both ways; nobody holds a 6 and the boneyard is empty once seat 0 plays 6|1.
        val round = testRound(
            hands = listOf(listOf(t(6, 1), t(1, 2)), listOf(t(0, 3), t(4, 5)), listOf(t(2, 5))),
            line = lineOf(t(6, 6) to RIGHT),
            boneyard = emptyList(),
        )
        val after = DominoesRules.play(round, Play(t(6, 1), RIGHT))
        // The ends are 6 and 1 and seat 0 still holds 1|2: the round goes on.
        assertNull(after.result)
        val blockedRound = testRound(
            hands = listOf(listOf(t(1, 2)), listOf(t(0, 3), t(4, 5)), listOf(t(2, 5))),
            line = lineOf(t(6, 6) to RIGHT),
            boneyard = emptyList(),
        )
        assertTrue(DominoesRules.isBlocked(blockedRound))
        val result = DrawGame.blockResult(blockedRound.hands)
        assertEquals(RoundEndKind.BLOCK, result.kind)
        assertEquals(0, result.winner) // 3 pips against 12 and 7
        assertEquals(12 + 7, result.points)
    }

    @Test
    fun aPlayThatLeavesNoSeatAbleToPlayBlocksTheRound() {
        val round = testRound(
            hands = listOf(listOf(t(6, 5), t(0, 0)), listOf(t(1, 2), t(3, 4)), listOf(t(1, 4))),
            line = lineOf(t(6, 6) to RIGHT),
            boneyard = emptyList(),
        )
        val after = DominoesRules.play(round, Play(t(6, 5), RIGHT))
        val result = after.result!!
        assertEquals(RoundEndKind.BLOCK, result.kind)
        assertEquals(0, result.winner) // 0 pips
        assertEquals(10 + 5, result.points)
    }

    @Test
    fun aTieForTheLowestBlockedHandScoresNothing() {
        val result = DrawGame.blockResult(listOf(listOf(t(1, 3)), listOf(t(2, 2)), listOf(t(4, 5))))
        assertEquals(RoundEndKind.BLOCK, result.kind)
        assertNull(result.winner)
        assertEquals(0, result.points)
    }

    // ---- the match ----

    @Test
    fun theMatchEndsAtOneHundredAndAnExactTiePlaysOn() {
        assertNull(DrawGame.matchWinner(listOf(99, 40)))
        assertEquals(0, DrawGame.matchWinner(listOf(100, 40)))
        assertEquals(1, DrawGame.matchWinner(listOf(104, 112, 3)))
        assertNull(DrawGame.matchWinner(listOf(105, 105, 3)))
        assertEquals(2, DrawGame.matchWinner(listOf(101, 101, 130)))
    }

    @Test
    fun anExactTieAtTheTopPlaysAnotherRound() {
        val base = DominoesRules.newMatch(2, seed = 4)
        val match = base.copy(
            scores = listOf(100, 105),
            round = testRound(hands = listOf(listOf(t(3, 1)), listOf(t(4, 1))), line = lineOf(t(6, 3) to RIGHT)),
        )
        val after = DominoesRules.apply(match, Play(t(3, 1), LEFT))
        assertEquals(listOf(105, 105), after.scores)
        assertNull(after.result)
        val next = DominoesRules.nextRound(after)
        assertEquals(0, next.round.leader)
        assertNull(next.result)
    }

    @Test
    fun reachingOneHundredWinsTheMatch() {
        val base = DominoesRules.newMatch(2, seed = 4)
        val match = base.copy(
            scores = listOf(90, 60),
            round = testRound(hands = listOf(listOf(t(3, 1)), listOf(t(6, 6))), line = lineOf(t(6, 3) to RIGHT)),
        )
        val after = DominoesRules.apply(match, Play(t(3, 1), LEFT))
        assertEquals(0, after.result?.winner)
        assertEquals(listOf(102, 60), after.result?.scores)
        assertFailsWith<IllegalArgumentException> { DominoesRules.nextRound(after) }
        assertFailsWith<IllegalArgumentException> { DominoesRules.apply(after, Pass) }
    }

    // ---- determinism ----

    @Test
    fun theSameSeedDealsTheSameMatch() {
        assertEquals(DominoesRules.newMatch(4, 42), DominoesRules.newMatch(4, 42))
        assertNotEquals(DominoesRules.newMatch(4, 42).round.hands, DominoesRules.newMatch(4, 43).round.hands)
        val a = playOut(DominoesRules.newMatch(3, 42))
        val b = playOut(DominoesRules.newMatch(3, 42))
        assertEquals(a, b)
        assertEquals(DominoesRules.nextRound(a), DominoesRules.nextRound(b))
    }

    @Test
    fun theShuffleIsAPermutationAndItsStateMoves() {
        val (shuffled, next) = DominoesRng.shuffle(Tile.DoubleSix, DominoesRng.seed(1))
        assertEquals(Tile.DoubleSix.toSet(), shuffled.toSet())
        assertNotEquals(Tile.DoubleSix, shuffled)
        assertNotEquals(DominoesRng.seed(1), next)
        repeat(200) { index ->
            val (value, _) = DominoesRng.nextInt(DominoesRng.seed(index.toLong()), 7)
            assertTrue(value in 0..6)
        }
    }

    /** Plays the round out with the first legal move each turn. */
    private fun playOut(start: ge.yet.game.dominoes.domain.model.DominoesMatch): ge.yet.game.dominoes.domain.model.DominoesMatch {
        var match = start
        while (!match.round.isOver) {
            val round = match.round
            val move: DominoesMove = DominoesRules.legalPlays(round).firstOrNull()
                ?: if (DominoesRules.canDraw(round)) Draw else Pass
            match = DominoesRules.apply(match, move)
        }
        return match
    }
}
