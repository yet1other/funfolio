package ge.yet.game.backgammon.data

import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonSide.BLACK
import ge.yet.game.backgammon.domain.model.BackgammonSide.WHITE
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.backgammon.savedRecord
import ge.yet.game.backgammon.testBoard
import ge.yet.game.miniapp.testkit.MutableMiniAppStorage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackgammonPersistenceTest {
    /** Mid-turn: White hit with its 3 and has the 1 still to play; Black played the turn before. */
    private val midTurn: BackgammonRecord = run {
        val board = testBoard(white = mapOf(24 to 1, 6 to 14), black = mapOf(4 to 1, 13 to 14))
        val start = savedRecord(board = board, dice = BackgammonDice(3, 1), level = BackgammonAiLevel.CLUB, human = BLACK)
        val hit = BackgammonRules.legalMoves(start.game).first { it.from == 24 && it.die == 3 }
        start.copy(game = BackgammonRules.move(start.game, hit), gameId = 9)
    }

    @Test
    fun aMidTurnGameRoundTripsWithItsDiceMovesAndRng() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = BackgammonPersistence(storage)
        persistence.saveGame(midTurn)
        persistence.saveLastLevel(BackgammonAiLevel.EXPERT)
        persistence.saveLevelsBeaten(setOf(3, 1))
        persistence.markTutorialSeen()
        val restored = persistence.load()
        assertEquals(midTurn, restored.record)
        assertFalse(restored.corrupt)
        assertEquals(BackgammonAiLevel.EXPERT, restored.lastLevel)
        assertEquals(setOf(1, 3), restored.levelsBeaten)
        assertTrue(restored.tutorialSeen)
        val game = restored.record!!.game
        assertEquals(listOf(3), game.usedDice)
        assertEquals(listOf(1), game.remainingDice)
        assertTrue(game.turnMoves.single().hit)
        // Undo still reaches the turn's start after a resume.
        assertEquals(midTurn.game.turnStart, BackgammonRules.undo(game).board)
    }

    @Test
    fun aResumedGameRollsTheSameDice() = runTest {
        val persistence = BackgammonPersistence(MutableMiniAppStorage())
        val waiting = savedRecord(side = WHITE)
        persistence.saveGame(waiting)
        val restored = persistence.load().record!!
        assertEquals(BackgammonRules.roll(waiting.game).dice, BackgammonRules.roll(restored.game).dice)
    }

    @Test
    fun finishedAndResignedGamesKeepTheirResult() = runTest {
        val persistence = BackgammonPersistence(MutableMiniAppStorage())
        val last = savedRecord(board = testBoard(white = mapOf(1 to 1), black = mapOf(13 to 15)), dice = BackgammonDice(2, 1))
        val won = last.copy(game = BackgammonRules.move(last.game, BackgammonRules.legalMoves(last.game).first()))
        persistence.saveGame(won)
        assertEquals(won, persistence.load().record)
        val resigned = savedRecord(mode = BackgammonMode.TWO_PLAYERS).let { it.copy(game = BackgammonRules.resign(it.game, WHITE)) }
        persistence.saveGame(resigned)
        assertEquals(resigned, persistence.load().record)
    }

    @Test
    fun emptyStorageIsAFirstLaunch() = runTest {
        val restored = BackgammonPersistence(MutableMiniAppStorage()).load()
        assertNull(restored.record)
        assertFalse(restored.corrupt)
        assertNull(restored.lastLevel)
        assertEquals(emptySet(), restored.levelsBeaten)
        assertFalse(restored.tutorialSeen)
    }

    @Test
    fun aCorruptSnapshotIsReportedAndOtherValuesSurvive() = runTest {
        val good = BackgammonSnapshotV1.from(midTurn)
        val illegal = good.copy(turnMoves = listOf(CheckerMoveV1(from = 6, to = 3, die = 3, hit = false)), usedDice = listOf(3))
        val storage = MutableMiniAppStorage(mapOf(SNAPSHOT_KEY to illegal, TUTORIAL_SEEN_KEY to true, LEVELS_BEATEN_KEY to "2"))
        val restored = BackgammonPersistence(storage).load()
        assertNull(restored.record)
        assertTrue(restored.corrupt)
        assertTrue(restored.tutorialSeen)
        assertEquals(setOf(2), restored.levelsBeaten)

        assertTrue(BackgammonSchemas.toDomain(good).isSuccess)
        assertTrue(BackgammonSchemas.toDomain(good.copy(white = good.white.mapIndexed { i, c -> if (i == 6) c + 1 else c })).isFailure)
        assertTrue(BackgammonSchemas.toDomain(good.copy(usedDice = listOf(1))).isFailure)
        assertTrue(BackgammonSchemas.toDomain(good.copy(dice = listOf(7, 1))).isFailure)
        assertTrue(BackgammonSchemas.toDomain(good.copy(aiLevel = 9)).isFailure)
        assertTrue(BackgammonSchemas.toDomain(good.copy(version = 2)).isFailure)
        assertTrue(BackgammonSchemas.toDomain(good.copy(winner = 0, points = 1)).isFailure)
    }

    @Test
    fun levelsBeatenAreASortedCommaList() {
        assertEquals("1,3,5", BackgammonPersistence.encodeLevels(setOf(5, 1, 3, 9)))
        assertEquals(setOf(2, 4), BackgammonPersistence.decodeLevels(" 2,x,4,,7"))
    }
}
