package ge.yet.game.dominoes.component.root

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.dominoes.FakeDominoesAi
import ge.yet.game.dominoes.FakeDominoesRepository
import ge.yet.game.dominoes.RecordingDominoesAudio
import ge.yet.game.dominoes.component.game.DefaultDominoesComponentFactory
import ge.yet.game.dominoes.component.game.store.DominoesClock
import ge.yet.game.dominoes.component.game.store.DominoesStore.Intent
import ge.yet.game.dominoes.component.game.store.DominoesStoreFactory
import ge.yet.game.dominoes.component.result.DefaultDominoesMatchResultComponentFactory
import ge.yet.game.dominoes.component.result.DefaultDominoesRoundResultComponentFactory
import ge.yet.game.dominoes.domain.model.LineEnd.LEFT
import ge.yet.game.dominoes.domain.model.LineEnd.RIGHT
import ge.yet.game.dominoes.lineOf
import ge.yet.game.dominoes.savedRecord
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.compose.MiniAppFrameMode
import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.TimeSource
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RootComponentTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun root(lifecycle: MiniAppLifecycleHarness, repository: FakeDominoesRepository) = DefaultRootComponent(
        componentContext = lifecycle.componentContext,
        gameFactory = DefaultDominoesComponentFactory(
            DominoesStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = repository,
                visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
                ai = FakeDominoesAi().apply { suspendForever = true },
                audio = RecordingDominoesAudio(),
                seeds = { 3 },
                clock = DominoesClock { TimeSource.Monotonic },
            ),
        ),
        roundResultFactory = DefaultDominoesRoundResultComponentFactory(),
        matchResultFactory = DefaultDominoesMatchResultComponentFactory(),
    )

    /** The player dominoes with 3|1 on the left end. */
    private val lastTile = testRound(hands = listOf(listOf(t(3, 1)), listOf(t(6, 6), t(0, 5))), line = lineOf(t(6, 3) to RIGHT))

    private fun RootComponent.game() = (stack.value.items.first().instance as RootComponent.Child.Game).component

    @Test
    fun theRoundResultIsContentOnlyAndNextRoundDealsTheNextRound() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val repository = FakeDominoesRepository(savedRecord(lastTile))
        val root = root(lifecycle, repository)
        lifecycle.resume()
        advanceUntilIdle()
        assertEquals(MiniAppFrameMode.Standard, root.frameMode.value)
        root.game().accept(Intent.Drop(t(3, 1), LEFT))
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.RoundResult>(root.stack.value.active.instance)
        assertEquals(MiniAppFrameMode.ContentOnly, root.frameMode.value)
        assertTrue(result.component.snapshot.domino)
        assertEquals(0, result.component.snapshot.winner)
        assertEquals(17, result.component.snapshot.points)
        assertFalse(root.handleBack()) // Back on a result leaves the MiniApp
        result.component.onNextRound()
        result.component.onNextRound() // a double tap deals once
        advanceUntilIdle()
        assertIs<RootComponent.Child.Game>(root.stack.value.active.instance)
        assertEquals(MiniAppFrameMode.Standard, root.frameMode.value)
        assertEquals(3, root.game().model.value.round!!.number)
        lifecycle.destroy()
    }

    @Test
    fun reviewLeavesTheTableReadOnly() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakeDominoesRepository(savedRecord(lastTile)))
        lifecycle.resume()
        advanceUntilIdle()
        root.game().accept(Intent.Drop(t(3, 1), LEFT))
        advanceUntilIdle()
        assertIs<RootComponent.Child.RoundResult>(root.stack.value.active.instance).component.onReview()
        advanceUntilIdle()
        val state = root.game().model.value
        assertTrue(state.reviewing)
        assertFalse(state.interactive)
        assertIs<RootComponent.Child.Game>(root.stack.value.active.instance)
        // From the review, Next round still deals.
        root.game().accept(Intent.NextRound)
        advanceUntilIdle()
        assertFalse(root.game().model.value.reviewing)
        lifecycle.destroy()
    }

    @Test
    fun aFinishedSavedMatchReopensOnItsResultWithoutTheSheet() = runTest(dispatcher) {
        val repository = FakeDominoesRepository(savedRecord(lastTile, scores = listOf(95, 0)))
        val first = MiniAppLifecycleHarness()
        val played = root(first, repository)
        first.resume()
        advanceUntilIdle()
        played.game().accept(Intent.Drop(t(3, 1), LEFT))
        advanceUntilIdle()
        assertIs<RootComponent.Child.MatchResult>(played.stack.value.active.instance)
        first.destroy()

        // Leave and come back: the saved match is over.
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, repository)
        lifecycle.resume()
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.MatchResult>(root.stack.value.active.instance)
        assertFalse(root.game().model.value.sheetOpen, "no new-match sheet under the result panel")
        assertFalse(root.handleBack(), "Back on the reopened result goes to the host")
        result.component.onNewMatch()
        advanceUntilIdle()
        assertTrue(root.game().model.value.sheetOpen)
        lifecycle.destroy()
    }

    @Test
    fun theMatchResultOpensTheNewMatchSheet() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakeDominoesRepository(savedRecord(lastTile, scores = listOf(95, 0))))
        lifecycle.resume()
        advanceUntilIdle()
        root.game().accept(Intent.Drop(t(3, 1), LEFT))
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.MatchResult>(root.stack.value.active.instance)
        assertEquals(MiniAppFrameMode.ContentOnly, root.frameMode.value)
        assertTrue(result.component.snapshot.playerWon)
        assertEquals(listOf(112, 0), result.component.snapshot.scores)
        assertEquals(2, result.component.snapshot.newBestLevel)
        result.component.onNewMatch()
        advanceUntilIdle()
        assertIs<RootComponent.Child.Game>(root.stack.value.active.instance)
        assertTrue(root.game().model.value.sheetOpen)
        lifecycle.destroy()
    }

    @Test
    fun backDropsASelectionThenHandsOverToTheHost() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val round = testRound(hands = listOf(listOf(t(3, 1), t(4, 4)), listOf(t(6, 6))), line = lineOf(t(6, 3) to RIGHT))
        val root = root(lifecycle, FakeDominoesRepository(savedRecord(round)))
        lifecycle.resume()
        advanceUntilIdle()
        root.game().accept(Intent.SelectTile(t(3, 1)))
        assertTrue(root.handleBack())
        assertNull(root.game().model.value.selected)
        assertFalse(root.handleBack())
        lifecycle.destroy()
    }
}
