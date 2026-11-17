package ge.yet.game.checkers.data

import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.miniapp.testkit.MutableMiniAppStorage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CheckersPersistenceTest {
    private val record = CheckersRecord(
        gameId = 9,
        setup = CheckersSetup(mode = CheckersMode.AI, level = CheckersAiLevel.STRONG, humanColor = CheckersColor.BLACK),
        moves = listOf("c3-d4", "f6-e5", "d4:f6"),
        hintsUsed = 1,
    )

    @Test
    fun a_game_round_trips_with_every_field() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = CheckersPersistence(storage)
        persistence.saveGame(record)
        persistence.saveLastLevel(CheckersAiLevel.CLUB)
        persistence.saveLevelsBeaten(setOf(2))
        persistence.markTutorialSeen()
        val restored = persistence.load()
        assertEquals(record, restored.record)
        assertFalse(restored.corrupt)
        assertEquals(CheckersAiLevel.CLUB, restored.lastLevel)
        assertEquals(setOf(2), restored.levelsBeaten)
        assertTrue(restored.tutorialSeen)
        assertEquals("russian", storage.readSnapshot(SNAPSHOT_KEY, CheckersSnapshotSpec)?.ruleSet)
    }

    @Test
    fun illegal_moves_an_unknown_rule_set_or_a_bad_fen_are_corrupt() = runTest {
        val storage = MutableMiniAppStorage(mapOf(SNAPSHOT_KEY to CheckersSnapshotV1.from(record).copy(moves = listOf("c3-d5")), TUTORIAL_SEEN_KEY to true))
        val restored = CheckersPersistence(storage).load()
        assertNull(restored.record)
        assertTrue(restored.corrupt)
        assertTrue(restored.tutorialSeen)
        assertTrue(CheckersSchemas.toDomain(CheckersSnapshotV1.from(record).copy(ruleSet = "brazilian")).isFailure)
        assertTrue(CheckersSchemas.toDomain(CheckersSnapshotV1.from(record).copy(startFen = "w:b1:h8")).isFailure)
        assertTrue(CheckersSchemas.toDomain(CheckersSnapshotV1.from(record).copy(aiLevel = 0)).isFailure)
    }

    @Test
    fun empty_storage_is_a_first_launch() = runTest {
        val restored = CheckersPersistence(MutableMiniAppStorage()).load()
        assertNull(restored.record)
        assertFalse(restored.corrupt)
        assertFalse(restored.tutorialSeen)
    }
}
