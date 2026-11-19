package ge.yet.game.dominoes.component.game.store

import com.arkivanov.mvikotlin.core.rx.observer
import ge.yet.game.dominoes.FakeDominoesAi
import ge.yet.game.dominoes.FakeDominoesRepository
import ge.yet.game.dominoes.RecordingDominoesAudio
import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.dominoes.component.game.store.DominoesStore.DominoesDraft
import ge.yet.game.dominoes.component.game.store.DominoesStore.Intent
import ge.yet.game.dominoes.component.game.store.DominoesStore.Label
import ge.yet.game.dominoes.component.game.store.DominoesStore.Note
import ge.yet.game.dominoes.component.game.store.DominoesStore.PrimaryAction
import ge.yet.game.dominoes.component.game.store.DominoesStoreFactory.Companion.AI_DRAW_MILLIS
import ge.yet.game.dominoes.component.game.store.DominoesStoreFactory.Companion.AI_MIN_THINK_MILLIS
import ge.yet.game.dominoes.component.game.store.DominoesStoreFactory.Companion.PASS_MILLIS
import ge.yet.game.dominoes.createDominoesStore
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.LineEnd.LEFT
import ge.yet.game.dominoes.domain.model.LineEnd.RIGHT
import ge.yet.game.dominoes.domain.model.RoundEndKind
import ge.yet.game.dominoes.lineOf
import ge.yet.game.dominoes.savedRecord
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DominoesStoreTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** The player to act on 6|3 (ends 3 and 6) with 3|1 (left only), 6|2 (right only) and 4|5 (no end). */
    private val playerToAct = testRound(
        hands = listOf(listOf(t(3, 1), t(6, 2), t(4, 5)), listOf(t(0, 0), t(5, 5), t(6, 6))),
        line = lineOf(t(6, 3) to RIGHT),
    )

    @Test
    fun aFreshLaunchDealsATableUnderTheSheetAndPlaysNothing() = runTest(dispatcher) {
        val repository = FakeDominoesRepository()
        val ai = FakeDominoesAi()
        val store = createDominoesStore(repository = repository, ai = ai)
        advanceUntilIdle()
        val state = store.state
        assertFalse(state.loading)
        assertTrue(state.sheetOpen)
        assertTrue(state.preview)
        assertFalse(state.interactive)
        assertEquals(listOf(7, 7), state.round!!.handCounts())
        assertEquals(0, ai.calls)
        assertTrue(repository.saved.isEmpty())
        store.dispose()
    }

    @Test
    fun dealStartsTheMatchWithTheDraftAndSavesIt() = runTest(dispatcher) {
        val repository = FakeDominoesRepository()
        val store = createDominoesStore(repository = repository, clock = testScheduler.timeSource)
        advanceUntilIdle()
        store.accept(Intent.EditDraft(DominoesDraft(opponents = 3, level = DominoesAiLevel.CLUB)))
        store.accept(Intent.NewMatch)
        runCurrent()
        val state = store.state
        assertFalse(state.sheetOpen)
        assertFalse(state.preview)
        assertEquals(4, state.round!!.playerCount)
        assertEquals(List(4) { 5 }, state.round!!.handCounts())
        assertEquals(DominoesAiLevel.CLUB, state.record!!.setup.level)
        assertEquals(state.record, repository.saved.first())
        store.dispose()
    }

    @Test
    fun aTapSelectsATileAndRingsItsLegalEnds() = runTest(dispatcher) {
        val audio = RecordingDominoesAudio()
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(playerToAct)), audio = audio)
        advanceUntilIdle()
        assertTrue(store.state.interactive)
        assertEquals(Note.YourTurn, store.state.note)
        store.accept(Intent.SelectTile(t(3, 1)))
        assertEquals(t(3, 1), store.state.selected)
        assertEquals(listOf(LEFT), store.state.legalEnds)
        assertEquals("select", audio.events.last())
        // Another tile moves the selection.
        store.accept(Intent.SelectTile(t(6, 2)))
        assertEquals(listOf(RIGHT), store.state.legalEnds)
        store.dispose()
    }

    @Test
    fun aSecondTapOnTheSelectedTilePlaysItWhenOnlyOneEndIsLegal() = runTest(dispatcher) {
        val repository = FakeDominoesRepository(savedRecord(playerToAct))
        val ai = FakeDominoesAi().apply { suspendForever = true }
        val store = createDominoesStore(repository = repository, ai = ai)
        advanceUntilIdle()
        store.accept(Intent.SelectTile(t(3, 1)))
        store.accept(Intent.SelectTile(t(3, 1)))
        runCurrent()
        val round = store.state.round!!
        assertEquals("[1|3] [3|6]", round.line.toString())
        assertEquals(1, round.toAct)
        assertNull(store.state.selected)
        val event = assertIs<DominoesVisualEvent.Played>(store.state.event)
        assertEquals(LEFT, event.placement.end)
        assertEquals(round, repository.record!!.round) // saved after the play
        store.dispose()
    }

    @Test
    fun withTwoLegalEndsASecondTapDropsTheSelectionAndAnEndTapPlays() = runTest(dispatcher) {
        val round = testRound(hands = listOf(listOf(t(3, 5), t(1, 1)), listOf(t(0, 0), t(2, 2))), line = lineOf(t(3, 3) to RIGHT))
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(round)), ai = FakeDominoesAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.SelectTile(t(3, 5)))
        assertEquals(listOf(LEFT, RIGHT), store.state.legalEnds)
        store.accept(Intent.SelectTile(t(3, 5)))
        assertNull(store.state.selected)
        assertEquals(1, store.state.round!!.line.size)
        store.accept(Intent.SelectTile(t(3, 5)))
        store.accept(Intent.PlayOn(RIGHT))
        assertEquals("[3|3] [3|5]", store.state.round!!.line.toString())
        store.dispose()
    }

    @Test
    fun aPlayOnAWrongEndIsRefused() = runTest(dispatcher) {
        val audio = RecordingDominoesAudio()
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(playerToAct)), audio = audio)
        advanceUntilIdle()
        store.accept(Intent.SelectTile(t(3, 1)))
        store.accept(Intent.PlayOn(RIGHT))
        val refused = assertIs<DominoesVisualEvent.Refused>(store.state.event)
        assertEquals(t(3, 1), refused.tile)
        assertEquals(RIGHT, refused.end)
        assertNull(store.state.selected)
        assertEquals("illegal", audio.events.last())
        assertEquals(1, store.state.round!!.line.size)
        // A drop on a wrong end, and a tap on a tile that fits no end, are refused too.
        store.accept(Intent.Drop(t(6, 2), LEFT))
        assertEquals(LEFT, assertIs<DominoesVisualEvent.Refused>(store.state.event).end)
        store.accept(Intent.SelectTile(t(4, 5)))
        val noEnd = assertIs<DominoesVisualEvent.Refused>(store.state.event)
        assertNull(noEnd.end)
        assertEquals(t(4, 5), noEnd.tile)
        assertEquals(3, store.state.round!!.hands[0].size)
        store.dispose()
    }

    @Test
    fun aDropOnALegalEndPlays() = runTest(dispatcher) {
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(playerToAct)), ai = FakeDominoesAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.Drop(t(6, 2), RIGHT))
        assertEquals("[3|6] [6|2]", store.state.round!!.line.toString())
        store.dispose()
    }

    @Test
    fun whenThePlayerCannotPlayDrawIsPrimaryAndEachDrawTakesOneTile() = runTest(dispatcher) {
        val boneyard = listOf(t(0, 1), t(6, 4), t(2, 3))
        val round = testRound(
            hands = listOf(listOf(t(4, 5), t(1, 1)), listOf(t(0, 0), t(2, 2))),
            line = lineOf(t(6, 6) to RIGHT),
            boneyard = boneyard,
        )
        val repository = FakeDominoesRepository(savedRecord(round))
        val audio = RecordingDominoesAudio()
        val store = createDominoesStore(repository = repository, audio = audio, ai = FakeDominoesAi().apply { suspendForever = true })
        advanceUntilIdle()
        assertEquals(PrimaryAction.DRAW, store.state.primaryAction)
        assertEquals(Note.NoMatchDraw, store.state.note)
        assertFalse(store.state.canPass)
        store.accept(Intent.Pass)
        assertEquals(2, store.state.round!!.hands[0].size) // Pass is refused while tiles remain

        store.accept(Intent.Draw)
        runCurrent()
        assertEquals(listOf(t(4, 5), t(1, 1), t(0, 1)), store.state.round!!.hands[0])
        assertEquals(DominoesVisualEvent.Drew(store.state.event!!.id, 0, t(0, 1)), store.state.event)
        assertEquals(PrimaryAction.DRAW, store.state.primaryAction)
        assertEquals(store.state.round, repository.record!!.round) // saved after the draw

        store.accept(Intent.Draw)
        assertEquals(t(6, 4), store.state.round!!.hands[0].last())
        assertEquals(PrimaryAction.NONE, store.state.primaryAction)
        assertEquals(listOf(DominoesMove.Play(t(6, 4), LEFT), DominoesMove.Play(t(6, 4), RIGHT)), store.state.legalPlays)
        store.accept(Intent.Draw)
        assertEquals(4, store.state.round!!.hands[0].size) // no draw once playable
        assertEquals(listOf("draw", "draw"), audio.events.filter { it == "draw" })
        store.dispose()
    }

    @Test
    fun withAnEmptyBoneyardPassIsPrimaryAndShowsOnTheSeatFor900Ms() = runTest(dispatcher) {
        val round = testRound(
            hands = listOf(listOf(t(4, 5)), listOf(t(6, 0), t(1, 2))),
            line = lineOf(t(6, 6) to RIGHT),
            boneyard = emptyList(),
        )
        val repository = FakeDominoesRepository(savedRecord(round))
        val ai = FakeDominoesAi()
        val store = createDominoesStore(repository = repository, ai = ai, clock = testScheduler.timeSource)
        advanceUntilIdle()
        assertEquals(PrimaryAction.PASS, store.state.primaryAction)
        assertEquals(Note.NoMatchPass, store.state.note)
        store.accept(Intent.Pass)
        runCurrent()
        assertEquals(0, store.state.passSeat)
        assertEquals(Note.Passes(0), store.state.note)
        assertEquals(1, store.state.round!!.toAct)
        assertEquals(setOf(6), store.state.round!!.voids[0])
        assertEquals(store.state.round, repository.record!!.round) // saved after the pass
        // The AI waits for the pass note, then thinks at least 500 ms.
        advanceTimeBy(PASS_MILLIS - 1)
        assertEquals(0, store.state.passSeat)
        assertEquals(0, ai.calls)
        advanceTimeBy(2)
        assertNull(store.state.passSeat)
        assertEquals(1, store.state.thinking?.seat)
        advanceTimeBy(AI_MIN_THINK_MILLIS - 10)
        assertEquals(1, store.state.round!!.line.size)
        advanceTimeBy(20)
        assertEquals(2, store.state.round!!.line.size)
        store.dispose()
    }

    @Test
    fun anAiPlaysNoSoonerThan500MsAndShowsThinkingWithItsStartTime() = runTest(dispatcher) {
        val round = playerToAct.copy(toAct = 1)
        val audio = RecordingDominoesAudio()
        val ai = FakeDominoesAi()
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(round, level = DominoesAiLevel.STRONG)), ai = ai, audio = audio, clock = testScheduler.timeSource)
        runCurrent()
        val thinking = assertNotNull(store.state.thinking)
        assertEquals(1, thinking.seat)
        assertEquals(AI_MIN_THINK_MILLIS, thinking.minimumMillis)
        assertEquals(DominoesAiLevel.STRONG.maxThinkMillis, thinking.maxMillis)
        assertEquals(Note.Thinking(1), store.state.note)
        assertFalse(store.state.interactive)
        assertEquals(listOf(true), audio.thinking)
        advanceTimeBy(AI_MIN_THINK_MILLIS - 1)
        assertEquals(1, ai.calls)
        assertEquals(1, store.state.round!!.line.size)
        assertEquals(AI_MIN_THINK_MILLIS - 1, thinking.startedAt.elapsedNow().inWholeMilliseconds)
        advanceTimeBy(2)
        assertEquals(2, store.state.round!!.line.size)
        assertNull(store.state.thinking)
        assertEquals(listOf(true, false), audio.thinking)
        assertTrue(store.state.interactive)
        store.dispose()
    }

    @Test
    fun anAiDrawsOneByOne180MsApart() = runTest(dispatcher) {
        val round = testRound(
            hands = listOf(listOf(t(1, 2), t(0, 3)), listOf(t(4, 5), t(1, 1))),
            line = lineOf(t(6, 6) to RIGHT),
            boneyard = listOf(t(0, 1), t(2, 3), t(6, 4), t(5, 5)),
            toAct = 1,
        )
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(round)), clock = testScheduler.timeSource)
        val events = mutableListOf<DominoesVisualEvent>()
        store.states(observer { state -> state.event?.let { if (events.lastOrNull() != it) events += it } })
        runCurrent()
        val handCounts = mutableListOf<Int>()
        repeat(2) {
            advanceTimeBy(AI_DRAW_MILLIS)
            runCurrent()
            handCounts += store.state.round!!.hands[1].size
        }
        advanceTimeBy(AI_DRAW_MILLIS)
        runCurrent()
        val draws = events.filterIsInstance<DominoesVisualEvent.Drew>()
        assertEquals(3, draws.size)
        assertTrue(draws.all { it.tile == null && it.seat == 1 }) // AI draws stay face down
        assertEquals(listOf(3, 4), handCounts)
        assertIs<DominoesVisualEvent.Played>(events.last())
        // 3 draws at 540 ms, past the 500 ms minimum: the AI plays 6|4 right after.
        assertTrue(store.state.round!!.line.contains(t(6, 4)))
        store.dispose()
    }

    @Test
    fun theStoreStartsTheMusicAndReportsTheTensionOfEachNewTable() = runTest(dispatcher) {
        val audio = RecordingDominoesAudio()
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(playerToAct)), audio = audio, ai = FakeDominoesAi().apply { suspendForever = true })
        advanceUntilIdle()
        assertEquals("start", audio.events.first())
        assertEquals(1, audio.tensions.size)
        store.accept(Intent.SelectTile(t(3, 1))) // a selection is not a new table
        assertEquals(1, audio.tensions.size)
        store.accept(Intent.PlayOn(LEFT))
        assertEquals(2, audio.tensions.size)
        assertEquals("play", audio.events.last())
        store.dispose()
    }

    @Test
    fun aPlayedEventIsNotPlayedAgainByARecreatedScreen() = runTest(dispatcher) {
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(playerToAct)), ai = FakeDominoesAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.Drop(t(6, 2), RIGHT))
        val event = assertNotNull(store.state.pendingEvent)
        store.accept(Intent.EventPlayed(event.id))
        assertNull(store.state.pendingEvent) // a recreated screen reads the settled table
        assertEquals(event, store.state.event)
        store.accept(Intent.EventPlayed(event.id - 1))
        assertNull(store.state.pendingEvent) // an old id never brings it back
        store.dispose()
    }

    @Test
    fun hidingCancelsTheAiAndShowingStartsItAgain() = runTest(dispatcher) {
        val visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE)
        val audio = RecordingDominoesAudio()
        val ai = FakeDominoesAi().apply { suspendForever = true }
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(playerToAct.copy(toAct = 1))), ai = ai, audio = audio, visibility = visibility)
        runCurrent()
        assertNotNull(store.state.thinking)
        visibility.set(MiniAppVisibility.BACKGROUND)
        runCurrent()
        assertNull(store.state.thinking)
        assertFalse(store.state.active)
        assertEquals(listOf(true, false), audio.thinking)
        visibility.set(MiniAppVisibility.ACTIVE)
        runCurrent()
        assertNotNull(store.state.thinking)
        assertEquals(2, ai.calls)
        // Shown again: the full music first, then the new think.
        assertEquals(listOf(true, false, false, true), audio.thinking)
        store.dispose()
    }

    @Test
    fun aDominoPlaysItsSequenceThenTheRoundResult() = runTest(dispatcher) {
        val round = testRound(
            hands = listOf(listOf(t(3, 1)), listOf(t(6, 6), t(0, 2)), listOf(t(5, 4))),
            line = lineOf(t(6, 3) to RIGHT),
        )
        val repository = FakeDominoesRepository(savedRecord(round, scores = listOf(10, 20, 30)))
        val audio = RecordingDominoesAudio()
        val store = createDominoesStore(repository = repository, audio = audio)
        val labels = mutableListOf<Label>()
        store.labels(observer<Label> { labels += it })
        advanceUntilIdle()
        val events = mutableListOf<DominoesVisualEvent>()
        store.states(observer { state -> state.event?.let { if (events.lastOrNull() != it) events += it } })
        store.accept(Intent.Drop(t(3, 1), LEFT))
        runCurrent()
        assertTrue(store.state.roundEnding)
        assertTrue(labels.isEmpty())
        advanceUntilIdle()
        assertEquals(
            listOf(DominoesVisualEvent.Played::class, DominoesVisualEvent.Domino::class, DominoesVisualEvent.RoundPoints::class),
            events.map { it::class },
        )
        assertEquals(23, (events.last() as DominoesVisualEvent.RoundPoints).points)
        assertEquals<List<Label>>(listOf(Label.RoundEnded(5, 2)), labels)
        assertFalse(store.state.roundEnding)
        assertEquals(listOf(33, 20, 30), repository.record!!.match.scores)
        assertEquals(listOf("play", "domino", "points_you"), audio.events.filter { it in setOf("play", "domino", "points_you") })

        store.accept(Intent.NextRound)
        runCurrent()
        val next = store.state.round!!
        assertEquals(3, next.number)
        assertEquals(0, next.leader) // the winner leads
        assertEquals(List(3) { 5 }, next.handCounts())
        assertEquals(next, repository.record!!.round)
        store.dispose()
    }

    @Test
    fun aBlockShowsBlockedAndATieScoresNothing() = runTest(dispatcher) {
        // After 6|5 nobody can play 6 or 5: seats hold 1|3 (4), 2|2 (4) and 0|4 (4): a three-way tie.
        val round = testRound(
            hands = listOf(listOf(t(6, 5), t(1, 3)), listOf(t(2, 2)), listOf(t(0, 4))),
            line = lineOf(t(6, 6) to RIGHT),
            boneyard = emptyList(),
        )
        val audio = RecordingDominoesAudio()
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(round)), audio = audio)
        val labels = mutableListOf<Label>()
        store.labels(observer<Label> { labels += it })
        advanceUntilIdle()
        store.accept(Intent.Drop(t(6, 5), RIGHT))
        advanceUntilIdle()
        val result = store.state.round!!.result!!
        assertEquals(RoundEndKind.BLOCK, result.kind)
        assertNull(result.winner)
        assertEquals(DominoesVisualEvent.Blocked(store.state.event!!.id, null, 0), store.state.event)
        assertTrue("block" in audio.events)
        assertFalse(audio.events.any { it.startsWith("points") })
        assertEquals<List<Label>>(listOf(Label.RoundEnded(5, 2)), labels)
        store.accept(Intent.NextRound)
        assertEquals(1, store.state.round!!.leader) // after a tied block, the leader's next seat
        store.dispose()
    }

    @Test
    fun winningTheMatchBeatsTheLevelOnce() = runTest(dispatcher) {
        val round = testRound(hands = listOf(listOf(t(3, 1)), listOf(t(6, 6))), line = lineOf(t(6, 3) to RIGHT))
        val repository = FakeDominoesRepository(savedRecord(round, scores = listOf(90, 60), level = DominoesAiLevel.CLUB))
        val audio = RecordingDominoesAudio()
        val store = createDominoesStore(repository = repository, audio = audio)
        val labels = mutableListOf<Label>()
        store.labels(observer<Label> { labels += it })
        advanceUntilIdle()
        store.accept(Intent.Drop(t(3, 1), LEFT))
        advanceUntilIdle()
        assertEquals(0, store.state.match!!.result!!.winner)
        assertIs<DominoesVisualEvent.MatchWon>(store.state.event)
        assertEquals<List<Label>>(listOf(Label.MatchEnded(5)), labels)
        assertEquals(3, store.state.newBestLevel)
        assertEquals(setOf(3), repository.levelsBeaten)
        assertTrue(audio.events.containsAll(listOf("match_win", "new_best")))
        store.accept(Intent.NextRound)
        assertTrue(store.state.round!!.isOver) // no next round after the match
        store.dispose()
    }

    @Test
    fun aResumedMatchKeepsItsTableAndAResumedAiTurnStartsTheAiAgain() = runTest(dispatcher) {
        val record = savedRecord(playerToAct.copy(toAct = 1), scores = listOf(12, 40))
        val ai = FakeDominoesAi()
        val store = createDominoesStore(repository = FakeDominoesRepository(record), ai = ai)
        runCurrent()
        assertEquals(record, store.state.record)
        assertFalse(store.state.sheetOpen)
        assertNotNull(store.state.thinking)
        advanceTimeBy(AI_MIN_THINK_MILLIS + 1)
        assertEquals(1, ai.calls)
        assertEquals(2, store.state.round!!.line.size)
        store.dispose()
    }

    @Test
    fun aResumedFinishedRoundGoesStraightToItsResult() = runTest(dispatcher) {
        val round = testRound(hands = listOf(listOf(t(3, 1)), listOf(t(6, 6))), line = lineOf(t(6, 3) to RIGHT))
        val finished = DominoesRules.apply(savedRecord(round).match, DominoesMove.Play(t(3, 1), LEFT))
        val store = createDominoesStore(repository = FakeDominoesRepository(savedRecord(round).copy(match = finished)))
        val labels = mutableListOf<Label>()
        store.labels(observer<Label> { labels += it })
        advanceUntilIdle()
        assertEquals<List<Label>>(listOf(Label.RoundEnded(5, 2)), labels)
        assertNull(store.state.pendingEvent) // no replay of the domino on a resume
        store.dispose()
    }
}
