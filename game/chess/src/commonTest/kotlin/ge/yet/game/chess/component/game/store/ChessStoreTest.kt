package ge.yet.game.chess.component.game.store

import com.arkivanov.mvikotlin.core.rx.observer
import ge.yet.game.chess.FakeChessAi
import ge.yet.game.chess.FakeChessRepository
import ge.yet.game.chess.RecordingChessAudio
import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.audio.ChessTension
import ge.yet.game.chess.component.game.ChessVisualEvent
import ge.yet.game.chess.component.game.store.ChessStore.ChessDraft
import ge.yet.game.chess.component.game.store.ChessStore.Intent
import ge.yet.game.chess.createChessStore
import ge.yet.game.chess.domain.model.ChessEnd
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.domain.model.ChessSideChoice
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessOutcome
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.chess.sq
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
class ChessStoreTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.start(
        store: ChessStore,
        draft: ChessDraft = ChessDraft(mode = ChessMode.AI, level = ChessAiLevel.CASUAL, side = ChessSideChoice.WHITE),
    ) {
        advanceUntilIdle()
        store.accept(Intent.EditDraft(draft))
        store.accept(Intent.StartGame)
        runCurrent()
    }

    private fun ChessStore.tapMove(from: String, to: String) {
        accept(Intent.TapSquare(sq(from)))
        accept(Intent.TapSquare(sq(to)))
    }

    @Test
    fun fresh_launch_shows_a_standard_board_under_the_new_game_sheet() = runTest(dispatcher) {
        val store = createChessStore()
        advanceUntilIdle()
        val state = store.state
        assertFalse(state.loading)
        assertTrue(state.sheetOpen)
        assertEquals(ChessPiece.WHITE_KING, state.position?.pieces?.get(sq("e1")))
        assertNull(state.tutorial)
        store.dispose()
    }

    @Test
    fun tap_tap_moves_and_the_ai_replies_no_sooner_than_250_ms() = runTest(dispatcher) {
        val ai = FakeChessAi()
        val store = createChessStore(ai = ai)
        start(store)
        store.accept(Intent.TapSquare(sq("e2")))
        assertEquals(sq("e2"), store.state.selected)
        assertEquals(setOf(sq("e3"), sq("e4")), store.state.targets.map { it.to }.toSet())
        store.accept(Intent.TapSquare(sq("e4")))
        runCurrent()
        assertEquals(1, store.state.position?.plies?.size)
        assertNotNull(store.state.thinking)
        advanceTimeBy(249)
        runCurrent()
        assertEquals(1, store.state.position?.plies?.size, "the reply waits at least 250 ms")
        advanceTimeBy(2)
        runCurrent()
        assertEquals(2, store.state.position?.plies?.size)
        assertNull(store.state.thinking)
        assertEquals(1, ai.calls)
        store.dispose()
    }

    @Test
    fun undo_against_the_ai_takes_back_two_plies() = runTest(dispatcher) {
        val store = createChessStore()
        start(store)
        store.tapMove("e2", "e4")
        advanceUntilIdle()
        assertEquals(2, store.state.position?.plies?.size)
        assertTrue(store.state.undoAvailable)
        store.accept(Intent.Undo)
        runCurrent()
        assertEquals(0, store.state.position?.plies?.size)
        assertEquals(ChessColor.WHITE, store.state.position?.sideToMove)
        assertIs<ChessVisualEvent.Undone>(store.state.event)
        store.dispose()
    }

    @Test
    fun undo_while_the_ai_thinks_cancels_it_and_takes_back_one_ply() = runTest(dispatcher) {
        val ai = FakeChessAi().apply { suspendForever = true }
        val store = createChessStore(ai = ai)
        start(store)
        store.tapMove("d2", "d4")
        runCurrent()
        assertNotNull(store.state.thinking)
        store.accept(Intent.Undo)
        runCurrent()
        assertNull(store.state.thinking)
        assertEquals(0, store.state.position?.plies?.size)
        store.dispose()
    }

    @Test
    fun undo_between_two_players_takes_back_one_ply() = runTest(dispatcher) {
        val store = createChessStore()
        start(store, ChessDraft(mode = ChessMode.TWO_PLAYERS))
        store.tapMove("e2", "e4")
        store.tapMove("e7", "e5")
        runCurrent()
        assertEquals(2, store.state.position?.plies?.size)
        store.accept(Intent.Undo)
        runCurrent()
        assertEquals(1, store.state.position?.plies?.size)
        assertEquals(ChessColor.BLACK, store.state.position?.sideToMove)
        store.dispose()
    }

    @Test
    fun the_ai_moves_first_when_the_player_takes_black() = runTest(dispatcher) {
        val store = createChessStore()
        start(store, ChessDraft(mode = ChessMode.AI, side = ChessSideChoice.BLACK))
        advanceUntilIdle()
        assertEquals(1, store.state.position?.plies?.size)
        assertEquals(ChessColor.WHITE, store.state.position?.plies?.single()?.color)
        store.dispose()
    }

    @Test
    fun random_side_uses_the_coin() = runTest(dispatcher) {
        val store = createChessStore(coin = ChessColor.BLACK)
        start(store, ChessDraft(mode = ChessMode.AI, side = ChessSideChoice.RANDOM))
        assertEquals(ChessColor.BLACK, store.state.position?.setup?.humanColor)
        store.dispose()
    }

    @Test
    fun promotion_opens_the_picker_and_plays_the_chosen_piece() = runTest(dispatcher) {
        val repository = FakeChessRepository(
            record = ChessRecord(gameId = 3, setup = ChessSetup(mode = ChessMode.TWO_PLAYERS), startFen = "8/P6k/8/8/8/8/8/K7 w - - 0 1"),
        )
        val store = createChessStore(repository = repository)
        advanceUntilIdle()
        store.tapMove("a7", "a8")
        assertEquals(ChessStore.PendingPromotion(sq("a7"), sq("a8")), store.state.promotion)
        store.accept(Intent.Promote(ChessPieceType.KNIGHT))
        runCurrent()
        assertNull(store.state.promotion)
        assertEquals(ChessPiece.WHITE_KNIGHT, store.state.position?.pieces?.get(sq("a8")))
        assertEquals("a8=N", store.state.position?.plies?.last()?.san)
        store.dispose()
    }

    @Test
    fun cancelling_the_promotion_keeps_the_pawn() = runTest(dispatcher) {
        val repository = FakeChessRepository(
            record = ChessRecord(gameId = 3, setup = ChessSetup(mode = ChessMode.TWO_PLAYERS), startFen = "8/P6k/8/8/8/8/8/K7 w - - 0 1"),
        )
        val store = createChessStore(repository = repository)
        advanceUntilIdle()
        store.tapMove("a7", "a8")
        store.accept(Intent.TapSquare(sq("d4"))) // tapping outside the picker cancels
        assertNull(store.state.promotion)
        assertEquals(ChessPiece.WHITE_PAWN, store.state.position?.pieces?.get(sq("a7")))
        store.dispose()
    }

    @Test
    fun an_illegal_drop_is_blocked_with_sound_and_shake() = runTest(dispatcher) {
        val audio = RecordingChessAudio()
        val store = createChessStore(audio = audio)
        start(store)
        store.accept(Intent.Drop(sq("e2"), sq("e5")))
        val event = assertIs<ChessVisualEvent.Blocked>(store.state.event)
        assertEquals(sq("e2"), event.from)
        assertTrue("blocked" in audio.events)
        assertEquals(0, store.state.position?.plies?.size)
        store.accept(Intent.Drop(sq("g1"), sq("f3")))
        runCurrent()
        assertEquals("Nf3", store.state.position?.plies?.first()?.san)
        store.dispose()
    }

    @Test
    fun the_music_tension_follows_the_shown_position() = runTest(dispatcher) {
        val audio = RecordingChessAudio()
        val store = createChessStore(audio = audio)
        start(store)
        assertEquals(ChessTension.OPENING, audio.tensions.last(), "a full board is the calm opening level")
        val calls = audio.tensions.size
        store.accept(Intent.Drop(sq("e2"), sq("e4")))
        runCurrent()
        assertTrue(audio.tensions.size > calls, "a new position reports its tension")
        store.dispose()
    }

    @Test
    fun hint_runs_without_noise_at_levels_1_to_3_and_clears_after_two_seconds() = runTest(dispatcher) {
        val ai = FakeChessAi()
        val store = createChessStore(ai = ai)
        start(store, ChessDraft(mode = ChessMode.AI, level = ChessAiLevel.NOVICE))
        assertTrue(store.state.hintAvailable)
        store.accept(Intent.Hint)
        runCurrent()
        assertEquals(listOf(ChessAiLevel.Hint), ai.hintCalls)
        assertNotNull(store.state.hint)
        assertEquals(1, store.state.position?.record?.hintsUsed)
        advanceTimeBy(2_001)
        runCurrent()
        assertNull(store.state.hint)
        store.dispose()

        val strong = createChessStore()
        start(strong, ChessDraft(mode = ChessMode.AI, level = ChessAiLevel.STRONG))
        assertFalse(strong.state.hintAvailable, "no hint at level 4")
        strong.dispose()
    }

    @Test
    fun the_next_tap_clears_the_hint() = runTest(dispatcher) {
        val store = createChessStore(ai = FakeChessAi())
        start(store, ChessDraft(mode = ChessMode.AI, level = ChessAiLevel.NOVICE))
        store.accept(Intent.Hint)
        runCurrent()
        assertNotNull(store.state.hint)
        store.accept(Intent.TapSquare(sq("e2")))
        runCurrent()
        assertNull(store.state.hint)
        assertEquals(sq("e2"), store.state.selected, "the tap still selects")
        store.dispose()
    }

    @Test
    fun beating_a_level_for_the_first_time_records_it_and_ends_the_game() = runTest(dispatcher) {
        val repository = FakeChessRepository()
        val audio = RecordingChessAudio()
        // The AI (White) walks into the two-move mate.
        val script = mutableListOf(ChessMove(sq("f2"), sq("f3")), ChessMove(sq("g2"), sq("g4")))
        val ai = FakeChessAi { script.removeFirstOrNull() }
        val store = createChessStore(repository = repository, ai = ai, audio = audio)
        val labels = mutableListOf<ChessStore.Label>()
        store.labels(observer { labels += it })
        start(store, ChessDraft(mode = ChessMode.AI, level = ChessAiLevel.CLUB, side = ChessSideChoice.BLACK))
        advanceUntilIdle()
        store.tapMove("e7", "e5")
        advanceUntilIdle()
        store.tapMove("d8", "h4")
        advanceUntilIdle()
        val end = assertIs<ChessEnd.ByRule>(store.state.position?.end)
        assertEquals(ChessOutcome.Checkmate(ChessColor.BLACK), end.outcome)
        assertEquals(setOf(3), store.state.levelsBeaten)
        assertEquals(3, store.state.newBestLevel)
        assertEquals(setOf(3), repository.levelsBeaten)
        assertTrue("mate" in audio.events && "new_best" in audio.events)
        assertTrue(labels.any { it is ChessStore.Label.GameEnded })
        assertFalse(store.state.undoAvailable, "undo is disabled after the game ends")
        store.dispose()
    }

    @Test
    fun every_ply_is_saved_and_a_saved_game_resumes_at_the_same_ply() = runTest(dispatcher) {
        val repository = FakeChessRepository()
        val store = createChessStore(repository = repository)
        start(store, ChessDraft(mode = ChessMode.TWO_PLAYERS))
        store.tapMove("e2", "e4")
        store.tapMove("c7", "c5")
        advanceUntilIdle()
        assertEquals(listOf("e4", "c5"), repository.record?.sans)
        store.dispose()

        val resumed = createChessStore(repository = repository)
        advanceUntilIdle()
        assertEquals(2, resumed.state.position?.plies?.size)
        assertEquals("c5", resumed.state.position?.lastPly?.san)
        assertFalse(resumed.state.sheetOpen)
        resumed.dispose()
    }

    @Test
    fun a_resumed_game_on_the_ais_turn_restarts_the_search() = runTest(dispatcher) {
        val repository = FakeChessRepository(
            record = ChessRecord(gameId = 2, setup = ChessSetup(mode = ChessMode.AI, humanColor = ChessColor.WHITE), sans = listOf("e4")),
        )
        val ai = FakeChessAi()
        val store = createChessStore(repository = repository, ai = ai)
        advanceUntilIdle()
        assertEquals(1, ai.calls)
        assertEquals(2, store.state.position?.plies?.size)
        store.dispose()
    }

    @Test
    fun a_corrupt_save_falls_back_to_a_new_game_with_the_note() = runTest(dispatcher) {
        val repository = FakeChessRepository(
            record = ChessRecord(gameId = 5, setup = ChessSetup(), sans = listOf("e4", "e4")),
        )
        val store = createChessStore(repository = repository)
        advanceUntilIdle()
        assertTrue(store.state.corruptSave)
        assertTrue(store.state.sheetOpen)
        assertEquals(0, store.state.position?.plies?.size)
        store.dispose()

        val unreadable = createChessStore(repository = FakeChessRepository(corrupt = true))
        advanceUntilIdle()
        assertTrue(unreadable.state.corruptSave)
        unreadable.dispose()
    }

    @Test
    fun hiding_cancels_the_search_and_showing_restarts_it() = runTest(dispatcher) {
        val ai = FakeChessAi().apply { suspendForever = true }
        val visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE)
        val store = createChessStore(ai = ai, visibility = visibility)
        start(store)
        store.tapMove("e2", "e4")
        runCurrent()
        assertEquals(1, ai.calls)
        visibility.set(MiniAppVisibility.entries.first { it != MiniAppVisibility.ACTIVE })
        runCurrent()
        assertNull(store.state.thinking)
        ai.suspendForever = false
        visibility.set(MiniAppVisibility.ACTIVE)
        advanceUntilIdle()
        assertEquals(2, ai.calls)
        assertEquals(2, store.state.position?.plies?.size)
        store.dispose()
    }

    @Test
    fun resigning_ends_an_ai_game() = runTest(dispatcher) {
        val store = createChessStore()
        start(store)
        store.tapMove("e2", "e4")
        advanceUntilIdle()
        store.accept(Intent.Resign)
        runCurrent()
        assertEquals(ChessEnd.Resigned(ChessColor.WHITE), store.state.position?.end)
        store.dispose()
    }

    @Test
    fun selecting_plays_the_select_sound_and_a_capture_the_capture_sound() = runTest(dispatcher) {
        val audio = RecordingChessAudio()
        val store = createChessStore(audio = audio)
        start(store, ChessDraft(mode = ChessMode.TWO_PLAYERS))
        store.tapMove("e2", "e4")
        store.tapMove("d7", "d5")
        store.tapMove("e4", "d5")
        runCurrent()
        assertEquals(listOf("select", "move", "select", "move", "select", "capture"), audio.events.drop(1))
        store.dispose()
    }

    @Test
    fun the_tutorial_walks_knight_then_rook_and_opens_the_sheet() = runTest(dispatcher) {
        val repository = FakeChessRepository(tutorialSeen = false)
        val store = createChessStore(repository = repository)
        advanceUntilIdle()
        assertEquals(ChessTutorialStep.SELECT_KNIGHT, store.state.tutorial)
        store.accept(Intent.TapSquare(sq("e1"))) // anything but the knight is ignored
        assertNull(store.state.selected)
        store.accept(Intent.TapSquare(sq("b1")))
        assertEquals(ChessTutorialStep.MOVE_KNIGHT, store.state.tutorial)
        store.accept(Intent.TapSquare(sq("c3")))
        advanceUntilIdle()
        assertEquals(ChessTutorialStep.CAPTURE_WITH_ROOK, store.state.tutorial)
        store.accept(Intent.Drop(sq("h1"), sq("h3")))
        advanceUntilIdle()
        assertNull(store.state.tutorial)
        assertTrue(store.state.tutorialSeen)
        assertTrue(repository.tutorialSeen)
        assertTrue(store.state.sheetOpen)
        assertEquals(ChessRules.START_FEN.substringBefore(' '), positionFen(store))
        assertTrue(repository.saved.isEmpty(), "tutorial moves are never saved")
        store.dispose()
    }

    @Test
    fun skip_ends_the_tutorial() = runTest(dispatcher) {
        val repository = FakeChessRepository(tutorialSeen = false)
        val store = createChessStore(repository = repository)
        advanceUntilIdle()
        store.accept(Intent.SkipTutorial)
        advanceUntilIdle()
        assertNull(store.state.tutorial)
        assertTrue(repository.tutorialSeen)
        store.dispose()
    }

    private fun positionFen(store: ChessStore): String {
        val pieces = requireNotNull(store.state.position).pieces
        val rules = ChessRules.standard()
        return if ((0 until 64).all { rules.pieceAt(it) == pieces[it] }) ChessRules.START_FEN.substringBefore(' ') else "different"
    }
}
