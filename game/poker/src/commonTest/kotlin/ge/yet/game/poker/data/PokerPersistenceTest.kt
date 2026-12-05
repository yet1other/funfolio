package ge.yet.game.poker.data

import ge.yet.game.miniapp.testkit.MutableMiniAppStorage
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.engine.PokerRules
import ge.yet.game.poker.engine.act
import ge.yet.game.poker.engine.call
import ge.yet.game.poker.engine.checkDown
import ge.yet.game.poker.engine.deal
import ge.yet.game.poker.engine.raise
import ge.yet.game.poker.engine.settle
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PokerPersistenceTest {
    private fun record(table: PokerTable, level: PokerAiLevel = PokerAiLevel.STEADY, end: TableEnd? = null) = PokerRecord(
        tableId = 9,
        setup = PokerSetup(table.seatCount, level),
        seed = 41,
        table = table,
        bestStack = 2_480,
        bestBefore = 3_100,
        end = end,
    )

    /** One engine step: a deal, a street, or a random legal action (folds, checks, calls, min and all-in raises). */
    private fun step(table: PokerTable, random: Random): PokerTable {
        val hand = table.hand
        if (hand == null || hand.isComplete) return PokerRules.startHand(table)
        if (hand.phase == HandPhase.STREET_END) return PokerRules.advance(table)
        val options = requireNotNull(PokerRules.options(hand))
        val roll = random.nextInt(10)
        val action = when {
            roll == 0 && options.toCall > 0 -> PokerAction.Fold
            roll <= 2 && options.canRaise -> PokerAction.RaiseTo(if (random.nextInt(4) == 0) options.maxRaiseTo else options.minRaiseTo)
            options.canCheck -> PokerAction.Check
            else -> PokerAction.Call
        }
        return PokerRules.apply(table, action)
    }

    /** A table of [seats] from [seed] after [steps] steps, or where it ended. */
    private fun played(seats: Int, seed: Long, steps: Int): PokerTable {
        var table = PokerRules.newTable(seats, seed)
        val random = Random(seed)
        repeat(steps) {
            if (PokerRules.outcome(table) != null && table.hand != null) return table
            table = step(table, random)
        }
        return table
    }

    /** The first table of [seats] (seeds 1.., up to 150 steps each) that [wanted] accepts. */
    private fun find(seats: Int, wanted: (PokerTable) -> Boolean): PokerTable = (1L..60L).asSequence()
        .flatMap { seed -> (1..150).asSequence().map { steps -> played(seats, seed, steps) } }
        .first(wanted)

    private suspend fun roundTrip(record: PokerRecord): PokerRecord? {
        val persistence = PokerPersistence(MutableMiniAppStorage())
        persistence.saveTable(record)
        val restored = persistence.load()
        assertFalse(restored.corrupt, "corrupt: ${PokerSchemas.toDomain(PokerSnapshotV1.from(record)).exceptionOrNull()}")
        return restored.record
    }

    @Test
    fun tablesAtEveryKindOfPointRoundTripExactly() = runTest {
        var midHand = 0
        var between = 0
        var streetEnd = 0
        for (seed in 1L..120L) {
            val seats = 2 + (seed % 5).toInt()
            val table = played(seats, seed, steps = Random(seed * 7).nextInt(0, 90))
            val saved = record(table)
            assertEquals(saved, roundTrip(saved), "seed $seed")
            when (table.hand?.phase) {
                HandPhase.BETTING -> midHand++
                HandPhase.STREET_END -> streetEnd++
                HandPhase.COMPLETE -> between++
                null -> Unit
            }
        }
        assertTrue(midHand > 20 && between > 3, "mid $midHand, between $between, street end $streetEnd")
    }

    @Test
    fun aResumedTableDealsTheSameNextHands() = runTest {
        val table = find(4) { it.handsPlayed >= 3 && it.hand!!.isComplete && PokerRules.outcome(it) == null }
        val restored = roundTrip(record(table))!!.table
        val random = Random(5)
        val again = Random(5)
        var a = table
        var b = restored
        repeat(60) {
            if (PokerRules.outcome(a) != null) return@repeat
            a = step(a, random)
            b = step(b, again)
            assertEquals(a, b)
        }
    }

    @Test
    fun aTableBeforeItsFirstHandRoundTrips() = runTest {
        val fresh = record(PokerRules.newTable(6, 3), PokerAiLevel.SHARP)
        assertEquals(fresh, roundTrip(fresh))
        assertNull(PokerSnapshotV1.from(fresh).hand)
    }

    @Test
    fun finishedTablesKeepTheirEndAndTheLastHandsResult() = runTest {
        val bust = deal(listOf(1000, 3000), button = 0, holes = mapOf(0 to "7c 2d", 1 to "As Ad"), board = "Kh 9s 4c 3d Jh")
            .act(raise(1000), call).settle()
        assertEquals(TableEnd.BUST, PokerRules.outcome(bust))
        val busted = roundTrip(record(bust, end = TableEnd.BUST))!!
        assertEquals(TableEnd.BUST, busted.end)
        assertEquals(bust.hand!!.result, busted.table.hand!!.result)
        assertTrue(busted.table.hand!!.result!!.showdown)
        assertEquals(listOf(0, 4000), busted.table.seats.map { it.stack })

        // Left mid-hand: the hand is kept as it stood.
        val running = deal(listOf(2000, 2000, 2000), button = 2).act(call)
        val left = roundTrip(record(running, end = TableEnd.LEFT))!!
        assertEquals(TableEnd.LEFT, left.end)
        assertEquals(running, left.table)
    }

    @Test
    fun emptyStorageIsAFirstLaunch() = runTest {
        val restored = PokerPersistence(MutableMiniAppStorage()).load()
        assertNull(restored.record)
        assertFalse(restored.corrupt)
        assertEquals(0, restored.bestStack)
        assertEquals(emptySet(), restored.levelsBeaten)
        assertFalse(restored.tutorialSeen)
        assertFalse(restored.fourColour)
    }

    @Test
    fun theOtherValuesAreSaved() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = PokerPersistence(storage)
        persistence.saveBestStack(5_240)
        persistence.saveLevelsBeaten(setOf(3, 1))
        persistence.markTutorialSeen()
        persistence.saveFourColour(true)
        val restored = PokerPersistence(storage).load()
        assertEquals(5_240, restored.bestStack)
        assertEquals(setOf(1, 3), restored.levelsBeaten)
        assertTrue(restored.tutorialSeen)
        assertTrue(restored.fourColour)
    }

    @Test
    fun aCorruptSnapshotIsReportedAndOtherValuesSurvive() = runTest {
        val table = find(3) { it.handsPlayed >= 2 && it.hand!!.phase == HandPhase.BETTING && it.hand!!.board.isNotEmpty() }
        val good = PokerSnapshotV1.from(record(table))
        val hand = assertNotNull(good.hand)
        val storage = MutableMiniAppStorage(
            mapOf(SNAPSHOT_KEY to good.copy(stacks = good.stacks.mapIndexed { i, s -> if (i == 0) s + 1 else s }), TUTORIAL_SEEN_KEY to true, BEST_STACK_KEY to 4_000),
        )
        val restored = PokerPersistence(storage).load()
        assertNull(restored.record)
        assertTrue(restored.corrupt)
        assertTrue(restored.tutorialSeen)
        assertEquals(4_000, restored.bestStack)

        assertTrue(PokerSchemas.toDomain(good).isSuccess)
        val bad = listOf(
            "version" to good.copy(version = 2),
            "level" to good.copy(level = 4),
            "seats" to good.copy(seats = 7),
            "a lost chip" to good.copy(hand = hand.copy(startStacks = hand.startStacks.mapIndexed { i, s -> if (i == 0) s - 1 else s })),
            "a card twice" to good.copy(hand = hand.copy(deck = hand.deck.dropLast(1) + hand.deck.first())),
            "a swapped deck" to good.copy(hand = hand.copy(deck = hand.deck.drop(1) + hand.deck.first())),
            "an illegal raise" to good.copy(hand = hand.copy(steps = hand.steps + "r1")),
            "an unknown step" to good.copy(hand = hand.copy(steps = hand.steps + "x")),
            "a missing step" to good.copy(hand = hand.copy(steps = hand.steps.dropLast(1))),
            "a showdown on the flop" to good.copy(hand = hand.copy(steps = hand.steps.takeWhile { it != "d" } + "s")),
            "an extra check" to good.copy(hand = hand.copy(steps = hand.steps.dropLast(1) + "k" + hand.steps.last())),
            "the board" to good.copy(hand = hand.copy(board = hand.board.reversed())),
            "the ledger" to good.copy(hand = hand.copy(ledger = hand.ledger.map { it + 20 })),
            "the button" to good.copy(button = (good.button + 1) % good.seats),
            "the hand number" to good.copy(handsPlayed = good.handsPlayed + 1),
            "a won table" to good.copy(end = TableEnd.WON.name),
            "an unknown end" to good.copy(end = "LOST"),
            "fold stats" to good.copy(foldFolded = good.foldFaced.map { it + 1 }),
        )
        for ((what, payload) in bad) assertTrue(PokerSchemas.toDomain(payload).isFailure, what)
    }

    @Test
    fun aClosedStreetRoundTripsBeforeTheNextIsDealt() = runTest {
        val closed = deal(listOf(2000, 2000, 2000), button = 0).act(raise(60), call, call)
        assertEquals(HandPhase.STREET_END, closed.hand!!.phase)
        val saved = record(closed)
        assertEquals(saved, roundTrip(saved))
    }

    @Test
    fun theStepsReplayTheHand() {
        val table = deal(listOf(2000, 2000, 2000), button = 0).act(raise(60), call, call).checkDown()
        val steps = PokerSnapshotV1.from(record(table)).hand!!.steps
        // Raise, call, call preflop; then checked down to a showdown.
        assertEquals(listOf("r60", "c", "c", "d", "k", "k", "k", "d", "k", "k", "k", "d", "k", "k", "k", "s"), steps)
    }

    @Test
    fun levelsBeatenAreASortedCommaList() {
        assertEquals("1,2,3", PokerPersistence.encodeLevels(setOf(3, 1, 2, 9)))
        assertEquals(setOf(1, 3), PokerPersistence.decodeLevels(" 1,x,3,,5"))
    }
}
