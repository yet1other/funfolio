package ge.yet.game.backgammon.component.game.store

import com.arkivanov.mvikotlin.core.rx.observer
import ge.yet.game.backgammon.FakeBackgammonAi
import ge.yet.game.backgammon.FakeBackgammonRepository
import ge.yet.game.backgammon.RecordingBackgammonAudio
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.component.game.BackgammonTarget
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent
import ge.yet.game.backgammon.component.game.store.BackgammonStore.BackgammonDraft
import ge.yet.game.backgammon.component.game.store.BackgammonStore.Intent
import ge.yet.game.backgammon.createBackgammonStore
import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonSide.BLACK
import ge.yet.game.backgammon.domain.model.BackgammonSide.WHITE
import ge.yet.game.backgammon.domain.model.BackgammonSideChoice
import ge.yet.game.backgammon.savedRecord
import ge.yet.game.backgammon.testBoard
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
class BackgammonStoreTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** White (the player) holds Black's entry points 1..6 with two checkers each; Black has one on the bar. */
    private val blackShutOut = testBoard(
        white = mapOf(1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 6 to 2, 13 to 3),
        black = mapOf(25 to 1, 13 to 14),
    )

    /** The mirror: White on the bar against a closed board. */
    private val whiteShutOut = testBoard(
        white = mapOf(25 to 1, 13 to 14),
        black = mapOf(1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 6 to 2, 14 to 3),
    )

    @Test
    fun aFreshLaunchShowsTheStartingBoardWithTheOpeningRollUnderTheSheet() = runTest(dispatcher) {
        val store = createBackgammonStore()
        advanceUntilIdle()
        val state = store.state
        assertFalse(state.loading)
        assertTrue(state.sheetOpen)
        assertEquals(BackgammonBoard.STARTING, state.game?.board)
        assertNotNull(state.game?.dice)
        assertEquals(167, state.pips(WHITE))
        store.dispose()
    }

    @Test
    fun rollThenMoveOneDieAtATimeThenDone() = runTest(dispatcher) {
        val audio = RecordingBackgammonAudio()
        val ai = FakeBackgammonAi().apply { suspendForever = true }
        val store = createBackgammonStore(FakeBackgammonRepository(savedRecord()), ai = ai, audio = audio)
        advanceUntilIdle()
        assertTrue(store.state.canRoll)
        assertFalse(store.state.canDone)
        store.accept(Intent.Roll)
        runCurrent()
        val dice = assertNotNull(store.state.game?.dice)
        assertIs<BackgammonVisualEvent.Rolled>(store.state.event)
        assertFalse(store.state.canRoll)
        var moves = 0
        while (store.state.legalMoves.isNotEmpty()) {
            assertFalse(store.state.canDone, "Done waits until every playable die is used")
            store.accept(Intent.Move(store.state.legalMoves.first()))
            runCurrent()
            moves++
        }
        assertEquals(dice.values.size, moves)
        assertTrue(store.state.canDone)
        store.accept(Intent.Done)
        runCurrent()
        assertEquals(BLACK, store.state.game?.sideToMove)
        assertEquals(moves, store.state.record?.lastTurn?.size, "the finished turn is kept for the last-move tint")
        assertTrue("roll" in audio.events)
        assertTrue(audio.tensions.isNotEmpty(), "the store reports the table's tension")
        store.dispose()
    }

    @Test
    fun tapTapSelectsAndMovesAndADropElsewhereIsRefused() = runTest(dispatcher) {
        val audio = RecordingBackgammonAudio()
        val store = createBackgammonStore(
            FakeBackgammonRepository(savedRecord(dice = BackgammonDice(6, 5))),
            ai = FakeBackgammonAi().apply { suspendForever = true },
            audio = audio,
        )
        advanceUntilIdle()
        store.accept(Intent.Tap(BackgammonTarget.Point(24)))
        assertEquals(BackgammonTarget.Point(24), store.state.selected)
        // 24 → 19 is closed: Black holds its 6-point there.
        assertEquals(setOf(18), store.state.targets.map { it.toPoint }.toSet())
        store.accept(Intent.Tap(BackgammonTarget.Point(18)))
        runCurrent()
        assertEquals(WHITE to 1, store.state.game?.board?.at(18))
        assertIs<BackgammonVisualEvent.Moved>(store.state.event)
        // 13 → 1 is no single-die move.
        store.accept(Intent.Drop(BackgammonTarget.Point(13), BackgammonTarget.Point(1)))
        val refused = assertIs<BackgammonVisualEvent.Refused>(store.state.event)
        assertEquals(BackgammonTarget.Point(1), refused.target)
        assertEquals(listOf("select", "move", "illegal"), audio.events.filter { it in setOf("select", "move", "illegal") })
        store.dispose()
    }

    @Test
    fun undoWorksPerDieUntilDone() = runTest(dispatcher) {
        val store = createBackgammonStore(
            FakeBackgammonRepository(savedRecord(dice = BackgammonDice(4, 4))),
            ai = FakeBackgammonAi().apply { suspendForever = true },
        )
        advanceUntilIdle()
        val boards = mutableListOf(store.state.game!!.board)
        repeat(4) {
            store.accept(Intent.Move(store.state.legalMoves.first()))
            runCurrent()
            boards += store.state.game!!.board
        }
        repeat(4) { index ->
            assertTrue(store.state.canUndo)
            store.accept(Intent.Undo)
            runCurrent()
            assertEquals(boards[3 - index], store.state.game?.board)
            assertIs<BackgammonVisualEvent.Undone>(store.state.event)
        }
        assertFalse(store.state.canUndo)
        repeat(4) {
            store.accept(Intent.Move(store.state.legalMoves.first()))
            runCurrent()
        }
        store.accept(Intent.Done)
        runCurrent()
        assertFalse(store.state.canUndo, "no Undo after Done")
        store.dispose()
    }

    @Test
    fun theAiWaits400MsAfterItsRollAndPlaysEachMove420MsApart() = runTest(dispatcher) {
        val ai = FakeBackgammonAi()
        val store = createBackgammonStore(FakeBackgammonRepository(savedRecord(side = BLACK)), ai = ai)
        runCurrent()
        val game = assertNotNull(store.state.game)
        assertTrue(game.rolled, "the AI rolls at once")
        assertTrue(store.state.thinking)
        val total = BackgammonRulesPlayCount.of(game)
        advanceTimeBy(399)
        runCurrent()
        assertEquals(0, store.state.game?.turnMoves?.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(1, store.state.game?.turnMoves?.size)
        assertFalse(store.state.thinking)
        for (expected in 2..total) {
            advanceTimeBy(419)
            runCurrent()
            assertEquals(expected - 1, store.state.game?.turnMoves?.size)
            advanceTimeBy(1)
            runCurrent()
            assertEquals(expected, store.state.game?.turnMoves?.size)
        }
        advanceTimeBy(420)
        runCurrent()
        assertEquals(WHITE, store.state.game?.sideToMove)
        assertEquals(1, ai.calls)
        store.dispose()
    }

    @Test
    fun aHumanNoLegalMovePassesAfter1500Ms() = runTest(dispatcher) {
        val audio = RecordingBackgammonAudio()
        val store = createBackgammonStore(
            FakeBackgammonRepository(savedRecord(board = whiteShutOut)),
            ai = FakeBackgammonAi().apply { suspendForever = true },
            audio = audio,
        )
        advanceUntilIdle()
        store.accept(Intent.Roll)
        runCurrent()
        assertTrue(store.state.noLegalMove)
        assertIs<BackgammonVisualEvent.NoLegalMove>(store.state.event)
        assertTrue(store.state.canDone)
        advanceTimeBy(1_499)
        runCurrent()
        assertEquals(WHITE, store.state.game?.sideToMove)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(BLACK, store.state.game?.sideToMove)
        assertTrue("no_move" in audio.events)
        store.dispose()
    }

    @Test
    fun anAiNoLegalMovePassesAfter900Ms() = runTest(dispatcher) {
        val store = createBackgammonStore(FakeBackgammonRepository(savedRecord(board = blackShutOut, side = BLACK)))
        runCurrent()
        assertTrue(store.state.noLegalMove)
        advanceTimeBy(899)
        runCurrent()
        assertEquals(BLACK, store.state.game?.sideToMove)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(WHITE, store.state.game?.sideToMove)
        assertFalse(store.state.noLegalMove)
        store.dispose()
    }

    @Test
    fun theNextTapClearsTheHint() = runTest(dispatcher) {
        val ai = FakeBackgammonAi().apply { suspendForever = true }
        val store = createBackgammonStore(
            FakeBackgammonRepository(savedRecord(dice = BackgammonDice(3, 1), level = BackgammonAiLevel.CLUB)),
            ai = ai,
        )
        advanceUntilIdle()
        assertTrue(store.state.hintAvailable)
        store.accept(Intent.Hint)
        runCurrent()
        assertNotNull(store.state.hint)
        store.accept(Intent.Tap(BackgammonTarget.Point(1)))
        assertNull(store.state.hint)
        store.dispose()
    }

    @Test
    fun noHintAtLevelFour() = runTest(dispatcher) {
        val store = createBackgammonStore(
            FakeBackgammonRepository(savedRecord(dice = BackgammonDice(3, 1), level = BackgammonAiLevel.STRONG)),
            ai = FakeBackgammonAi().apply { suspendForever = true },
        )
        advanceUntilIdle()
        assertFalse(store.state.hintAvailable)
        store.dispose()
    }

    @Test
    fun aPlayedEventIsNotPlayedAgainByARecreatedScreen() = runTest(dispatcher) {
        val store = createBackgammonStore(
            FakeBackgammonRepository(savedRecord(dice = BackgammonDice(6, 5))),
            ai = FakeBackgammonAi().apply { suspendForever = true },
        )
        advanceUntilIdle()
        store.accept(Intent.Move(store.state.legalMoves.first()))
        runCurrent()
        val event = assertNotNull(store.state.pendingEvent)
        store.accept(Intent.EventPlayed(event.id))
        // A recreated screen reads the same state: the board is settled and nothing is pending.
        assertNull(store.state.pendingEvent)
        assertEquals(event, store.state.event)
        store.dispose()
    }

    @Test
    fun bearingOffTheLastCheckerWinsAndThereIsNoUndoAfterwards() = runTest(dispatcher) {
        val audio = RecordingBackgammonAudio()
        val repository = FakeBackgammonRepository(
            savedRecord(board = testBoard(white = mapOf(1 to 1), black = mapOf(13 to 15)), dice = BackgammonDice(2, 1)),
        )
        val store = createBackgammonStore(repository, audio = audio)
        val ended = mutableListOf<Long>()
        store.labels(observer { if (it is BackgammonStore.Label.GameEnded) ended += it.gameId })
        advanceUntilIdle()
        store.accept(Intent.Move(store.state.legalMoves.first()))
        runCurrent()
        val won = assertIs<BackgammonVisualEvent.Won>(store.state.event)
        assertEquals(WHITE, won.result.winner)
        assertEquals(listOf(5L), ended)
        assertFalse(store.state.canUndo)
        assertEquals(setOf(2), store.state.levelsBeaten)
        assertEquals(2, store.state.newBestLevel)
        assertTrue("win_gammon" in audio.events && "new_best" in audio.events)
        store.dispose()
    }

    @Test
    fun resigningGivesTheAiASingleGame() = runTest(dispatcher) {
        val audio = RecordingBackgammonAudio()
        val store = createBackgammonStore(FakeBackgammonRepository(savedRecord()), audio = audio)
        advanceUntilIdle()
        store.accept(Intent.Resign)
        runCurrent()
        val result = assertNotNull(store.state.game?.result)
        assertEquals(BLACK, result.winner)
        assertEquals(1, result.points)
        assertTrue("loss" in audio.events)
        assertTrue(store.state.levelsBeaten.isEmpty())
        store.dispose()
    }

    @Test
    fun theMusicThinsWhileTheAiThinksAndComesBackForTheMoves() = runTest(dispatcher) {
        val audio = RecordingBackgammonAudio()
        val store = createBackgammonStore(FakeBackgammonRepository(savedRecord(side = BLACK)), audio = audio)
        runCurrent()
        assertTrue(store.state.thinking)
        assertEquals(true, audio.thinking.last())
        advanceTimeBy(400)
        runCurrent()
        assertFalse(store.state.thinking)
        assertEquals(false, audio.thinking.last())
        store.dispose()
    }

    @Test
    fun hidingTheAiRestoresTheMusicAndShowingThinsItAgain() = runTest(dispatcher) {
        val audio = RecordingBackgammonAudio()
        val visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE)
        val store = createBackgammonStore(
            FakeBackgammonRepository(savedRecord(side = BLACK)),
            ai = FakeBackgammonAi().apply { suspendForever = true },
            audio = audio,
            visibility = visibility,
        )
        runCurrent()
        assertEquals(true, audio.thinking.last())
        visibility.set(MiniAppVisibility.BACKGROUND)
        runCurrent()
        assertEquals(false, audio.thinking.last())
        visibility.set(MiniAppVisibility.ACTIVE)
        runCurrent()
        assertEquals(listOf(false, true), audio.thinking.takeLast(2), "restored on show, then the AI thinks again")
        store.dispose()
    }

    @Test
    fun hidingCancelsTheAiAndShowingStartsItAgain() = runTest(dispatcher) {
        val ai = FakeBackgammonAi().apply { suspendForever = true }
        val visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE)
        val store = createBackgammonStore(FakeBackgammonRepository(savedRecord(side = BLACK)), ai = ai, visibility = visibility)
        runCurrent()
        assertTrue(store.state.thinking)
        visibility.set(MiniAppVisibility.BACKGROUND)
        runCurrent()
        assertFalse(store.state.thinking)
        visibility.set(MiniAppVisibility.ACTIVE)
        runCurrent()
        assertTrue(store.state.thinking)
        assertEquals(2, ai.calls)
        store.dispose()
    }

    @Test
    fun aResumedGameKeepsItsPositionAndDice() = runTest(dispatcher) {
        val repository = FakeBackgammonRepository(savedRecord(dice = BackgammonDice(6, 5)))
        val store = createBackgammonStore(repository, ai = FakeBackgammonAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.Move(store.state.legalMoves.first { it.die == 6 }))
        advanceUntilIdle()
        store.dispose()
        val saved = assertNotNull(repository.record)
        val resumed = createBackgammonStore(repository, ai = FakeBackgammonAi().apply { suspendForever = true })
        advanceUntilIdle()
        assertEquals(saved.game, resumed.state.game)
        assertEquals(BackgammonDice(6, 5), resumed.state.game?.dice)
        assertEquals(listOf(5), resumed.state.legalMoves.map { it.die }.distinct())
        resumed.dispose()
    }

    @Test
    fun aResumedAiTurnStartsTheAiAgain() = runTest(dispatcher) {
        val ai = FakeBackgammonAi()
        val store = createBackgammonStore(FakeBackgammonRepository(savedRecord(side = BLACK, dice = BackgammonDice(3, 1))), ai = ai)
        runCurrent()
        assertTrue(store.state.thinking)
        advanceUntilIdle()
        assertEquals(WHITE, store.state.game?.sideToMove)
        assertEquals(1, ai.calls)
        store.dispose()
    }

    @Test
    fun aNewGameUsesTheDraftAndSavesIt() = runTest(dispatcher) {
        val repository = FakeBackgammonRepository()
        val store = createBackgammonStore(repository, ai = FakeBackgammonAi().apply { suspendForever = true })
        advanceUntilIdle()
        store.accept(Intent.EditDraft(BackgammonDraft(mode = BackgammonMode.TWO_PLAYERS, side = BackgammonSideChoice.BLACK)))
        store.accept(Intent.NewGame)
        runCurrent()
        assertFalse(store.state.sheetOpen)
        assertEquals(BackgammonMode.TWO_PLAYERS, store.state.record?.setup?.mode)
        assertTrue(store.state.humanToMove)
        assertTrue(store.state.legalMoves.isNotEmpty(), "the opening roll is played at once")
        assertEquals(store.state.record, repository.record)
        store.dispose()
    }
}

/** How many checker moves the side to move of a rolled game will play. */
private object BackgammonRulesPlayCount {
    fun of(game: ge.yet.game.backgammon.domain.model.BackgammonGame): Int =
        ge.yet.game.backgammon.engine.BackgammonRules.playableDiceCount(game.turnStart, game.sideToMove, game.dice!!)
}
