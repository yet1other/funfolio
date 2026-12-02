package ge.yet.game.chess.component.root

import ge.yet.game.chess.ChessSession
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.chess.FakeChessAi
import ge.yet.game.chess.FakeChessRepository
import ge.yet.game.chess.RecordingChessAudio
import ge.yet.game.chess.component.game.DefaultChessComponentFactory
import ge.yet.game.chess.component.game.store.ChessCoin
import ge.yet.game.chess.component.game.store.ChessStore.Intent
import ge.yet.game.chess.component.game.store.ChessStoreFactory
import ge.yet.game.chess.component.result.ChessResultKind
import ge.yet.game.chess.component.result.DefaultChessResultComponentFactory
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.sq
import ge.yet.game.miniapp.compose.MiniAppFrameMode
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

    private fun root(repository: FakeChessRepository): RootComponent {
        val lifecycle = LifecycleRegistry()
        val storeFactory = ChessStoreFactory(
            storeFactory = DefaultStoreFactory(),
            repository = repository,
            visibility = MutableMiniAppVisibilitySource(),
            ai = FakeChessAi(),
            audio = RecordingChessAudio(),
            coin = ChessCoin { ChessColor.WHITE },
        )
        val component = DefaultRootComponent(
            DefaultComponentContext(lifecycle),
            DefaultChessComponentFactory(storeFactory),
            DefaultChessResultComponentFactory(),
        )
        lifecycle.resume()
        return component
    }

    /** Two players one move from Fool's mate. */
    private fun almostMated() = FakeChessRepository(
        record = ChessRecord(gameId = 4, setup = ChessSetup(mode = ChessMode.TWO_PLAYERS), sans = listOf("f3", "e5", "g4")),
    )

    @Test
    fun checkmate_pushes_the_result_and_back_there_goes_to_the_host() = runTest(dispatcher) {
        val root = root(almostMated())
        advanceUntilIdle()
        val playing = assertIs<RootComponent.Child.Playing>(root.stack.value.active.instance).component
        assertFalse(root.handleBack(), "nothing to close while playing")
        playing.accept(Intent.TapSquare(sq("d8")))
        playing.accept(Intent.TapSquare(sq("h4")))
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component
        assertEquals(ChessResultKind.CHECKMATE, result.snapshot.kind)
        assertEquals(false, result.snapshot.whiteWon)
        assertEquals(2, result.snapshot.moves)
        assertEquals(MiniAppFrameMode.Standard, ChessSession(root).frameMode.value, "the host bar stays over the result panel")
        assertFalse(root.handleBack(), "Back on Result returns false so the host closes the session")
        assertIs<RootComponent.Child.Result>(root.stack.value.active.instance)
    }

    @Test
    fun review_closes_the_panel_and_new_game_opens_the_sheet() = runTest(dispatcher) {
        val root = root(almostMated())
        advanceUntilIdle()
        val playing = assertIs<RootComponent.Child.Playing>(root.stack.value.active.instance).component
        playing.accept(Intent.TapSquare(sq("d8")))
        playing.accept(Intent.TapSquare(sq("h4")))
        advanceUntilIdle()
        assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component.onReview()
        assertIs<RootComponent.Child.Playing>(root.stack.value.active.instance)
        assertEquals(MiniAppFrameMode.Standard, ChessSession(root).frameMode.value)
        assertTrue(playing.model.value.position?.isOver == true, "the final board stays, read only")
        assertFalse(playing.model.value.sheetOpen)
    }

    @Test
    fun a_finished_saved_game_reopens_on_its_result() = runTest(dispatcher) {
        val repository = FakeChessRepository(
            record = ChessRecord(gameId = 4, setup = ChessSetup(mode = ChessMode.TWO_PLAYERS), sans = listOf("f3", "e5", "g4", "Qh4#")),
        )
        val root = root(repository)
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component
        val board = root.stack.value.items.firstNotNullOf { (it.instance as? RootComponent.Child.Playing)?.component }
        // An open sheet under the panel is a modal that no input can close (owner bug report).
        assertFalse(board.model.value.sheetOpen, "no new-game sheet under the result panel")
        assertFalse(root.handleBack(), "Back on the reopened result goes to the host")
        result.onNewGame()
        val playing = assertIs<RootComponent.Child.Playing>(root.stack.value.active.instance).component
        assertTrue(playing.model.value.sheetOpen)
    }
}
