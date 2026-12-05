package ge.yet.game.poker.component.game.store

import com.arkivanov.mvikotlin.core.rx.observer
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import ge.yet.game.poker.FakePokerAi
import ge.yet.game.poker.FakePokerRepository
import ge.yet.game.poker.RecordingPokerAudio
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.component.game.PokerVisualEvent
import ge.yet.game.poker.component.game.store.PokerStore.Intent
import ge.yet.game.poker.component.game.store.PokerStore.Label
import ge.yet.game.poker.component.game.store.PokerStore.Note
import ge.yet.game.poker.component.game.store.PokerStore.PokerDraft
import ge.yet.game.poker.component.game.store.PokerStoreFactory.Companion.AUTO_NEXT_HAND_MILLIS
import ge.yet.game.poker.component.game.store.PokerStoreFactory.Companion.STREET_PAUSE_MILLIS
import ge.yet.game.poker.component.game.store.PokerStoreFactory.Companion.WIN_PAUSE_MILLIS
import ge.yet.game.poker.component.game.store.PokerStoreFactory.Companion.dealMillis
import ge.yet.game.poker.createPokerStore
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.engine.RaisePreset
import ge.yet.game.poker.engine.deal
import ge.yet.game.poker.savedRecord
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
class PokerStoreTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** Heads-up, you on the button (the small blind): you act first. */
    private fun headsUp(holes: Map<Int, String> = emptyMap(), board: String = "", stacks: List<Int> = listOf(2000, 2000)) =
        savedRecord(deal(stacks, button = 0, holes = holes, board = board))

    private fun PokerStore.collectLabels(): MutableList<Label> {
        val labels = mutableListOf<Label>()
        labels(observer { labels += it })
        return labels
    }

    // ---- launch and new tables ----

    @Test
    fun aFreshLaunchShowsTheSheetOverEmptySeatsAndDealsNothing() = runTest(dispatcher) {
        val repository = FakePokerRepository()
        val ai = FakePokerAi()
        val store = createPokerStore(repository = repository, ai = ai)
        advanceUntilIdle()
        val state = store.state
        assertFalse(state.loading)
        assertTrue(state.sheetOpen)
        assertTrue(state.preview)
        assertNull(state.hand)
        assertEquals(6, state.table!!.seats.size)
        assertFalse(state.interactive)
        assertEquals(0, ai.calls)
        assertTrue(repository.saved.isEmpty())
        // The seats under the sheet follow the draft.
        store.accept(Intent.EditDraft(PokerDraft(seats = 3, level = PokerAiLevel.SHARP)))
        assertEquals(3, store.state.table!!.seats.size)
        assertTrue(repository.saved.isEmpty())
        store.dispose()
    }

    @Test
    fun sitDownDealsTheFirstHandAndSavesIt() = runTest(dispatcher) {
        val repository = FakePokerRepository()
        val audio = RecordingPokerAudio()
        val store = createPokerStore(repository = repository, audio = audio, ai = FakePokerAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.EditDraft(PokerDraft(seats = 3, level = PokerAiLevel.SHARP)))
        store.accept(Intent.NewTable)
        runCurrent()
        var state = store.state
        assertFalse(state.sheetOpen)
        assertFalse(state.preview)
        assertEquals(PokerAiLevel.SHARP, state.setup!!.level)
        assertEquals(1, state.hand!!.number)
        assertTrue(state.dealing)
        assertFalse(state.interactive)
        val dealt = assertIs<PokerVisualEvent.Dealt>(state.event)
        assertEquals(3, dealt.seats.size)
        assertEquals(state.record, repository.saved.last())
        assertEquals(2_000, state.record!!.bestStack)
        // The cards fly out one by one: a flick each.
        advanceTimeBy(dealMillis(6) + 1)
        state = store.state
        assertFalse(state.dealing)
        assertEquals(6, audio.events.count { it == "deal" })
        store.dispose()
    }

    @Test
    fun aCorruptSaveIsNotedOverTheSheet() = runTest(dispatcher) {
        val store = createPokerStore(repository = FakePokerRepository(corrupt = true))
        advanceUntilIdle()
        assertTrue(store.state.corruptSave)
        assertTrue(store.state.sheetOpen)
        store.accept(Intent.DismissNote)
        assertFalse(store.state.corruptSave)
        store.dispose()
    }

    // ---- your turn ----

    @Test
    fun yourCallLetsTheAiActAfterItsThinkTimeThenTheFlopComes() = runTest(dispatcher) {
        val repository = FakePokerRepository(headsUp())
        val audio = RecordingPokerAudio()
        val ai = FakePokerAi()
        val store = createPokerStore(repository = repository, ai = ai, audio = audio, clock = testScheduler.timeSource)
        advanceUntilIdle()
        assertTrue(store.state.interactive)
        assertEquals(Note.YourTurn(10), store.state.note)
        assertTrue(store.state.canCall)
        assertEquals(10, store.state.callAmount)
        assertEquals(true, audio.toAct.last())

        store.accept(Intent.Call)
        runCurrent()
        assertEquals("call 10", audio.events.last())
        val acted = assertIs<PokerVisualEvent.Acted>(store.state.event)
        assertEquals(ActionKind.CALL, acted.kind)
        assertEquals(store.state.record, repository.saved.last())
        assertEquals(false, audio.toAct.last())
        // The big blind thinks for a time in the level's range and acts no sooner.
        val thinking = assertNotNull(store.state.thinking)
        assertEquals(1, thinking.seat)
        assertTrue(thinking.thinkMillis in PokerAiLevel.LOOSE.thinkMinMillis..PokerAiLevel.LOOSE.thinkMaxMillis)
        assertEquals(Note.Thinking(1), store.state.note)
        assertEquals(listOf(true), audio.thinking)
        advanceTimeBy(thinking.thinkMillis - 1)
        assertEquals(1, ai.calls)
        assertEquals(ActionKind.CALL, (store.state.hand!!.history.last() as HandEvent.Action).kind)
        advanceTimeBy(2)
        assertNull(store.state.thinking)
        assertEquals("check", audio.events.last())
        assertEquals(HandPhase.STREET_END, store.state.hand!!.phase)
        assertTrue(store.state.streetPause)
        // The flop after the street pause.
        advanceTimeBy(STREET_PAUSE_MILLIS)
        val flop = assertIs<PokerVisualEvent.StreetDealt>(store.state.event)
        assertEquals(Street.FLOP, flop.street)
        assertEquals(3, flop.cards.size)
        advanceUntilIdle()
        assertEquals(3, audio.events.count { it == "flip" })
        // Heads-up the big blind acts first after the flop; then it is you.
        assertEquals(listOf(1, 1), ai.seats)
        assertTrue(store.state.interactive)
        assertEquals(Street.FLOP, store.state.hand!!.street)
        store.dispose()
    }

    @Test
    fun theRaisePanelSnapsPresetsAndRefusesATypedValueBelowTheMinimum() = runTest(dispatcher) {
        val audio = RecordingPokerAudio()
        val store = createPokerStore(repository = FakePokerRepository(headsUp()), audio = audio, ai = FakePokerAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.SetRaise(100)) // no panel yet: nothing
        assertNull(store.state.raisePanel)
        store.accept(Intent.OpenRaise)
        assertEquals(40, store.state.raisePanel!!.value)
        assertEquals(40, store.state.raiseSteps.first())
        assertEquals(2000, store.state.raiseSteps.last())
        // Pot 30 + your call 10: a pot raise is to 20 + 40 = 60.
        store.accept(Intent.SetRaisePreset(RaisePreset.POT))
        assertEquals(60, store.state.raisePanel!!.value)
        store.accept(Intent.SetRaisePreset(RaisePreset.ALL_IN))
        assertEquals(2000, store.state.raisePanel!!.value)
        store.accept(Intent.SetRaise(97))
        assertEquals(100, store.state.raisePanel!!.value)
        // A typed value below the minimum is refused: the value shakes, nothing is played.
        store.accept(Intent.SetRaise(25, snap = false))
        store.accept(Intent.ConfirmRaise)
        val refused = assertIs<PokerVisualEvent.RaiseRefused>(store.state.event)
        assertEquals(25, refused.value)
        assertEquals(40, refused.minRaiseTo)
        assertEquals("invalid_raise", audio.events.last())
        assertNotNull(store.state.raisePanel)
        assertEquals(2, store.state.hand!!.history.size) // the blinds only
        store.accept(Intent.SetRaise(120, snap = false))
        store.accept(Intent.ConfirmRaise)
        runCurrent()
        assertNull(store.state.raisePanel)
        val acted = assertIs<PokerVisualEvent.Acted>(store.state.event)
        assertEquals(ActionKind.RAISE, acted.kind)
        assertEquals(120, acted.betTo)
        assertEquals("raise 110", audio.events.last { it.startsWith("raise") })
        store.dispose()
    }

    @Test
    fun cancelClosesThePanelAndTheActionsCloseItToo() = runTest(dispatcher) {
        val store = createPokerStore(repository = FakePokerRepository(headsUp()), ai = FakePokerAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.OpenRaise)
        store.accept(Intent.CancelRaise)
        assertNull(store.state.raisePanel)
        store.accept(Intent.OpenRaise)
        store.accept(Intent.Call)
        runCurrent()
        assertNull(store.state.raisePanel)
        // Not your turn: no panel, no action.
        store.accept(Intent.OpenRaise)
        store.accept(Intent.Fold)
        assertNull(store.state.raisePanel)
        assertEquals(3, store.state.hand!!.history.size)
        store.dispose()
    }

    // ---- the end of a hand ----

    @Test
    fun aShowdownHoldsUntilATapThenNextHandWaitsForYou() = runTest(dispatcher) {
        val audio = RecordingPokerAudio()
        val store = createPokerStore(
            repository = FakePokerRepository(headsUp(holes = mapOf(0 to "As Ad", 1 to "7c 2d"), board = "Kh 9s 4c 3d Jh")),
            audio = audio,
        )
        // Call, then check every street; your check closes the river.
        while (true) {
            advanceUntilIdle()
            if (!store.state.interactive) break
            if (store.state.hand!!.street == Street.RIVER) {
                store.accept(Intent.Check)
                break
            }
            store.accept(if (store.state.canCheck) Intent.Check else Intent.Call)
        }
        advanceTimeBy(STREET_PAUSE_MILLIS + 1)
        assertTrue(store.state.hand!!.isComplete)
        assertTrue(store.state.settling)
        assertFalse(store.state.nextHandShown)
        advanceTimeBy(WIN_PAUSE_MILLIS)
        val won = assertIs<PokerVisualEvent.HandWon>(store.state.event)
        assertTrue(won.showdown)
        assertEquals(listOf(40, 0), won.winnings)
        assertEquals(5, won.winningCards.size)
        assertEquals(PokerVisualEvent.Tier.S, won.tier)
        assertEquals("pot_you", audio.events.last())
        assertTrue(store.state.showdownHold)
        assertEquals(Note.Won(listOf(0), 40, store.state.hand!!.result!!.values[0]), store.state.note)
        store.accept(Intent.SkipShowdown)
        assertFalse(store.state.showdownHold)
        assertTrue(store.state.nextHandShown)
        // You are in the hand: Next hand waits for your tap.
        advanceTimeBy(AUTO_NEXT_HAND_MILLIS * 3)
        assertEquals(1, store.state.hand!!.number)
        store.accept(Intent.NextHand)
        runCurrent()
        assertEquals(2, store.state.hand!!.number)
        assertTrue(store.state.dealing)
        assertEquals(2020, store.state.hand!!.player(0).stack + store.state.hand!!.player(0).committed)
        store.dispose()
    }

    @Test
    fun afterYouFoldTheNextHandComesByItself() = runTest(dispatcher) {
        val audio = RecordingPokerAudio()
        // Three seats, the button is you and acts first.
        val store = createPokerStore(repository = FakePokerRepository(savedRecord(deal(List(3) { 2000 }, button = 0))), audio = audio)
        advanceUntilIdle()
        assertTrue(store.state.interactive)
        store.accept(Intent.Fold)
        advanceTimeBy(60_000)
        assertTrue("pot_ai" in audio.events)
        assertEquals(2, store.state.table!!.handsPlayed)
        store.dispose()
    }

    // ---- the end of a table ----

    @Test
    fun goingBustEndsTheTable() = runTest(dispatcher) {
        val repository = FakePokerRepository(
            headsUp(holes = mapOf(0 to "7c 2d", 1 to "As Ad"), board = "Kh 9s 4c 3d Jh", stacks = listOf(1000, 3000)),
            bestStack = 2500,
        )
        val audio = RecordingPokerAudio()
        val store = createPokerStore(repository = repository, audio = audio)
        val labels = store.collectLabels()
        advanceUntilIdle()
        store.accept(Intent.OpenRaise)
        store.accept(Intent.SetRaisePreset(RaisePreset.ALL_IN))
        store.accept(Intent.ConfirmRaise)
        runCurrent()
        assertEquals("all_in", audio.events.last())
        advanceUntilIdle()
        assertEquals(listOf<Label>(Label.TableEnded(5, TableEnd.BUST)), labels)
        val state = store.state
        assertEquals(TableEnd.BUST, state.record!!.end)
        assertEquals(TableEnd.BUST, repository.record!!.end)
        assertTrue(state.tableOver)
        assertFalse(state.nextHandShown)
        assertIs<PokerVisualEvent.Bust>(state.event)
        assertTrue("bust" in audio.events)
        assertEquals(2500, repository.bestStack)
        assertTrue(repository.levelsBeaten.isEmpty())
        store.dispose()
    }

    @Test
    fun winningEveryChipWinsTheTableAndBeatsTheLevel() = runTest(dispatcher) {
        val repository = FakePokerRepository(
            headsUp(holes = mapOf(0 to "As Ad", 1 to "7c 2d"), board = "Kh 9s 4c 3d Jh", stacks = listOf(3000, 1000)),
        )
        val audio = RecordingPokerAudio()
        val store = createPokerStore(repository = repository, audio = audio)
        val labels = store.collectLabels()
        advanceUntilIdle()
        store.accept(Intent.OpenRaise)
        store.accept(Intent.SetRaisePreset(RaisePreset.ALL_IN))
        store.accept(Intent.ConfirmRaise)
        advanceUntilIdle()
        assertEquals(listOf<Label>(Label.TableEnded(5, TableEnd.WON)), labels)
        assertEquals(TableEnd.WON, store.state.record!!.end)
        assertEquals(4000, store.state.record!!.bestStack)
        assertEquals(4000, repository.bestStack)
        assertEquals(setOf(1), repository.levelsBeaten)
        assertIs<PokerVisualEvent.TableWon>(store.state.event)
        assertTrue("table_won" in audio.events)
        store.dispose()
    }

    @Test
    fun anAllInShowdownIsTheLargeWin() = runTest(dispatcher) {
        // Both all-in, but the AI keeps chips behind: the table goes on.
        val store = createPokerStore(
            repository = FakePokerRepository(headsUp(holes = mapOf(0 to "As Ad", 1 to "7c 2d"), board = "Kh 9s 4c 3d Jh", stacks = listOf(1000, 3000))),
        )
        advanceUntilIdle()
        store.accept(Intent.OpenRaise)
        store.accept(Intent.SetRaisePreset(RaisePreset.ALL_IN))
        store.accept(Intent.ConfirmRaise)
        var won: PokerVisualEvent.HandWon? = null
        repeat(100) {
            advanceTimeBy(100)
            won = won ?: store.state.event as? PokerVisualEvent.HandWon
        }
        assertEquals(PokerVisualEvent.Tier.L, won!!.tier)
        assertEquals(2000, store.state.table!!.seats[0].stack)
        assertNull(store.state.record!!.end)
        store.dispose()
    }

    @Test
    fun leavingAsksFirstThenEndsTheTable() = runTest(dispatcher) {
        val repository = FakePokerRepository(headsUp())
        val store = createPokerStore(repository = repository, ai = FakePokerAi().apply { suspendForever = true })
        val labels = store.collectLabels()
        advanceUntilIdle()
        store.accept(Intent.AskLeave)
        assertTrue(store.state.leaveDialogOpen)
        assertFalse(store.state.interactive)
        store.accept(Intent.DismissLeave)
        assertFalse(store.state.leaveDialogOpen)
        assertTrue(store.state.interactive)
        store.accept(Intent.AskLeave)
        store.accept(Intent.ConfirmLeave)
        advanceUntilIdle()
        assertEquals(listOf<Label>(Label.TableEnded(5, TableEnd.LEFT)), labels)
        assertEquals(TableEnd.LEFT, repository.record!!.end)
        // A free new table with the same setup.
        store.accept(Intent.FreeNewTable)
        runCurrent()
        assertNull(store.state.record!!.end)
        assertEquals(6, store.state.record!!.tableId)
        assertEquals(2, store.state.setup!!.seats)
        assertEquals(1, store.state.hand!!.number)
        store.dispose()
    }

    // ---- the AI and the session ----

    @Test
    fun hidingStopsTheAiAndShowingStartsItAgain() = runTest(dispatcher) {
        val visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE)
        val ai = FakePokerAi().apply { suspendForever = true }
        val audio = RecordingPokerAudio()
        // The AI is on the button: it acts first.
        val repository = FakePokerRepository(savedRecord(deal(listOf(2000, 2000), button = 1)))
        val store = createPokerStore(repository = repository, ai = ai, audio = audio, visibility = visibility)
        advanceUntilIdle()
        assertEquals(1, ai.calls)
        assertEquals(1, store.state.thinking!!.seat)
        visibility.set(MiniAppVisibility.BACKGROUND)
        advanceUntilIdle()
        assertFalse(store.state.active)
        assertNull(store.state.thinking)
        visibility.set(MiniAppVisibility.ACTIVE)
        advanceUntilIdle()
        assertEquals(2, ai.calls)
        assertNotNull(store.state.thinking)
        store.dispose()
    }

    @Test
    fun aFailedSearchFallsBackToASafeAction() = runTest(dispatcher) {
        val ai = FakePokerAi(script = { error("search failed") })
        val store = createPokerStore(repository = FakePokerRepository(savedRecord(deal(listOf(2000, 2000), button = 1))), ai = ai)
        advanceUntilIdle()
        // The small blind calls 10 (the fallback) and it is your option.
        assertTrue(store.state.interactive)
        assertTrue(store.state.canCheck)
        store.dispose()
    }

    @Test
    fun anIllegalAiChoiceIsReplaced() = runTest(dispatcher) {
        val ai = FakePokerAi(script = { PokerAction.Check }) // a check facing a bet is illegal
        val store = createPokerStore(repository = FakePokerRepository(savedRecord(deal(listOf(2000, 2000), button = 1))), ai = ai)
        advanceUntilIdle()
        assertTrue(store.state.interactive)
        assertEquals(ActionKind.CALL, (store.state.hand!!.history.last() as HandEvent.Action).kind)
        store.dispose()
    }

    @Test
    fun aPlayedEventIsNotPlayedAgain() = runTest(dispatcher) {
        val store = createPokerStore(repository = FakePokerRepository(headsUp()), ai = FakePokerAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.Call)
        runCurrent()
        val event = assertNotNull(store.state.pendingEvent)
        store.accept(Intent.EventPlayed(event.id))
        assertNull(store.state.pendingEvent)
        assertEquals(event, store.state.event)
        store.dispose()
    }

    @Test
    fun yourLiveHandTogglesAndTheOptionsAreSaved() = runTest(dispatcher) {
        val repository = FakePokerRepository(headsUp(holes = mapOf(0 to "7s 7d")), tutorialSeen = false)
        val store = createPokerStore(repository = repository, ai = FakePokerAi().apply { suspendForever = true })
        advanceUntilIdle()
        assertEquals("PAIR", store.state.liveHand!!.category.name)
        store.accept(Intent.ToggleLiveHand)
        assertTrue(store.state.liveHandShown)
        store.accept(Intent.ToggleLiveHand)
        assertFalse(store.state.liveHandShown)
        store.accept(Intent.SetFourColour(true))
        store.accept(Intent.CompleteTutorial)
        advanceUntilIdle()
        assertTrue(store.state.fourColour)
        assertTrue(repository.fourColour)
        assertTrue(repository.tutorialSeen)
        store.dispose()
    }

    @Test
    fun theTensionRisesWithThePotAndIsQuantized() = runTest(dispatcher) {
        val audio = RecordingPokerAudio()
        val store = createPokerStore(repository = FakePokerRepository(headsUp()), audio = audio, ai = FakePokerAi().apply { suspendForever = true })
        advanceUntilIdle()
        val first = audio.tensions.last()
        store.accept(Intent.OpenRaise)
        store.accept(Intent.SetRaisePreset(RaisePreset.ALL_IN))
        store.accept(Intent.ConfirmRaise)
        runCurrent()
        assertTrue(audio.tensions.last() > first)
        audio.tensions.forEach { assertEquals(it, kotlin.math.round(it * 20) / 20, 0.0001f) }
        store.dispose()
    }
}
