package ge.yet.game.chess.data

import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.miniapp.testkit.MutableMiniAppStorage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChessPersistenceTest {
    private val record = ChessRecord(
        gameId = 7,
        setup = ChessSetup(mode = ChessMode.AI, level = ChessAiLevel.CLUB, humanColor = ChessColor.BLACK),
        sans = listOf("e4", "c5", "Nf3", "d6"),
        hintsUsed = 2,
    )

    @Test
    fun a_game_round_trips_with_every_field() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = ChessPersistence(storage)
        persistence.saveGame(record)
        persistence.saveLastLevel(ChessAiLevel.STRONG)
        persistence.saveLevelsBeaten(setOf(3, 1))
        persistence.markTutorialSeen()
        val restored = persistence.load()
        assertEquals(record, restored.record)
        assertFalse(restored.corrupt)
        assertEquals(ChessAiLevel.STRONG, restored.lastLevel)
        assertEquals(setOf(1, 3), restored.levelsBeaten)
        assertTrue(restored.tutorialSeen)
        assertEquals(ChessSnapshotV1.from(record), storage.readSnapshot(SNAPSHOT_KEY, ChessSnapshotSpec))
    }

    @Test
    fun a_resigned_game_keeps_its_resignation() = runTest {
        val persistence = ChessPersistence(MutableMiniAppStorage())
        val resigned = record.copy(resignedBy = ChessColor.BLACK)
        persistence.saveGame(resigned)
        assertEquals(resigned, persistence.load().record)
    }

    @Test
    fun empty_storage_is_a_first_launch() = runTest {
        val restored = ChessPersistence(MutableMiniAppStorage()).load()
        assertNull(restored.record)
        assertFalse(restored.corrupt)
        assertNull(restored.lastLevel)
        assertEquals(emptySet(), restored.levelsBeaten)
        assertFalse(restored.tutorialSeen)
    }

    @Test
    fun an_illegal_move_list_or_bad_fen_is_corrupt_and_other_values_survive() = runTest {
        val badMove = ChessSnapshotV1.from(record).copy(sans = listOf("e4", "e4"))
        val storage = MutableMiniAppStorage(mapOf(SNAPSHOT_KEY to badMove, TUTORIAL_SEEN_KEY to true, LEVELS_BEATEN_KEY to "2"))
        val restored = ChessPersistence(storage).load()
        assertNull(restored.record)
        assertTrue(restored.corrupt)
        assertTrue(restored.tutorialSeen)
        assertEquals(setOf(2), restored.levelsBeaten)

        val badFen = ChessSnapshotV1.from(record).copy(startFen = "not a fen")
        assertTrue(ChessSchemas.toDomain(badFen).isFailure)
        val badLevel = ChessSnapshotV1.from(record).copy(aiLevel = 9)
        assertTrue(ChessSchemas.toDomain(badLevel).isFailure)
        val badVersion = ChessSnapshotV1.from(record).copy(version = 2)
        assertTrue(ChessSchemas.toDomain(badVersion).isFailure)
    }

    @Test
    fun a_custom_start_position_is_kept() = runTest {
        val persistence = ChessPersistence(MutableMiniAppStorage())
        val promo = ChessRecord(gameId = 1, setup = ChessSetup(mode = ChessMode.TWO_PLAYERS), startFen = "8/P6k/8/8/8/8/8/K7 w - - 0 1", sans = listOf("a8=Q"))
        persistence.saveGame(promo)
        val restored = persistence.load().record!!
        assertEquals(promo, restored)
        assertEquals("Q7/7k/8/8/8/8/8/K7 b - - 0 1", ChessRules.fromSan(restored.startFen, restored.sans).fen())
    }

    @Test
    fun levels_beaten_encoding_ignores_garbage() {
        assertEquals("1,3,5", ChessPersistence.encodeLevels(setOf(5, 1, 3, 9)))
        assertEquals(setOf(2, 4), ChessPersistence.decodeLevels("2, x,4,,7"))
    }
}
