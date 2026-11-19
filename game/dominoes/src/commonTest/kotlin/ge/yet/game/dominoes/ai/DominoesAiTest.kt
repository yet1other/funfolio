package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.LineEnd.LEFT
import ge.yet.game.dominoes.domain.model.LineEnd.RIGHT
import ge.yet.game.dominoes.engine.DominoesRng
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.dominoes.lineOf
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class DominoesAiTest {
    private fun choose(round: DominoesRound, level: DominoesAiLevel, seed: Int = 1): DominoesMove.Play =
        DominoesStrategy.choose(DominoesView.of(round), level, Random(seed), SearchBudget.Unlimited)

    @Test
    fun noviceAlwaysPlaysALegalTile() {
        val round = testRound(hands = listOf(listOf(t(3, 1), t(6, 2), t(6, 5), t(0, 0)), listOf(t(4, 4))), line = lineOf(t(6, 3) to RIGHT))
        val legal = DominoesRules.legalPlays(round)
        val seen = (1..40).map { choose(round, DominoesAiLevel.NOVICE, it) }.toSet()
        assertTrue(legal.containsAll(seen))
        assertTrue(seen.size > 1, "random over $seen")
    }

    @Test
    fun casualPlaysItsHeaviestTile() {
        val round = testRound(hands = listOf(listOf(t(3, 1), t(6, 2), t(6, 5), t(0, 0)), listOf(t(4, 4))), line = lineOf(t(6, 3) to RIGHT))
        assertEquals(DominoesMove.Play(t(6, 5), RIGHT), choose(round, DominoesAiLevel.CASUAL))
    }

    @Test
    fun clubPrefersADoubleWhileTheHandIsLarge() {
        // 2|2 (4 pips) against 1|6 (7 pips): early on, the double goes first.
        val hand = listOf(t(2, 2), t(2, 3), t(0, 1), t(4, 5), t(1, 6))
        val early = testRound(hands = listOf(hand, listOf(t(4, 4))), line = lineOf(t(2, 6) to RIGHT))
        assertEquals(t(2, 2), choose(early, DominoesAiLevel.CLUB).tile)
        assertEquals(t(1, 6), choose(early, DominoesAiLevel.CASUAL).tile)
    }

    @Test
    fun clubKeepsASpreadOfSuits() {
        val hand = listOf(t(5, 1), t(5, 3), t(1, 4), t(1, 0))
        val round = testRound(hands = listOf(hand, listOf(t(6, 6))), line = lineOf(t(5, 6) to RIGHT))
        // Playing 5|3 leaves suits {1,5,4,0}; playing 5|1 leaves {5,3,1,4,0}: the spread outweighs 2 pips.
        assertEquals(t(5, 1), choose(round, DominoesAiLevel.CLUB).tile)
        assertEquals(t(5, 3), choose(round, DominoesAiLevel.CASUAL).tile)
    }

    @Test
    fun strongBlocksASeatThatShowedItLacksTheSuits() {
        val hand = listOf(t(3, 4), t(3, 5), t(0, 0))
        val voids = listOf(emptySet(), setOf(3, 4))
        val round = testRound(hands = listOf(hand, listOf(t(6, 6), t(1, 2))), line = lineOf(t(3, 3) to RIGHT), voids = voids)
        assertEquals(t(3, 5), choose(round, DominoesAiLevel.CLUB).tile)
        assertEquals(t(3, 4), choose(round, DominoesAiLevel.STRONG).tile)
    }

    @Test
    fun theAiSeesOnlyThePublicTableAtLevelsOneToFour() {
        for (seed in 1L..60L) {
            val (round, twin) = twinPositions(seed)
            val players = round.playerCount
            assertEquals(DominoesView.of(round), DominoesView.of(twin), "seed $seed: the views match")
            for (level in listOf(DominoesAiLevel.NOVICE, DominoesAiLevel.CASUAL, DominoesAiLevel.CLUB, DominoesAiLevel.STRONG)) {
                if (DominoesRules.legalPlays(round).isEmpty()) continue
                assertEquals(
                    choose(round, level, seed.toInt()),
                    choose(twin, level, seed.toInt()),
                    "seed $seed, $players players, $level",
                )
            }
        }
    }

    // ---- the runner: deadline and cancellation, never raw speed ----

    @Test
    fun theRunnerStopsAtTheDeadlineAndReturnsTheBestPlaySoFar() = runTest {
        val clock = TestTimeSource()
        var steps = 0
        val slow = DominoesSearch { view, _, _, budget ->
            // Each step costs 50 ms of test time; only the budget stops it.
            while (!budget.exhausted()) {
                steps++
                clock += 50.milliseconds
            }
            view.legalPlays.first()
        }
        val runner = DefaultDominoesAiRunner(dispatcher = Dispatchers.Default, clock = clock, search = slow)
        val round = testRound(hands = listOf(listOf(t(3, 1), t(6, 2)), listOf(t(4, 4))), line = lineOf(t(6, 3) to RIGHT))
        val play = runner.choose(DominoesView.of(round), DominoesAiLevel.EXPERT)
        assertTrue(DominoesRules.isLegal(round, play))
        // 900 ms at 50 ms a step: the deadline, not the work, ended the search.
        assertEquals(18, steps)
    }

    @Test
    fun eachLevelHasItsOwnDeadline() = runTest {
        val round = testRound(hands = listOf(listOf(t(3, 1), t(6, 2)), listOf(t(4, 4))), line = lineOf(t(6, 3) to RIGHT))
        val expected = mapOf(1 to 100, 2 to 150, 3 to 250, 4 to 400, 5 to 900)
        for (level in DominoesAiLevel.entries) {
            val clock = TestTimeSource()
            var spent = 0
            val search = DominoesSearch { view, _, _, budget ->
                while (!budget.exhausted()) {
                    spent += 10
                    clock += 10.milliseconds
                }
                view.legalPlays.first()
            }
            DefaultDominoesAiRunner(dispatcher = Dispatchers.Default, clock = clock, search = search).choose(DominoesView.of(round), level)
            assertEquals(expected.getValue(level.number), spent, "$level")
        }
    }

    @Test
    fun theRunnerStopsWhenItsCoroutineIsCancelled() = runTest {
        val started = CompletableDeferred<Unit>()
        var sawExhausted = false
        val endless = DominoesSearch { view, _, _, budget ->
            started.complete(Unit)
            while (!budget.exhausted()) {
                // The clock never moves: only cancellation can stop this.
            }
            sawExhausted = true
            view.legalPlays.first()
        }
        val runner = DefaultDominoesAiRunner(dispatcher = Dispatchers.Default, clock = TestTimeSource(), search = endless)
        val round = testRound(hands = listOf(listOf(t(3, 1), t(6, 2)), listOf(t(4, 4))), line = lineOf(t(6, 3) to RIGHT))
        val job = async(Dispatchers.Default) { runner.choose(DominoesView.of(round), DominoesAiLevel.EXPERT) }
        started.await()
        job.cancel()
        job.join()
        assertTrue(job.isCancelled)
        assertTrue(sawExhausted)
    }

    @Test
    fun theRealRunnerReturnsALegalPlayAtEveryLevel() = runTest {
        val runner = DefaultDominoesAiRunner(random = Random(3))
        val round = DominoesRules.newMatch(4, seed = 12).round
        for (level in DominoesAiLevel.entries) {
            val play = runner.choose(DominoesView.of(round), level)
            assertTrue(DominoesRules.isLegal(round, play), "$level $play")
        }
        val mid = testRound(hands = listOf(listOf(t(3, 1), t(6, 2), t(1, 1)), listOf(t(4, 4), t(0, 5))), line = lineOf(t(6, 3) to RIGHT, t(3, 2) to LEFT))
        for (level in DominoesAiLevel.entries) assertTrue(DominoesRules.isLegal(mid, runner.choose(DominoesView.of(mid), level)))
    }

    /**
     * A mid-round position from [seed] and its twin: the same table, the same hand for the seat
     * to act, but the hidden tiles (other hands and the boneyard) dealt again.
     */
    private fun twinPositions(seed: Long): Pair<DominoesRound, DominoesRound> {
        val players = 2 + (seed % 3).toInt()
        var round = DominoesRules.newMatch(players, seed).round
        val random = Random(seed)
        repeat(random.nextInt(0, 9)) {
            if (round.isOver) return@repeat
            val plays = DominoesRules.legalPlays(round)
            val move: DominoesMove = when {
                plays.isNotEmpty() -> plays[random.nextInt(plays.size)]
                DominoesRules.canDraw(round) -> DominoesMove.Draw
                else -> DominoesMove.Pass
            }
            val next = DominoesRules.play(round, move)
            if (!next.isOver) round = next
        }
        val seat = round.toAct
        val hidden = (0 until players).filter { it != seat }.flatMap { round.hands[it] } + round.boneyard
        val (reshuffled, _) = DominoesRng.shuffle(hidden, DominoesRng.seed(seed * 31))
        var cursor = 0
        val hands = round.hands.mapIndexed { index, hand ->
            if (index == seat) hand else reshuffled.subList(cursor, cursor + hand.size).toList().also { cursor += hand.size }
        }
        val twin = round.copy(hands = hands, boneyard = reshuffled.drop(cursor))
        return round to twin
    }
}
