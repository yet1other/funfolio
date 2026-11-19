package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesMatch
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.RoundEndKind
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.domain.model.pipCount
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.dominoes.engine.DrawGame
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * 200 seeded matches between AI players, with 2, 3 and 4 players and mixed levels 1–4, each
 * played to its end. Every move is checked against the rules, the 28 tiles are counted after
 * every move, and every round and match result is checked. Level 5 is left out to keep the run
 * short; it uses the same rules through level 3 playouts and is covered by
 * DominoesMonteCarloTest.
 */
class DominoesFullMatchTest {
    private val levels = listOf(DominoesAiLevel.NOVICE, DominoesAiLevel.CASUAL, DominoesAiLevel.CLUB, DominoesAiLevel.STRONG)

    @Test
    fun twoHundredSeededMatchesEndLegally() {
        var rounds = 0
        var moves = 0
        var dominoes = 0
        var blocks = 0
        var tiedBlocks = 0
        val byPlayers = IntArray(5)
        repeat(MATCHES) { index ->
            val seed = 1_000L + index
            val players = 2 + index % 3
            val random = Random(seed)
            val seatLevels = List(players) { levels[random.nextInt(levels.size)] }
            var match = DominoesRules.newMatch(players, seed)
            var expectedScores = List(players) { 0 }
            var roundsInMatch = 0
            while (!match.isOver) {
                checkDeal(match.round, players, roundsInMatch == 0, seed)
                while (!match.round.isOver) {
                    val before = match.round
                    val move = DominoesSelfPlay.move(before, seatLevels[before.toAct], random)
                    if (!DominoesRules.isLegal(before, move)) fail("seed $seed: illegal $move")
                    match = DominoesRules.apply(match, move)
                    checkMove(before, move, match.round, seed)
                    moves++
                }
                val result = match.round.result!!
                checkRoundResult(match.round, seed)
                when {
                    result.kind == RoundEndKind.DOMINO -> dominoes++
                    result.winner == null -> tiedBlocks++
                    else -> blocks++
                }
                expectedScores = result.winner?.let { w -> expectedScores.mapIndexed { i, s -> if (i == w) s + result.points else s } } ?: expectedScores
                assertEquals(expectedScores, match.scores, "seed $seed: scores")
                rounds++
                roundsInMatch++
                assertTrue(roundsInMatch <= MAX_ROUNDS, "seed $seed: $roundsInMatch rounds")
                if (!match.isOver) {
                    assertNull(DrawGame.matchWinner(match.scores), "seed $seed: the match should have ended")
                    match = DominoesRules.nextRound(match)
                    val previous = result.winner
                    assertTrue(previous == null || match.round.leader == previous, "seed $seed: the winner leads")
                }
            }
            checkMatchResult(match, seed)
            byPlayers[players]++
        }
        println("full-match: $MATCHES matches (2p ${byPlayers[2]}, 3p ${byPlayers[3]}, 4p ${byPlayers[4]}), $rounds rounds, $moves moves; $dominoes dominoes, $blocks blocks, $tiedBlocks tied blocks")
        assertEquals(MATCHES, byPlayers.sum())
        assertTrue(dominoes > 0 && blocks > 0, "both round ends occur")
    }

    private fun checkDeal(round: DominoesRound, players: Int, first: Boolean, seed: Long) {
        val size = DrawGame.handSize(players)
        assertEquals(List(players) { size }, round.handCounts(), "seed $seed: deal sizes")
        assertTrue(round.line.isEmpty)
        if (first) {
            val lead = assertNotNull(round.requiredLead, "seed $seed: round 1 has a required lead")
            assertEquals(DrawGame.openingLead(round.hands), round.leader to lead)
        } else {
            assertNull(round.requiredLead)
        }
        checkTiles(round, seed)
    }

    private fun checkMove(before: DominoesRound, move: DominoesMove, after: DominoesRound, seed: Long) {
        checkTiles(after, seed)
        // The line is a legal chain: replaying it tile by tile matches every end.
        val replayed = after.line.placements.fold(LineOfPlay.EMPTY) { line, p -> line.place(p.tile, p.seat, p.end ?: LineEnd.RIGHT) }
        assertEquals(after.line.leftEnd, replayed.leftEnd)
        assertEquals(after.line.rightEnd, replayed.rightEnd)
        val seat = before.toAct
        when (move) {
            is DominoesMove.Play -> {
                assertEquals(before.hands[seat].size - 1, after.hands[seat].size)
                assertEquals(move.tile, after.line.last!!.tile)
                if (!after.isOver) assertEquals(before.nextSeat(seat), after.toAct, "seed $seed: turn order")
            }
            DominoesMove.Draw -> {
                assertTrue(!DominoesRules.canPlay(before), "seed $seed: drew while able to play")
                assertEquals(before.boneyard.first(), after.hands[seat].last())
                assertEquals(seat, after.toAct)
            }
            DominoesMove.Pass -> {
                assertTrue(before.boneyard.isEmpty() && !DominoesRules.canPlay(before), "seed $seed: an illegal pass")
                if (!after.isOver) assertEquals(before.nextSeat(seat), after.toAct)
            }
        }
        // What the table knows is true: no seat holds a suit it showed it lacks. The one exception
        // is a seat that just drew a playable tile: it holds that tile until it plays it this turn.
        for (index in 0 until after.playerCount) {
            if (move == DominoesMove.Draw && index == seat && DominoesRules.canPlay(after)) continue
            val voids = after.voids[index]
            assertTrue(after.hands[index].none { tile -> voids.any(tile::has) }, "seed $seed: seat $index voids $voids")
        }
    }

    private fun checkTiles(round: DominoesRound, seed: Long) {
        val all = round.hands.flatten() + round.boneyard + round.line.placements.map { it.tile }
        assertEquals(Tile.SET_SIZE, all.size, "seed $seed: 28 tiles")
        assertEquals(Tile.DoubleSix.toSet(), all.toSet(), "seed $seed: each tile once")
    }

    private fun checkRoundResult(round: DominoesRound, seed: Long) {
        val result = round.result!!
        val pips = round.hands.map { it.pipCount() }
        assertEquals(pips, result.pipsLeft)
        when (result.kind) {
            RoundEndKind.DOMINO -> {
                val winner = result.winner!!
                assertTrue(round.hands[winner].isEmpty(), "seed $seed: the domino empties the hand")
                assertEquals(pips.sum(), result.points)
            }
            RoundEndKind.BLOCK -> {
                assertTrue(round.boneyard.isEmpty() && (0 until round.playerCount).none { DominoesRules.canPlay(round.copy(result = null), it) }, "seed $seed: a real block")
                val lowest = pips.min()
                if (pips.count { it == lowest } > 1) {
                    assertNull(result.winner)
                    assertEquals(0, result.points)
                } else {
                    assertEquals(pips.indexOf(lowest), result.winner)
                    assertEquals(pips.sum() - lowest, result.points)
                }
            }
        }
    }

    private fun checkMatchResult(match: DominoesMatch, seed: Long) {
        val result = assertNotNull(match.result)
        val top = match.scores.max()
        assertTrue(top >= DrawGame.target, "seed $seed: the winner reached 100")
        assertEquals(top, match.scores[result.winner])
        assertEquals(1, match.scores.count { it == top }, "seed $seed: no tie at the top")
    }

    private companion object {
        const val MATCHES = 200
        const val MAX_ROUNDS = 100
    }
}
