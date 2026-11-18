package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.domain.model.BackgammonSide.BLACK
import ge.yet.game.backgammon.domain.model.BackgammonSide.WHITE
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.backgammon.engine.board
import ge.yet.game.backgammon.engine.gameWith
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

class BackgammonAiTest {
    private val opening31 = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(3, 1))

    @Test
    fun noviceTakesADirectBearOffWhenOneExists() {
        val board = board(white = mapOf(6 to 3, 5 to 2, 0 to 10), black = mapOf(12 to 15))
        val game = gameWith(board, WHITE, BackgammonDice(6, 1))
        repeat(20) { seed ->
            val play = BackgammonSearch(Random(seed)).choose(game, BackgammonAiLevel.NOVICE, SearchBudget.Unlimited)
            assertTrue(play.moves.any { it.bearsOff }, "seed $seed: $play")
        }
    }

    @Test
    fun noviceIsRandomOtherwise() {
        val chosen = (0 until 30).map { seed ->
            BackgammonSearch(Random(seed)).choose(opening31, BackgammonAiLevel.NOVICE, SearchBudget.Unlimited).result
        }.toSet()
        assertTrue(chosen.size > 3)
    }

    @Test
    fun casualPrefersHitting() {
        // A black blot on White's point 21 (Black's own 4) is hit by 24 → 21 with the 3.
        val board = board(white = mapOf(24 to 2, 13 to 5, 8 to 3, 6 to 5), black = mapOf(4 to 1, 13 to 5, 8 to 4, 6 to 5))
        val game = gameWith(board, WHITE, BackgammonDice(3, 1))
        repeat(10) { seed ->
            val play = BackgammonSearch(Random(seed)).choose(game, BackgammonAiLevel.CASUAL, SearchBudget.Unlimited)
            assertTrue(play.moves.any { it.hit }, "seed $seed: $play")
        }
    }

    @Test
    fun casualMakesAPointWhenNothingCanBeHit() {
        val play = BackgammonSearch(Random(1)).choose(opening31, BackgammonAiLevel.CASUAL, SearchBudget.Unlimited)
        val before = BackgammonFeatures(opening31.board, WHITE).madePoints
        assertEquals(before + 1, BackgammonFeatures(play.result, WHITE).madePoints)
    }

    @Test
    fun clubMakesTheFivePointWithAnOpening31() {
        val play = BackgammonSearch(Random(1)).choose(opening31, BackgammonAiLevel.CLUB, SearchBudget.Unlimited)
        assertEquals(WHITE to 2, play.result.at(5))
    }

    @Test
    fun clubPlaysForBlackToo() {
        val game = gameWith(BackgammonBoard.STARTING, BLACK, BackgammonDice(3, 1))
        val play = BackgammonSearch(Random(1)).choose(game, BackgammonAiLevel.CLUB, SearchBudget.Unlimited)
        // Black's own 5-point is the absolute 20.
        assertEquals(BLACK to 2, play.result.at(20))
    }

    @Test
    fun everyLevelReturnsALegalPlay() {
        for (level in BackgammonAiLevel.entries) {
            val play = BackgammonSearch(Random(3)).choose(opening31, level, SearchBudget.Unlimited)
            val legal = BackgammonRules.legalPlays(opening31.board, WHITE, opening31.dice!!).map { it.result }
            assertTrue(play.result in legal, "level $level")
        }
    }

    @Test
    fun aRollWithoutALegalMoveGivesTheEmptyPlay() {
        val board = board(
            white = mapOf(25 to 2, 13 to 13),
            black = mapOf(1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 6 to 2, 14 to 3),
        )
        val play = BackgammonSearch(Random(1)).choose(gameWith(board, WHITE, BackgammonDice(5, 2)), BackgammonAiLevel.CLUB, SearchBudget.Unlimited)
        assertTrue(play.moves.isEmpty())
        assertEquals(board, play.result)
    }

    @Test
    fun theFeaturesCountShotsAndPrimes() {
        val features = BackgammonFeatures(BackgammonBoard.STARTING, WHITE)
        assertEquals(167, features.pips)
        assertEquals(167, features.opponentPips)
        assertTrue(features.isContact)
        assertEquals(4, features.madePoints)
        assertEquals(1, features.homePoints)
        assertEquals(1, features.anchors)
        assertEquals(0, features.exposure.shots)
        // A single blot 6 pips in front of a black checker is hit by 17 rolls in 36 (direct 6s and combinations).
        val blot = BackgammonFeatures(board(white = mapOf(18 to 1, 6 to 14), black = mapOf(13 to 15)), WHITE)
        assertTrue(blot.exposure.shots in 11..20, "shots ${blot.exposure.shots}")
    }

    // ---- the runner: deadline and cancellation, never raw speed ----

    @Test
    fun theRunnerStopsAtTheDeadlineAndReturnsTheBestPlaySoFar() = runTest {
        val clock = TestTimeSource()
        var iterations = 0
        val slow = NetworkPlayer { _, plays, _, budget ->
            // A fake search that only stops when the budget says so; each step costs 100 ms of test time.
            while (!budget.exhausted()) {
                iterations++
                clock += 100.milliseconds
            }
            plays.first()
        }
        val runner = DefaultBackgammonAiRunner(network = { slow }, dispatcher = Dispatchers.Default, clock = clock)
        val play = runner.choose(opening31, BackgammonAiLevel.STRONG)
        assertTrue(play.moves.isNotEmpty())
        // 900 ms at 100 ms per step: the deadline, not the work, ended the search.
        assertEquals(9, iterations)
    }

    @Test
    fun theRunnerStopsWhenItsCoroutineIsCancelled() = runTest {
        val started = CompletableDeferred<Unit>()
        var sawExhausted = false
        val endless = NetworkPlayer { _, plays, _, budget ->
            started.complete(Unit)
            while (!budget.exhausted()) {
                // Spins until cancelled; the clock never advances, so only cancellation can stop it.
            }
            sawExhausted = true
            plays.first()
        }
        val runner = DefaultBackgammonAiRunner(network = { endless }, dispatcher = Dispatchers.Default, clock = TestTimeSource())
        val job = async(Dispatchers.Default) { runner.choose(opening31, BackgammonAiLevel.EXPERT) }
        started.await()
        job.cancel()
        job.join()
        assertTrue(job.isCancelled)
        assertTrue(sawExhausted)
    }

    @Test
    fun theHintIsTheClubsFirstMove() = runTest {
        val runner = DefaultBackgammonAiRunner(network = { null }, random = Random(1))
        val hint = runner.hint(opening31)
        val club = BackgammonSearch(Random(1)).choose(opening31, BackgammonAiLevel.CLUB, SearchBudget.Unlimited)
        assertEquals(club.moves.first(), hint)
    }

    @Test
    fun theHintFollowsAPartlyPlayedTurn() = runTest {
        val runner = DefaultBackgammonAiRunner(network = { null })
        val partly: BackgammonGame = BackgammonRules.move(opening31, BackgammonRules.legalMoves(opening31).first { it.from == 8 && it.die == 3 })
        val hint = runner.hint(partly)
        assertEquals(1, hint?.die)
        assertTrue(hint in BackgammonRules.legalMoves(partly))
    }

    @Suppress("unused")
    private fun BackgammonPlay.describe() = moves.joinToString { "${it.from}/${it.to}" }
}
