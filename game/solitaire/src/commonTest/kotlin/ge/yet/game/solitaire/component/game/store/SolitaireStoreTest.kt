package ge.yet.game.solitaire.component.game.store

import com.arkivanov.mvikotlin.core.rx.observer
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import ge.yet.game.solitaire.FakeSolitaireRepository
import ge.yet.game.solitaire.FakeSolitaireSolver
import ge.yet.game.solitaire.RecordingSolitaireAudio
import ge.yet.game.solitaire.component.game.SolitaireVisualEvent
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Dialog
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Label
import ge.yet.game.solitaire.component.game.store.SolitaireStoreFactory.Companion.FINISH_STEP_MILLIS
import ge.yet.game.solitaire.createSolitaireStore
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.engine.SolverResult
import ge.yet.game.solitaire.engine.cards
import ge.yet.game.solitaire.engine.col
import ge.yet.game.solitaire.engine.position
import ge.yet.game.solitaire.nearlyWon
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
class SolitaireStoreTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** A started Draw 3 deal from seed 3000 (the fixtures' first Draw 3 seed). */
    private fun started() = SolitaireRules.newGame(3_000, DrawMode.DRAW_3)

    @Test
    fun theFirstLaunchShowsTheNextDealUnderTheSheetAndDealStartsIt() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository()
        val audio = RecordingSolitaireAudio()
        val store = createSolitaireStore(repository = repository, audio = audio)
        advanceUntilIdle()
        var state = store.state
        assertFalse(state.loading)
        assertTrue(state.preview && state.sheetOpen)
        assertFalse(state.interactive)
        assertEquals(1_000, state.game!!.seed, "the first Draw 1 seed")
        assertTrue(repository.saved.isEmpty(), "the preview is never saved")

        store.accept(Intent.SelectMode(DrawMode.DRAW_3))
        assertEquals(3_000, store.state.game!!.seed, "the preview follows the Draw choice")
        store.accept(Intent.Deal)
        advanceUntilIdle()
        state = store.state
        assertFalse(state.preview || state.sheetOpen)
        assertTrue(state.interactive)
        assertEquals(DrawMode.DRAW_3, state.mode)
        assertEquals(3_000, state.game!!.seed)
        assertEquals(1, repository.cursorDraw3, "the cursor moved on")
        assertEquals(state.game, repository.game)
        assertIs<SolitaireVisualEvent.Dealt>(state.events.single())
        assertEquals(listOf("start", "new_deal"), audio.events)
        store.dispose()
    }

    @Test
    fun aSavedDealComesBackAsItWas() = runTest(dispatcher) {
        val game = SolitaireRules.apply(started(), Move.Draw)
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = game))
        advanceUntilIdle()
        assertEquals(game, store.state.game)
        assertFalse(store.state.sheetOpen || store.state.preview)
        assertTrue(store.state.interactive)
        store.dispose()
    }

    @Test
    fun theStockTapTurnsCardsAndSavesEveryMove() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = started())
        val audio = RecordingSolitaireAudio()
        val store = createSolitaireStore(repository = repository, audio = audio)
        advanceUntilIdle()
        store.accept(Intent.StockTap)
        advanceUntilIdle()
        val game = store.state.game!!
        assertEquals(3, game.waste.size)
        val event = assertIs<SolitaireVisualEvent.StockTurned>(store.state.events.single())
        assertEquals(game.waste, event.cards)
        assertEquals(game, repository.game)
        assertEquals("stock", audio.events.last())
        store.dispose()
    }

    @Test
    fun theNextActionEndsARefusalForGood() = runTest(dispatcher) {
        val game = position(columns = listOf(col("| 9C"), col("| 2H")), stock = cards("AS"))
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = game))
        advanceUntilIdle()
        for (next in listOf(Intent.Select(CardSource.Column(1, 0)), Intent.ClearSelection, Intent.Hint)) {
            store.accept(Intent.Tap(CardSource.Column(0, 0)))
            val refused = assertIs<SolitaireVisualEvent.Refused>(store.state.events.single())
            store.accept(Intent.EventPlayed(refused.id))
            assertEquals(refused, store.state.events.single(), "the note stays until the player acts")
            store.accept(next)
            store.accept(Intent.ClearSelection)
            advanceUntilIdle()
            assertTrue(store.state.events.isEmpty(), "the note came back after $next")
        }
        store.dispose()
    }

    @Test
    fun aTapWithoutATargetIsRefusedWithItsCard() = runTest(dispatcher) {
        // 9♣ on column 0 has no target: nothing red 10 is up, and no foundation takes it.
        val game = position(columns = listOf(col("| 9C"), col("| 2H")), stock = cards("AS"))
        val audio = RecordingSolitaireAudio()
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = game), audio = audio)
        advanceUntilIdle()
        store.accept(Intent.Tap(CardSource.Column(0, 0)))
        val event = assertIs<SolitaireVisualEvent.Refused>(store.state.events.single())
        assertEquals(Card(Suit.CLUBS, 9), event.card)
        assertEquals(game, store.state.game, "nothing moved")
        assertEquals("refused", audio.events.last())
        store.dispose()
    }

    @Test
    fun tapToMoveRevealsAndScores() = runTest(dispatcher) {
        // 6♠ goes onto 7♥ and turns 4♦ over: +5.
        val game = position(columns = listOf(col("4D | 6S"), col("| 7H")), stock = cards("AS"))
        val audio = RecordingSolitaireAudio()
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = game), audio = audio)
        advanceUntilIdle()
        store.accept(Intent.Tap(CardSource.Column(0, 0)))
        val state = store.state
        assertEquals(Move.ColumnToColumn(0, 1, 1), state.game!!.history.last().move)
        assertEquals(5, state.game!!.score)
        val (moved, revealed) = state.events
        assertIs<SolitaireVisualEvent.Moved>(moved)
        assertEquals(0, moved.points)
        revealed as SolitaireVisualEvent.Revealed
        assertEquals(Card(Suit.DIAMONDS, 4), revealed.card)
        assertEquals(listOf("move", "reveal"), audio.events.takeLast(2))
        store.dispose()
    }

    @Test
    fun longPressShowsTargetsAndTheNextTapMoves() = runTest(dispatcher) {
        val game = position(columns = listOf(col("| 6S"), col("| 7H"), col("| 7D")), stock = cards("AS"))
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = game))
        advanceUntilIdle()
        store.accept(Intent.Select(CardSource.Column(0, 0)))
        assertEquals(listOf<CardTarget>(CardTarget.Column(1), CardTarget.Column(2)), store.state.targets)
        assertEquals(game, store.state.game, "a long-press does not move")
        store.accept(Intent.MoveTo(CardTarget.Column(2)))
        assertEquals(Move.ColumnToColumn(0, 1, 2), store.state.game!!.history.last().move)
        assertNull(store.state.selected)
        store.dispose()
    }

    @Test
    fun aDropOnAnIllegalTargetIsRefused() = runTest(dispatcher) {
        val game = position(columns = listOf(col("| 6S"), col("| 7C")), stock = cards("AS"))
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = game))
        advanceUntilIdle()
        store.accept(Intent.Drop(CardSource.Column(0, 0), CardTarget.Column(1)))
        assertIs<SolitaireVisualEvent.Refused>(store.state.events.single())
        assertEquals(game, store.state.game)
        store.dispose()
    }

    @Test
    fun undoRestoresTheStateAndTheScore() = runTest(dispatcher) {
        val start = started()
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = start))
        advanceUntilIdle()
        assertFalse(store.state.canUndo)
        store.accept(Intent.StockTap)
        val move = store.state.legalMoves.first { it !is Move.Draw && it !is Move.Recycle }
        store.accept(Intent.Play(move))
        assertTrue(store.state.canUndo)
        store.accept(Intent.Undo)
        store.accept(Intent.Undo)
        assertEquals(start, store.state.game)
        assertEquals(start.score, store.state.game!!.score)
        assertIs<SolitaireVisualEvent.Undone>(store.state.events.single())
        store.dispose()
    }

    @Test
    fun hintShowsTheSolverMoveOrTheSafeMoveWithTheNote() = runTest(dispatcher) {
        val solver = FakeSolitaireSolver(SolverResult.Won(listOf(Move.Draw, Move.Draw)))
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = started()), solver = solver)
        advanceUntilIdle()
        store.accept(Intent.Hint)
        assertTrue(store.state.hintSearching)
        advanceUntilIdle()
        assertEquals(SolitaireStore.HintShown(Move.Draw, noSureWin = false), store.state.hint)
        // Following the line: the next hint comes from the cached line, without a search.
        store.accept(Intent.StockTap)
        assertNull(store.state.hint, "a move clears the hint")
        store.accept(Intent.Hint)
        assertEquals(SolitaireStore.HintShown(Move.Draw, noSureWin = false), store.state.hint)
        assertEquals(1, solver.calls)

        solver.result = SolverResult.NoWin
        store.accept(Intent.Undo)
        store.accept(Intent.Undo)
        store.accept(Intent.Hint)
        advanceUntilIdle()
        val hint = assertNotNull(store.state.hint)
        assertTrue(hint.noSureWin)
        assertEquals(SolitaireRules.safeMove(store.state.game!!), hint.move)
        store.dispose()
    }

    @Test
    fun aMoveOrAHideCancelsTheHintSearch() = runTest(dispatcher) {
        val solver = FakeSolitaireSolver().apply { suspendForever = true }
        val visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE)
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = started()), solver = solver, visibility = visibility)
        advanceUntilIdle()
        store.accept(Intent.Hint)
        runCurrent()
        assertTrue(store.state.hintSearching)
        store.accept(Intent.StockTap)
        runCurrent()
        assertFalse(store.state.hintSearching)
        store.accept(Intent.Hint)
        runCurrent()
        assertTrue(store.state.hintSearching)
        visibility.set(MiniAppVisibility.BACKGROUND)
        runCurrent()
        assertFalse(store.state.hintSearching)
        assertNull(store.state.hint)
        store.dispose()
    }

    @Test
    fun newDealAsksWhileADealIsInProgress() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = SolitaireRules.apply(started(), Move.Draw), cursorDraw3 = 1)
        val store = createSolitaireStore(repository = repository)
        advanceUntilIdle()
        store.accept(Intent.RequestNewDeal)
        assertEquals(Dialog.NEW_DEAL, store.state.dialog)
        assertFalse(store.state.sheetOpen)
        store.accept(Intent.DismissDialog)
        assertNull(store.state.dialog)
        store.accept(Intent.RequestNewDeal)
        store.accept(Intent.Confirm)
        assertTrue(store.state.sheetOpen)
        assertEquals(DrawMode.DRAW_3, store.state.draftMode, "the sheet opens on the deal's mode")
        store.accept(Intent.Deal)
        advanceUntilIdle()
        assertEquals(3_001, store.state.game!!.seed, "the next unused seed")
        assertEquals(0, store.state.game!!.moveCount)
        assertEquals(2, repository.cursorDraw3)
        store.dispose()
    }

    @Test
    fun replayDealsTheSameSeedAgain() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = SolitaireRules.apply(started(), Move.Draw), cursorDraw3 = 1)
        val store = createSolitaireStore(repository = repository)
        advanceUntilIdle()
        store.accept(Intent.RequestReplay)
        assertEquals(Dialog.REPLAY, store.state.dialog)
        store.accept(Intent.Confirm)
        advanceUntilIdle()
        assertEquals(started(), store.state.game)
        assertEquals(1, repository.cursorDraw3, "a replay uses no new seed")
        store.dispose()
    }

    @Test
    fun theFourColourToggleIsSaved() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = started())
        val store = createSolitaireStore(repository = repository)
        advanceUntilIdle()
        store.accept(Intent.SetFourColour(true))
        advanceUntilIdle()
        assertTrue(store.state.fourColour)
        assertTrue(repository.fourColour)
        store.dispose()
    }

    @Test
    fun theAutomaticFinishRunsToTheWinAndLocksUndoAndHint() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = nearlyWon(), bestDraw3 = 400)
        val audio = RecordingSolitaireAudio()
        val store = createSolitaireStore(repository = repository, audio = audio)
        val labels = mutableListOf<Label>()
        store.labels(observer(onNext = { labels += it }))
        advanceUntilIdle()
        store.accept(Intent.Tap(CardSource.Waste))
        runCurrent()
        assertTrue(store.state.finishing)
        assertFalse(store.state.canUndo)
        assertFalse(store.state.canHint)
        assertEquals(1f, audio.tensions.last(), "full tension during the finish")
        advanceTimeBy(FINISH_STEP_MILLIS + 1)
        assertIs<SolitaireVisualEvent.FinishStep>(store.state.events.first())
        advanceUntilIdle()
        val state = store.state
        assertTrue(state.isWon)
        assertFalse(state.finishing)
        assertFalse(state.canUndo)
        assertFalse(state.canHint)
        assertEquals((0 until 8).map { "finish_$it" }, audio.events.filter { it.startsWith("finish_") })
        assertEquals(4, audio.events.count { it == "suit" })
        assertEquals("win", audio.events.last())
        val won = assertIs<Label.Won>(labels.single())
        assertEquals(state.game!!.score, won.score)
        assertEquals(400, won.previousBest)
        assertEquals(state.game!!.score, won.newBest)
        assertEquals(won.newBest, repository.bestDraw3)
        assertEquals(state.game, repository.game, "the won deal is saved")
        store.dispose()
    }

    @Test
    fun aWinBelowTheBestIsNoNewBest() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = nearlyWon(), bestDraw3 = 9_999)
        val store = createSolitaireStore(repository = repository)
        val labels = mutableListOf<Label>()
        store.labels(observer(onNext = { labels += it }))
        advanceUntilIdle()
        store.accept(Intent.Tap(CardSource.Waste))
        advanceUntilIdle()
        val won = assertIs<Label.Won>(labels.single())
        assertNull(won.newBest)
        assertEquals(9_999, repository.bestDraw3)
        store.dispose()
    }

    @Test
    fun aHideStopsTheFinishAndAShowResumesIt() = runTest(dispatcher) {
        val visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE)
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = nearlyWon()), visibility = visibility)
        advanceUntilIdle()
        store.accept(Intent.Tap(CardSource.Waste))
        advanceTimeBy(FINISH_STEP_MILLIS * 2 + 1)
        visibility.set(MiniAppVisibility.BACKGROUND)
        advanceUntilIdle()
        assertFalse(store.state.isWon)
        assertFalse(store.state.finishing)
        visibility.set(MiniAppVisibility.ACTIVE)
        advanceUntilIdle()
        assertTrue(store.state.isWon)
        store.dispose()
    }

    @Test
    fun aRecreatedScreenDoesNotPlayTheEventsAgain() = runTest(dispatcher) {
        val store = createSolitaireStore(repository = FakeSolitaireRepository(game = started()))
        advanceUntilIdle()
        store.accept(Intent.StockTap)
        val pending = store.state.pendingEvents
        assertEquals(1, pending.size)
        store.accept(Intent.EventPlayed(pending.last().id))
        assertTrue(store.state.pendingEvents.isEmpty())
        store.dispose()
    }

    @Test
    fun aCorruptSaveStartsOnTheSheetWithANote() = runTest(dispatcher) {
        val store = createSolitaireStore(repository = FakeSolitaireRepository(corrupt = true))
        advanceUntilIdle()
        assertTrue(store.state.corruptSave)
        assertTrue(store.state.sheetOpen)
        store.accept(Intent.DismissNote)
        assertFalse(store.state.corruptSave)
        store.dispose()
    }

    @Test
    fun theTutorialPlaysItsOwnTableStepByStepThenGivesTheDealBack() = runTest(dispatcher) {
        val repository = FakeSolitaireRepository(game = started(), tutorialSeen = false)
        val store = createSolitaireStore(repository)
        runCurrent()
        // Only the step's own move plays.
        store.accept(Intent.StockTap)
        assertEquals(0, store.state.lesson?.step)
        store.accept(Intent.Drop(CardSource.Column(2, 0), CardTarget.Column(1)))
        store.accept(Intent.Tap(CardSource.Column(2, 0)))
        assertEquals(1, store.state.lesson?.table?.foundationCount)
        store.accept(Intent.StockTap)
        advanceTimeBy(SolitaireStoreFactory.LESSON_END_MILLIS + 1)
        runCurrent()
        assertNull(store.state.lesson)
        assertTrue(repository.tutorialSeen)
        assertEquals(started(), store.state.game)
        store.dispose()
    }
}
