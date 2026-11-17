package ge.yet.game.chess.ai

import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.chess.domain.rules.ChessSquare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class ChessSearchTest {
    private fun sq(name: String) = requireNotNull(ChessSquare.parse(name))

    private val mateInOne = "6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1" // Ra8#
    private val mateInTwo = "3r2k1/5ppp/8/8/8/8/4RPPP/4R1K1 w - - 0 1" // Re8+ Rxe8 Rxe8#
    private val kiwipete = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"

    @Test
    fun finds_mate_in_one_at_levels_4_and_5() {
        for (level in listOf(ChessAiLevel.STRONG, ChessAiLevel.EXPERT)) {
            val result = ChessSearch(Random(1)).search(ChessRules.fromFen(mateInOne), level)
            assertEquals(ChessMove(sq("a1"), sq("a8")), result.move, level.name)
            assertTrue(result.score >= ChessSearch.MATE - 2, "${level.name} score ${result.score}")
        }
    }

    @Test
    fun finds_mate_in_two_at_levels_4_and_5() {
        for (level in listOf(ChessAiLevel.STRONG, ChessAiLevel.EXPERT)) {
            val rules = ChessRules.fromFen(mateInTwo)
            val first = ChessSearch(Random(2)).search(rules, level)
            val move = assertNotNull(first.move)
            assertEquals(sq("e8"), move.to, "${level.name} played $move")
            assertTrue(first.score >= ChessSearch.MATE - 4, "${level.name} score ${first.score}")
            rules.doMove(move)
            rules.doMove(rules.legalMoves().single())
            val second = ChessSearch(Random(3)).search(rules, level)
            rules.doMove(assertNotNull(second.move))
            assertTrue(rules.isCheckmate, "${level.name} mates on the third ply")
        }
    }

    @Test
    fun never_plays_an_illegal_move_from_random_positions() {
        val walk = Random(11)
        val levels = listOf(ChessAiLevel.NOVICE, ChessAiLevel.CASUAL, ChessAiLevel.CLUB)
        repeat(24) { game ->
            val rules = ChessRules.standard()
            repeat(walk.nextInt(4, 40)) {
                val legal = rules.legalMoves()
                if (legal.isEmpty() || rules.outcome() != null) return@repeat
                rules.playUnchecked(legal[walk.nextInt(legal.size)])
            }
            if (rules.outcome() != null) return@repeat
            val level = levels[game % levels.size]
            val result = ChessSearch(Random(game)).search(rules, level)
            val move = assertNotNull(result.move, rules.fen())
            assertTrue(move in rules.legalMoves(), "${level.name} played illegal $move in ${rules.fen()}")
        }
    }

    @Test
    fun strong_levels_play_only_legal_moves_in_a_sharp_position() {
        for (level in listOf(ChessAiLevel.STRONG, ChessAiLevel.EXPERT)) {
            val rules = ChessRules.fromFen(kiwipete)
            val move = assertNotNull(ChessSearch(Random(4)).search(rules, level).move)
            assertTrue(rules.isLegal(move), "${level.name} $move")
        }
    }

    @Test
    fun each_level_stays_within_its_max_think_time() {
        for (level in ChessAiLevel.entries) {
            val rules = ChessRules.fromFen(kiwipete)
            val start = TimeSource.Monotonic.markNow()
            val result = ChessSearch(Random(5)).search(rules, level)
            val elapsed = start.elapsedNow().inWholeMilliseconds
            assertNotNull(result.move)
            // The clock is read every 2048 nodes, so allow one check interval of slack.
            assertTrue(
                elapsed <= level.maxThinkMillis + SLACK_MILLIS,
                "${level.name} took $elapsed ms (max ${level.maxThinkMillis}), depth ${result.depth}, nodes ${result.nodes}",
            )
        }
    }

    @Test
    fun cancellation_stops_the_search_within_fifty_milliseconds() = runTest(timeout = 30.seconds) {
        val search = ChessSearch(Random(6))
        val rules = ChessRules.fromFen(kiwipete)
        var finished: ChessSearchResult? = null
        val job = launch(Dispatchers.Default) {
            val self = coroutineContext[Job]
            finished = search.search(rules, ChessAiLevel.EXPERT, isActive = { self?.isActive != false })
        }
        withContext(Dispatchers.Default) { delay(200) }
        val start = TimeSource.Monotonic.markNow()
        job.cancelAndJoin()
        val elapsed = start.elapsedNow().inWholeMilliseconds
        assertTrue(elapsed < 50, "cancellation took $elapsed ms")
        assertTrue(finished?.stopped != false, "the search reports that it was stopped")
    }

    @Test
    fun level_one_noise_is_seeded_and_deterministic() {
        val rules = ChessRules.standard()
        val a = ChessSearch(Random(42)).search(rules, ChessAiLevel.NOVICE).move
        val b = ChessSearch(Random(42)).search(rules, ChessAiLevel.NOVICE).move
        assertEquals(a, b)
        val distinct = (0 until 24).mapNotNull { seed -> ChessSearch(Random(seed)).search(rules, ChessAiLevel.NOVICE).move }.toSet()
        assertTrue(distinct.size >= 3, "noise and top-4 choice vary the reply: $distinct")
    }

    @Test
    fun hint_search_without_noise_finds_the_obvious_capture() {
        // A free queen on d5 for the e4 pawn.
        val rules = ChessRules.fromFen("rnb1kbnr/pppp1ppp/8/3q4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 3")
        val hint = ChessSearch(Random(7)).search(rules, ChessAiLevel.Hint, withNoise = false)
        assertEquals(ChessMove(sq("e4"), sq("d5")), hint.move)
    }

    @Test
    fun search_leaves_the_callers_position_untouched() {
        val rules = ChessRules.fromFen(kiwipete)
        val before = rules.fen()
        ChessSearch(Random(8)).search(rules, ChessAiLevel.CLUB)
        assertEquals(before, rules.fen())
    }

    @Test
    fun evaluation_is_zero_at_the_start_and_symmetric() {
        assertEquals(0, ChessEvaluation.evaluate(ChessRules.standard()))
        val white = ChessEvaluation.evaluate(ChessRules.fromFen("4k3/8/8/8/3P4/8/8/4K3 w - - 0 1"))
        val mirrored = ChessEvaluation.evaluate(ChessRules.fromFen("4k3/8/8/3p4/8/8/8/4K3 b - - 0 1"))
        assertEquals(white, mirrored)
        assertTrue(white > 0)
    }

    private companion object {
        const val SLACK_MILLIS = 60L
    }
}
