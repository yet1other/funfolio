package ge.yet.game.solitaire.component.root

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.compose.MiniAppFrameMode
import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import ge.yet.game.solitaire.FakeSolitaireRepository
import ge.yet.game.solitaire.FakeSolitaireSolver
import ge.yet.game.solitaire.RecordingSolitaireAudio
import ge.yet.game.solitaire.component.game.DefaultSolitaireComponentFactory
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.component.game.store.SolitaireStoreFactory
import ge.yet.game.solitaire.component.result.DefaultSolitaireResultComponentFactory
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.repository.SolitaireDeals
import ge.yet.game.solitaire.engine.KsFixtures
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.engine.SolitaireSolver
import ge.yet.game.solitaire.engine.SolverBudget
import ge.yet.game.solitaire.engine.SolverResult
import ge.yet.game.solitaire.nearlyWon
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RootComponentTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** A known winnable deal: Klondike-Solver game 37547 in Draw 1, reached through its seed. */
    private val known = KsFixtures.game(KsFixtures.GAME_37547, DrawMode.DRAW_1)

    private fun root(
        lifecycle: MiniAppLifecycleHarness,
        repository: FakeSolitaireRepository,
        deals: SolitaireDeals = SolitaireDeals { _, cursor -> 5L + cursor },
    ) = DefaultRootComponent(
        componentContext = lifecycle.componentContext,
        gameFactory = DefaultSolitaireComponentFactory(
            SolitaireStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = repository,
                visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
                solver = FakeSolitaireSolver(),
                deals = deals,
                audio = RecordingSolitaireAudio(),
            ),
        ),
        resultFactory = DefaultSolitaireResultComponentFactory(),
    )

    private fun RootComponent.game() = (stack.value.items.first().instance as RootComponent.Child.Game).component

    @Test
    fun aKnownDealPlayedToTheWinReopensOnItsResultWithoutTheSheet() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = SolitaireRules.start(known))
        val first = MiniAppLifecycleHarness()
        val played = root(first, repository)
        first.resume()
        advanceUntilIdle()
        assertEquals(MiniAppFrameMode.Standard, played.frameMode.value)
        // Play the solver's winning line through the component; the automatic finish may end it.
        val line = (SolitaireSolver.solve(SolitaireRules.start(known), SolverBudget(5_000_000)) as SolverResult.Won).moves
        for (move in line) {
            val state = played.game().model.value
            if (!state.interactive) break
            played.game().accept(Intent.Play(move))
        }
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(played.stack.value.active.instance)
        assertEquals(MiniAppFrameMode.ContentOnly, played.frameMode.value)
        val won = played.game().model.value.game!!
        assertTrue(won.isWon)
        assertEquals(won.score, result.component.snapshot.score)
        assertEquals(won.moveCount, result.component.snapshot.moves)
        assertNull(result.component.snapshot.previousBest)
        assertEquals(won.score, result.component.snapshot.newBest, "the first win is the first best")
        first.destroy()

        // Leave and come back: the saved deal is won.
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, repository)
        lifecycle.resume()
        advanceUntilIdle()
        val reopened = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance)
        assertFalse(root.game().model.value.sheetOpen, "no new-game sheet under the result panel")
        assertNull(reopened.component.snapshot.newBest, "a reopened result runs no new-best sequence")
        assertEquals(won.score, reopened.component.snapshot.previousBest)
        assertFalse(root.handleBack(), "Back on the reopened result goes to the host")
        reopened.component.onNewDeal()
        reopened.component.onNewDeal() // a double tap opens the sheet once
        advanceUntilIdle()
        assertIs<RootComponent.Child.Game>(root.stack.value.active.instance)
        assertTrue(root.game().model.value.sheetOpen)
        assertTrue(root.handleBack(), "Back closes the sheet")
        assertFalse(root.game().model.value.sheetOpen)
        assertFalse(root.handleBack(), "then hands over to the host")
        lifecycle.destroy()
    }

    @Test
    fun theResultsReplayDealsTheSameSeed() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = nearlyWon())
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, repository)
        lifecycle.resume()
        advanceUntilIdle()
        root.game().accept(Intent.Tap(CardSource.Waste))
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance)
        result.component.onReplayDeal()
        advanceUntilIdle()
        val game = root.game().model.value.game!!
        assertEquals(77, game.seed)
        assertEquals(0, game.moveCount)
        assertFalse(root.game().model.value.sheetOpen)
        lifecycle.destroy()
    }

    @Test
    fun backClosesTheDialogThenDropsASelectionThenHandsOverToTheHost() = runTest(dispatcher) {
        val start = SolitaireRules.newGame(9, DrawMode.DRAW_1)
        val repository = FakeSolitaireRepository(game = SolitaireRules.apply(start, SolitaireRules.stockTap(start)!!))
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, repository)
        lifecycle.resume()
        advanceUntilIdle()
        root.game().accept(Intent.RequestNewDeal)
        assertTrue(root.handleBack())
        assertNull(root.game().model.value.dialog)
        root.game().accept(Intent.Select(CardSource.Waste))
        assertTrue(root.handleBack())
        assertNull(root.game().model.value.selected)
        assertFalse(root.handleBack())
        lifecycle.destroy()
    }
}
