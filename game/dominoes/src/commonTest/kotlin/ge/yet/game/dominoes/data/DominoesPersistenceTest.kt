package ge.yet.game.dominoes.data

import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.ai.DominoesSelfPlay
import ge.yet.game.dominoes.domain.model.DominoesMatch
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.DominoesSetup
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.miniapp.testkit.MutableMiniAppStorage
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DominoesPersistenceTest {
    private fun record(match: DominoesMatch, level: DominoesAiLevel = DominoesAiLevel.STRONG) =
        DominoesRecord(matchId = 7, setup = DominoesSetup(match.playerCount - 1, level), seed = 21, match = match)

    /** A 3-player match from seed 21 played [moves] moves by Club AIs (draws and passes included). */
    private fun midRound(moves: Int, players: Int = 3): DominoesMatch {
        var match = DominoesRules.newMatch(players, 21)
        val random = Random(2)
        repeat(moves) {
            if (match.round.isOver) return match
            match = DominoesRules.apply(match, DominoesSelfPlay.move(match.round, DominoesAiLevel.CLUB, random))
        }
        return match
    }

    @Test
    fun aMidRoundMatchRoundTripsWithHandsBoneyardLineVoidsAndRng() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = DominoesPersistence(storage)
        // Find a position with a draw and a known void, so every field is exercised.
        val match = (6..40).map { midRound(it) }.first { !it.round.isOver && it.round.voids.any(Set<Int>::isNotEmpty) }
        val saved = record(match)
        persistence.saveMatch(saved)
        persistence.saveLevelsBeaten(setOf(4, 1))
        persistence.markTutorialSeen()
        val restored = persistence.load()
        assertEquals(saved, restored.record)
        assertFalse(restored.corrupt)
        assertEquals(setOf(1, 4), restored.levelsBeaten)
        assertTrue(restored.tutorialSeen)
        // The same table: the same next move and the same later deals.
        val round = restored.record!!.round
        assertEquals(match.round.line.placements, round.line.placements)
        assertEquals(match.round.voids, round.voids)
        assertEquals(DominoesRules.legalPlays(match.round), DominoesRules.legalPlays(round))
    }

    @Test
    fun aResumedMatchDealsTheSameLaterRounds() = runTest {
        val persistence = DominoesPersistence(MutableMiniAppStorage())
        val match = midRound(200, players = 2)
        assertTrue(match.round.isOver)
        persistence.saveMatch(record(match))
        val restored = persistence.load().record!!.match
        assertEquals(match, restored)
        assertEquals(DominoesRules.nextRound(match), DominoesRules.nextRound(restored))
    }

    @Test
    fun theRequiredLeadOfRoundOneIsKept() = runTest {
        val persistence = DominoesPersistence(MutableMiniAppStorage())
        val fresh = DominoesRules.newMatch(4, 5)
        persistence.saveMatch(record(fresh))
        val round = persistence.load().record!!.round
        assertEquals(fresh.round.requiredLead, round.requiredLead)
        assertEquals(1, DominoesRules.legalPlays(round).size)
    }

    @Test
    fun finishedRoundsAndMatchesKeepTheirResults() = runTest {
        val persistence = DominoesPersistence(MutableMiniAppStorage())
        val finished = DominoesSelfPlay.playMatch(31, List(3) { DominoesAiLevel.CASUAL })
        assertNotNull(finished.result)
        persistence.saveMatch(record(finished))
        val restored = persistence.load().record!!.match
        assertEquals(finished, restored)
        assertEquals(finished.round.result, restored.round.result)
    }

    @Test
    fun emptyStorageIsAFirstLaunch() = runTest {
        val restored = DominoesPersistence(MutableMiniAppStorage()).load()
        assertNull(restored.record)
        assertFalse(restored.corrupt)
        assertEquals(emptySet(), restored.levelsBeaten)
        assertFalse(restored.tutorialSeen)
    }

    @Test
    fun aCorruptSnapshotIsReportedAndOtherValuesSurvive() = runTest {
        val good = DominoesSnapshotV1.from(record(midRound(12)))
        val duplicate = good.copy(boneyard = good.boneyard.dropLast(1) + good.hands[0].first())
        val storage = MutableMiniAppStorage(mapOf(SNAPSHOT_KEY to duplicate, TUTORIAL_SEEN_KEY to true, LEVELS_BEATEN_KEY to "2"))
        val restored = DominoesPersistence(storage).load()
        assertNull(restored.record)
        assertTrue(restored.corrupt)
        assertTrue(restored.tutorialSeen)
        assertEquals(setOf(2), restored.levelsBeaten)

        assertTrue(DominoesSchemas.toDomain(good).isSuccess)
        assertTrue(DominoesSchemas.toDomain(good.copy(version = 2)).isFailure)
        assertTrue(DominoesSchemas.toDomain(good.copy(level = 9)).isFailure)
        assertTrue(DominoesSchemas.toDomain(good.copy(opponents = 0)).isFailure)
        assertTrue(DominoesSchemas.toDomain(good.copy(boneyard = good.boneyard.drop(1))).isFailure) // 27 tiles
        assertTrue(DominoesSchemas.toDomain(good.copy(toAct = 3)).isFailure)
        assertTrue(DominoesSchemas.toDomain(good.copy(hands = good.hands.mapIndexed { i, h -> if (i == 0) h + 77 else h })).isFailure)
        // A tile on the right end that does not match it.
        val rightEnd = record(midRound(12)).round.line.rightEnd!!
        val bad = good.boneyard.first { it / 10 != rightEnd && it % 10 != rightEnd }
        val mismatched = good.copy(boneyard = good.boneyard - bad, line = good.line + PlacementV1(bad, seat = 0, end = 1))
        assertTrue(DominoesSchemas.toDomain(mismatched).isFailure)
        // A match winner while the round still goes on.
        assertTrue(DominoesSchemas.toDomain(good.copy(scores = listOf(120, 0, 0))).isFailure)
    }

    @Test
    fun levelsBeatenAreASortedCommaList() {
        assertEquals("1,3,5", DominoesPersistence.encodeLevels(setOf(5, 1, 3, 9)))
        assertEquals(setOf(2, 4), DominoesPersistence.decodeLevels(" 2,x,4,,7"))
    }

    @Test
    fun theSnapshotUsesTileCodes() {
        val snapshot = DominoesSnapshotV1.from(record(DominoesRules.newMatch(2, 3)))
        assertEquals(28, snapshot.hands.flatten().size + snapshot.boneyard.size)
        assertTrue((snapshot.hands.flatten() + snapshot.boneyard).all { it / 10 <= it % 10 && it % 10 <= 6 })
        val start = DominoesRules.newMatch(2, 3)
        val led = DominoesRules.apply(start, DominoesRules.legalPlays(start.round).first())
        assertEquals(-1, DominoesSnapshotV1.from(record(led)).line.single().end) // the lead has no end
    }
}
