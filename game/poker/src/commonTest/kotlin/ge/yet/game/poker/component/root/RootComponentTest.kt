package ge.yet.game.poker.component.root

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.compose.MiniAppFrameMode
import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import ge.yet.game.poker.FakePokerAi
import ge.yet.game.poker.FakePokerRepository
import ge.yet.game.poker.RecordingPokerAudio
import ge.yet.game.poker.component.game.DefaultPokerComponentFactory
import ge.yet.game.poker.component.game.store.PokerClock
import ge.yet.game.poker.component.game.store.PokerStore.Intent
import ge.yet.game.poker.component.game.store.PokerStoreFactory
import ge.yet.game.poker.component.result.DefaultPokerResultComponentFactory
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.engine.RaisePreset
import ge.yet.game.poker.engine.deal
import ge.yet.game.poker.savedRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
import kotlin.time.TimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class RootComponentTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun root(lifecycle: MiniAppLifecycleHarness, repository: FakePokerRepository, ai: FakePokerAi = FakePokerAi()) = DefaultRootComponent(
        componentContext = lifecycle.componentContext,
        gameFactory = DefaultPokerComponentFactory(
            PokerStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = repository,
                visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
                ai = ai,
                audio = RecordingPokerAudio(),
                seeds = { 3 },
                clock = PokerClock { TimeSource.Monotonic },
            ),
        ),
        resultFactory = DefaultPokerResultComponentFactory(),
    )

    /** Heads-up, you to act with 7-2 and 1 000 chips against aces and 3 000. */
    private fun bustTable() = savedRecord(
        deal(listOf(1000, 3000), button = 0, holes = mapOf(0 to "7c 2d", 1 to "As Ad"), board = "Kh 9s 4c 3d Jh"),
        bestBefore = 2600,
    )

    private fun RootComponent.game() = (stack.value.items.first().instance as RootComponent.Child.Game).component

    private fun RootComponent.allIn() {
        game().accept(Intent.OpenRaise)
        game().accept(Intent.SetRaisePreset(RaisePreset.ALL_IN))
        game().accept(Intent.ConfirmRaise)
    }

    @Test
    fun aBustOpensTheResultContentOnlyAndChangeTableOpensTheSheet() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakePokerRepository(bustTable()))
        lifecycle.resume()
        advanceUntilIdle()
        assertEquals(MiniAppFrameMode.Standard, root.frameMode.value)
        root.allIn()
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance)
        assertEquals(MiniAppFrameMode.ContentOnly, root.frameMode.value)
        val snapshot = result.component.snapshot
        assertEquals(TableEnd.BUST, snapshot.kind)
        assertEquals(0, snapshot.finalStack)
        assertEquals(1, snapshot.hands)
        assertEquals(2, snapshot.seats)
        assertEquals(1, snapshot.level)
        assertEquals(2000, snapshot.bestStack)
        assertFalse(snapshot.newBest)
        assertFalse(root.handleBack()) // Back on the result leaves the MiniApp
        result.component.onChangeTable()
        result.component.onChangeTable() // a double tap does nothing more
        advanceUntilIdle()
        assertIs<RootComponent.Child.Game>(root.stack.value.active.instance)
        assertEquals(MiniAppFrameMode.Standard, root.frameMode.value)
        assertTrue(root.game().model.value.sheetOpen)
        // The sheet over a finished table cannot be dismissed: Back goes to the host.
        assertFalse(root.handleBack())
        lifecycle.destroy()
    }

    @Test
    fun aFinishedSavedTableReopensOnItsResultWithoutTheSheet() = runTest(dispatcher) {
        val repository = FakePokerRepository(bustTable())
        val first = MiniAppLifecycleHarness()
        val played = root(first, repository)
        first.resume()
        advanceUntilIdle()
        played.allIn()
        advanceUntilIdle()
        assertIs<RootComponent.Child.Result>(played.stack.value.active.instance)
        first.destroy()

        // Leave and come back: the saved table is over.
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, repository)
        lifecycle.resume()
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance)
        assertEquals(TableEnd.BUST, result.component.snapshot.kind)
        assertFalse(root.game().model.value.sheetOpen, "no new-table sheet under the result panel")
        assertFalse(root.handleBack(), "Back on the reopened result goes to the host")
        // Free new table: the same setup, dealt at once.
        result.component.onNewTable()
        runCurrent()
        assertIs<RootComponent.Child.Game>(root.stack.value.active.instance)
        val state = root.game().model.value
        assertFalse(state.sheetOpen)
        assertNull(state.record!!.end)
        assertEquals(1, state.hand!!.number)
        assertEquals(listOf(2000, 2000), state.hand!!.players.map { it.stack + it.committed })
        lifecycle.destroy()
    }

    @Test
    fun aTableWonAboveYourBestRunsTheNewBest() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val table = savedRecord(
            deal(listOf(3000, 1000), button = 0, holes = mapOf(0 to "As Ad", 1 to "7c 2d"), board = "Kh 9s 4c 3d Jh"),
            bestBefore = 2600,
        )
        val root = root(lifecycle, FakePokerRepository(table))
        lifecycle.resume()
        advanceUntilIdle()
        root.allIn()
        advanceUntilIdle()
        val snapshot = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component.snapshot
        assertEquals(TableEnd.WON, snapshot.kind)
        assertEquals(4000, snapshot.finalStack)
        assertEquals(4000, snapshot.bestStack)
        assertEquals(2600, snapshot.previousBest)
        assertTrue(snapshot.newBest)
        lifecycle.destroy()
    }

    @Test
    fun leavingOpensTheResultForTheSession() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakePokerRepository(bustTable()), FakePokerAi().apply { suspendForever = true })
        lifecycle.resume()
        advanceUntilIdle()
        root.game().accept(Intent.AskLeave)
        // Back closes the dialog first.
        assertTrue(root.handleBack())
        assertFalse(root.game().model.value.leaveDialogOpen)
        root.game().accept(Intent.AskLeave)
        root.game().accept(Intent.ConfirmLeave)
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance)
        assertEquals(TableEnd.LEFT, result.component.snapshot.kind)
        assertEquals(990, result.component.snapshot.finalStack)
        lifecycle.destroy()
    }

    @Test
    fun backClosesTheRaisePanelThenTheSheetThenHandsOverToTheHost() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakePokerRepository(bustTable()), FakePokerAi().apply { suspendForever = true })
        lifecycle.resume()
        advanceUntilIdle()
        root.game().accept(Intent.OpenRaise)
        assertNotNull(root.game().model.value.raisePanel)
        assertTrue(root.handleBack())
        assertNull(root.game().model.value.raisePanel)
        root.game().accept(Intent.OpenNewTable)
        assertTrue(root.handleBack())
        assertFalse(root.game().model.value.sheetOpen)
        assertFalse(root.handleBack())
        lifecycle.destroy()
    }
}
