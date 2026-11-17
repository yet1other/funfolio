package ge.yet.game.checkers.component.game.store

import ge.yet.game.checkers.FakeCheckersAi
import ge.yet.game.checkers.FakeCheckersRepository
import ge.yet.game.checkers.RecordingCheckersAudio
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.audio.CheckersTension
import ge.yet.game.checkers.component.game.CheckersVisualEvent
import ge.yet.game.checkers.component.game.store.CheckersStore.CheckersDraft
import ge.yet.game.checkers.component.game.store.CheckersStore.Intent
import ge.yet.game.checkers.createCheckersStore
import ge.yet.game.checkers.domain.model.CheckersEnd
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.domain.model.CheckersSideChoice
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersPiece
import ge.yet.game.checkers.sq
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
class CheckersStoreTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.start(store: CheckersStore, draft: CheckersDraft = CheckersDraft(mode = CheckersMode.AI, side = CheckersSideChoice.WHITE)) {
        advanceUntilIdle()
        store.accept(Intent.EditDraft(draft))
        store.accept(Intent.StartGame)
        runCurrent()
    }

    private fun twoPlayers(fen: String) = FakeCheckersRepository(
        record = CheckersRecord(gameId = 2, setup = CheckersSetup(mode = CheckersMode.TWO_PLAYERS), startFen = fen),
    )

    private fun CheckersStore.tap(vararg squares: String) = squares.forEach { accept(Intent.TapSquare(sq(it))) }

    @Test
    fun fresh_launch_shows_the_board_under_the_sheet() = runTest(dispatcher) {
        val store = createCheckersStore()
        advanceUntilIdle()
        assertTrue(store.state.sheetOpen)
        assertEquals(CheckersPiece.WHITE_MAN, store.state.position?.pieces?.get(sq("a1")))
        store.dispose()
    }

    @Test
    fun tap_tap_steps_and_the_ai_replies_after_250_ms() = runTest(dispatcher) {
        val store = createCheckersStore()
        start(store)
        store.tap("c3")
        assertEquals(setOf(sq("b4"), sq("d4")), store.state.steps.map { it.to }.toSet())
        store.tap("d4")
        runCurrent()
        assertNotNull(store.state.thinking)
        advanceTimeBy(249)
        runCurrent()
        assertEquals(1, store.state.position?.plies?.size)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(2, store.state.position?.plies?.size)
        store.dispose()
    }

    @Test
    fun a_capturing_piece_shows_knots_and_a_single_completion_plays_on_the_first_knot() = runTest(dispatcher) {
        val audio = RecordingCheckersAudio()
        val store = createCheckersStore(repository = twoPlayers("w:c3,g3:d4,b8"), audio = audio)
        advanceUntilIdle()
        assertEquals(setOf(sq("c3")), store.state.position?.mustCapture)
        store.tap("c3")
        assertEquals(listOf(sq("c3")), store.state.path)
        assertEquals(listOf(sq("e5")), store.state.landings)
        store.tap("e5")
        runCurrent()
        assertEquals("c3:e5", store.state.position?.plies?.single()?.move?.notation)
        assertTrue("landing_1" in audio.events && "hop" in audio.events)
        store.dispose()
    }

    @Test
    fun the_music_tension_follows_the_shown_position() = runTest(dispatcher) {
        val audio = RecordingCheckersAudio()
        val store = createCheckersStore(repository = twoPlayers("w:c3,g3:d4,b8"), audio = audio)
        advanceUntilIdle()
        val position = requireNotNull(store.state.position)
        assertEquals(CheckersTension.of(position), audio.tensions.last())
        assertTrue(audio.tensions.last() > CheckersTension.OPENING, "a waiting capture on a thin board is tense")
        store.dispose()
    }

    @Test
    fun the_player_confirms_only_at_a_real_branch() = runTest(dispatcher) {
        val store = createCheckersStore(repository = twoPlayers("w:a1,h2:b2,b4,d4,h8"))
        advanceUntilIdle()
        store.tap("a1")
        assertEquals(listOf(sq("c3")), store.state.landings)
        store.tap("c3")
        assertEquals(listOf(sq("a1"), sq("c3")), store.state.path)
        assertEquals(setOf(sq("a5"), sq("e5")), store.state.landings.toSet(), "two ways on: the player chooses")
        assertEquals(0, store.state.position?.plies?.size)
        store.tap("e5")
        runCurrent()
        assertEquals("a1:c3:e5", store.state.position?.plies?.single()?.move?.notation)
        assertIs<CheckersVisualEvent.Moved>(store.state.event)
        store.dispose()
    }

    @Test
    fun a_drag_through_the_knots_builds_the_same_thread() = runTest(dispatcher) {
        val store = createCheckersStore(repository = twoPlayers("w:a1,h2:b2,b4,d4,h8"))
        advanceUntilIdle()
        store.accept(Intent.Drag(sq("a1"), listOf(sq("b2"), sq("c3"), sq("b4"), sq("a5"))))
        runCurrent()
        assertEquals("a1:c3:a5", store.state.position?.plies?.single()?.move?.notation)
        store.dispose()
    }

    @Test
    fun an_illegal_step_while_a_capture_is_mandatory_is_blocked() = runTest(dispatcher) {
        val audio = RecordingCheckersAudio()
        val store = createCheckersStore(repository = twoPlayers("w:c3,g3:d4,b8"), audio = audio)
        advanceUntilIdle()
        store.tap("g3")
        val blocked = assertIs<CheckersVisualEvent.Blocked>(store.state.event)
        assertTrue(blocked.mustCapture)
        assertEquals(sq("g3"), blocked.from)
        assertTrue("blocked" in audio.events)
        store.tap("c3", "b4")
        val nudge = assertIs<CheckersVisualEvent.Blocked>(store.state.event)
        assertEquals(sq("b4"), nudge.toward)
        assertEquals(0, store.state.position?.plies?.size)
        store.dispose()
    }

    @Test
    fun promotion_plays_the_king_sound() = runTest(dispatcher) {
        val audio = RecordingCheckersAudio()
        val store = createCheckersStore(repository = twoPlayers("w:c7,a1:h2"), audio = audio)
        advanceUntilIdle()
        store.tap("c7", "b8")
        runCurrent()
        assertEquals(CheckersPiece.WHITE_KING, store.state.position?.pieces?.get(sq("b8")))
        assertTrue("king" in audio.events)
        store.dispose()
    }

    @Test
    fun undo_is_two_plies_against_the_ai_and_one_between_players() = runTest(dispatcher) {
        val store = createCheckersStore()
        start(store)
        store.tap("c3", "d4")
        advanceUntilIdle()
        assertEquals(2, store.state.position?.plies?.size)
        store.accept(Intent.Undo)
        runCurrent()
        assertEquals(0, store.state.position?.plies?.size)
        store.dispose()

        val two = createCheckersStore()
        start(two, CheckersDraft(mode = CheckersMode.TWO_PLAYERS))
        two.tap("c3", "d4")
        two.tap("f6", "e5")
        runCurrent()
        two.accept(Intent.Undo)
        runCurrent()
        assertEquals(1, two.state.position?.plies?.size)
        two.dispose()
    }

    @Test
    fun winning_by_capturing_the_last_piece_records_the_level() = runTest(dispatcher) {
        val repository = FakeCheckersRepository(
            record = CheckersRecord(gameId = 3, setup = CheckersSetup(mode = CheckersMode.AI, level = CheckersAiLevel.CLUB), startFen = "w:c3:d4"),
        )
        val audio = RecordingCheckersAudio()
        val store = createCheckersStore(repository = repository, audio = audio)
        advanceUntilIdle()
        store.tap("c3", "e5")
        advanceUntilIdle()
        val end = assertIs<CheckersEnd.ByRule>(store.state.position?.end)
        assertEquals(CheckersColor.WHITE, end.winner)
        assertEquals(setOf(3), store.state.levelsBeaten)
        assertEquals(3, store.state.newBestLevel)
        assertTrue("win" in audio.events && "new_best" in audio.events)
        assertFalse(store.state.undoAvailable)
        store.dispose()
    }

    @Test
    fun saved_games_resume_and_corrupt_saves_fall_back() = runTest(dispatcher) {
        val repository = FakeCheckersRepository()
        val store = createCheckersStore(repository = repository)
        start(store, CheckersDraft(mode = CheckersMode.TWO_PLAYERS))
        store.tap("c3", "d4")
        advanceUntilIdle()
        assertEquals(listOf("c3-d4"), repository.record?.moves)
        store.dispose()
        val resumed = createCheckersStore(repository = repository)
        advanceUntilIdle()
        assertEquals(1, resumed.state.position?.plies?.size)
        resumed.dispose()

        val corrupt = createCheckersStore(repository = FakeCheckersRepository(record = CheckersRecord(gameId = 1, setup = CheckersSetup(), moves = listOf("c3-d5"))))
        advanceUntilIdle()
        assertTrue(corrupt.state.corruptSave)
        assertTrue(corrupt.state.sheetOpen)
        corrupt.dispose()
    }

    @Test
    fun hiding_cancels_the_ai_and_drops_a_half_built_path() = runTest(dispatcher) {
        val ai = FakeCheckersAi().apply { suspendForever = true }
        val visibility = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE)
        val store = createCheckersStore(ai = ai, visibility = visibility)
        start(store)
        store.tap("c3", "d4")
        runCurrent()
        assertNotNull(store.state.thinking)
        visibility.set(MiniAppVisibility.BACKGROUND)
        runCurrent()
        assertNull(store.state.thinking)
        ai.suspendForever = false
        visibility.set(MiniAppVisibility.ACTIVE)
        advanceUntilIdle()
        assertEquals(2, store.state.position?.plies?.size)
        store.dispose()
    }

    @Test
    fun hint_is_offered_at_levels_one_to_three() = runTest(dispatcher) {
        val ai = FakeCheckersAi()
        val store = createCheckersStore(ai = ai)
        start(store, CheckersDraft(mode = CheckersMode.AI, level = CheckersAiLevel.NOVICE))
        store.accept(Intent.Hint)
        runCurrent()
        assertNotNull(store.state.hint)
        assertEquals(listOf(CheckersAiLevel.Hint), ai.hintCalls)
        advanceTimeBy(2_001)
        runCurrent()
        assertNull(store.state.hint)
        store.dispose()
    }

    @Test
    fun the_next_tap_clears_the_hint() = runTest(dispatcher) {
        val store = createCheckersStore(ai = FakeCheckersAi())
        start(store, CheckersDraft(mode = CheckersMode.AI, level = CheckersAiLevel.NOVICE))
        store.accept(Intent.Hint)
        runCurrent()
        assertNotNull(store.state.hint)
        store.accept(Intent.TapSquare(sq("c3")))
        runCurrent()
        assertNull(store.state.hint)
        assertEquals(sq("c3"), store.state.selected, "the tap still selects")
        store.dispose()
    }

    @Test
    fun the_tutorial_runs_step_capture_and_double_jump() = runTest(dispatcher) {
        val repository = FakeCheckersRepository(tutorialSeen = false)
        val store = createCheckersStore(repository = repository)
        advanceUntilIdle()
        assertEquals(CheckersTutorialStep.STEP, store.state.tutorial)
        store.tap("c3", "d4")
        advanceUntilIdle()
        assertEquals(CheckersTutorialStep.CAPTURE, store.state.tutorial)
        store.tap("c3", "e5")
        advanceUntilIdle()
        assertEquals(CheckersTutorialStep.DOUBLE_JUMP, store.state.tutorial)
        store.tap("a1", "c3", "e5")
        advanceUntilIdle()
        assertNull(store.state.tutorial)
        assertTrue(repository.tutorialSeen)
        assertTrue(store.state.sheetOpen)
        assertTrue(repository.saved.isEmpty())
        store.dispose()
    }

    @Test
    fun resigning_ends_an_ai_game() = runTest(dispatcher) {
        val store = createCheckersStore()
        start(store)
        store.tap("c3", "d4")
        advanceUntilIdle()
        store.accept(Intent.Resign)
        runCurrent()
        assertEquals(CheckersEnd.Resigned(CheckersColor.WHITE), store.state.position?.end)
        store.dispose()
    }
}
