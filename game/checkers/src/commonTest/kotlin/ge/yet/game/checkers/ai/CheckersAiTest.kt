package ge.yet.game.checkers.ai

import ge.yet.game.checkers.domain.rules.CheckersRules
import ge.yet.game.checkers.engine.draughts.Engine
import kotlinx.coroutines.Dispatchers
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

class CheckersAiTest {
    @Test
    fun the_five_levels_map_to_the_engine_levels_and_the_briefs_think_times() {
        assertEquals(
            listOf(Engine.Level.BEGINNER, Engine.Level.NOVICE, Engine.Level.INTERMEDIATE, Engine.Level.ADVANCED, Engine.Level.STRONG),
            CheckersAiLevel.entries.map { it.engineLevel },
        )
        assertEquals(listOf(150L, 300L, 600L, 900L, 2_500L), CheckersAiLevel.entries.map { it.maxThinkMillis })
        assertEquals(listOf(true, true, true, false, false), CheckersAiLevel.entries.map { it.offersHint })
    }

    @Test
    fun every_level_plays_a_legal_move_within_its_max_think_time() = runTest(timeout = 60.seconds) {
        val runner = DefaultCheckersAiRunner()
        val walk = Random(5)
        for (level in CheckersAiLevel.entries) {
            val rules = CheckersRules.standard()
            repeat(walk.nextInt(4, 16)) {
                val legal = rules.legalMoves()
                if (legal.isEmpty() || rules.outcome() != null) return@repeat
                rules.doMove(legal[walk.nextInt(legal.size)])
            }
            if (rules.outcome() != null) continue
            val start = TimeSource.Monotonic.markNow()
            val move = withContext(Dispatchers.Default) { runner.think(rules, level, hint = false) }
            val elapsed = start.elapsedNow().inWholeMilliseconds
            assertNotNull(move, level.name)
            assertTrue(rules.isLegal(move), "${level.name} played $move")
            // The engine reads its clock every 1024 nodes; allow that slack.
            assertTrue(elapsed <= level.maxThinkMillis + SLACK_MILLIS, "${level.name} took $elapsed ms")
        }
    }

    @Test
    fun cancelling_the_caller_stops_the_search_within_fifty_milliseconds() = runTest(timeout = 30.seconds) {
        val runner = DefaultCheckersAiRunner()
        val job = launch(Dispatchers.Default) { runner.think(CheckersRules.standard(), CheckersAiLevel.EXPERT, hint = false) }
        withContext(Dispatchers.Default) { delay(200) }
        val start = TimeSource.Monotonic.markNow()
        job.cancelAndJoin()
        val elapsed = start.elapsedNow().inWholeMilliseconds
        assertTrue(elapsed < 50, "cancellation took $elapsed ms")
    }

    @Test
    fun the_hint_takes_a_forced_capture() = runTest {
        val rules = CheckersRules.fromFen("w:d4,a1:c5")
        val move = withContext(Dispatchers.Default) { DefaultCheckersAiRunner().think(rules, CheckersAiLevel.Hint, hint = true) }
        assertEquals("d4:b6", move?.notation)
    }

    private companion object {
        const val SLACK_MILLIS = 60L
    }
}
