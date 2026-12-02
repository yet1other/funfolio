package ge.yet.game.backgammon.component.root

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.backgammon.FakeBackgammonAi
import ge.yet.game.backgammon.FakeBackgammonRepository
import ge.yet.game.backgammon.RecordingBackgammonAudio
import ge.yet.game.backgammon.component.game.DefaultBackgammonComponentFactory
import ge.yet.game.backgammon.component.game.store.BackgammonStore.Intent
import ge.yet.game.backgammon.component.game.store.BackgammonStoreFactory
import ge.yet.game.backgammon.component.result.DefaultBackgammonResultComponentFactory
import ge.yet.game.backgammon.savedRecord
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RootComponentTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun root(lifecycle: MiniAppLifecycleHarness, repository: FakeBackgammonRepository) = DefaultRootComponent(
        componentContext = lifecycle.componentContext,
        gameFactory = DefaultBackgammonComponentFactory(
            BackgammonStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = repository,
                visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
                ai = FakeBackgammonAi().apply { suspendForever = true },
                audio = RecordingBackgammonAudio(),
                seeds = { 3 },
            ),
        ),
        resultFactory = DefaultBackgammonResultComponentFactory(),
    )

    @Test
    fun theResultIsContentOnlyAndReviewLeavesAReadOnlyBoard() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakeBackgammonRepository(savedRecord()))
        lifecycle.resume()
        advanceUntilIdle()
        assertEquals(MiniAppFrameMode.Standard, root.frameMode.value)
        val game = assertIs<RootComponent.Child.Game>(root.stack.value.active.instance).component
        game.accept(Intent.Resign)
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component
        assertEquals(MiniAppFrameMode.ContentOnly, root.frameMode.value)
        assertFalse(result.snapshot.playerWon)
        assertEquals(1, result.snapshot.points)
        assertFalse(root.handleBack(), "Back on the result belongs to the host")
        result.onReview()
        advanceUntilIdle()
        assertIs<RootComponent.Child.Game>(root.stack.value.active.instance)
        assertEquals(MiniAppFrameMode.Standard, root.frameMode.value)
        assertTrue(game.model.value.reviewing)
        assertFalse(game.model.value.interactive)
        lifecycle.destroy()
    }

    @Test
    fun aFinishedSavedGameReopensOnItsResultWithoutTheSheet() = runTest(dispatcher) {
        val repository = FakeBackgammonRepository(savedRecord())
        val first = MiniAppLifecycleHarness()
        val played = root(first, repository)
        first.resume()
        advanceUntilIdle()
        assertIs<RootComponent.Child.Game>(played.stack.value.active.instance).component.accept(Intent.Resign)
        advanceUntilIdle()
        assertIs<RootComponent.Child.Result>(played.stack.value.active.instance)
        first.destroy()

        // Leave and come back: the saved game is over.
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, repository)
        lifecycle.resume()
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component
        val game = root.stack.value.items.firstNotNullOf { (it.instance as? RootComponent.Child.Game)?.component }
        assertFalse(game.model.value.sheetOpen, "no new-game sheet under the result panel")
        assertFalse(root.handleBack(), "Back on the reopened result goes to the host")
        result.onNewGame()
        advanceUntilIdle()
        assertTrue(game.model.value.sheetOpen)
        lifecycle.destroy()
    }

    @Test
    fun newGameFromTheResultOpensTheSheet() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakeBackgammonRepository(savedRecord()))
        lifecycle.resume()
        advanceUntilIdle()
        val game = assertIs<RootComponent.Child.Game>(root.stack.value.active.instance).component
        game.accept(Intent.Resign)
        advanceUntilIdle()
        assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component.onNewGame()
        advanceUntilIdle()
        assertTrue(game.model.value.sheetOpen)
        lifecycle.destroy()
    }

    @Test
    fun aClosedResultIgnoresLateActions() = runTest(dispatcher) {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakeBackgammonRepository(savedRecord()))
        lifecycle.resume()
        advanceUntilIdle()
        val game = assertIs<RootComponent.Child.Game>(root.stack.value.active.instance).component
        game.accept(Intent.Resign)
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component

        result.onNewGame()
        result.onReview()
        result.onNewGame()
        advanceUntilIdle()

        assertEquals(1, root.stack.value.items.size, "only the game is left on the stack")
        assertTrue(game.model.value.sheetOpen, "New game won")
        assertFalse(game.model.value.reviewing, "the late Review was ignored")
        lifecycle.destroy()
    }
}
