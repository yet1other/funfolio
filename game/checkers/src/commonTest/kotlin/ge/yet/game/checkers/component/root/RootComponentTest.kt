package ge.yet.game.checkers.component.root

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.checkers.FakeCheckersAi
import ge.yet.game.checkers.FakeCheckersRepository
import ge.yet.game.checkers.RecordingCheckersAudio
import ge.yet.game.checkers.component.game.DefaultCheckersComponentFactory
import ge.yet.game.checkers.component.game.store.CheckersCoin
import ge.yet.game.checkers.component.game.store.CheckersStore.Intent
import ge.yet.game.checkers.component.game.store.CheckersStoreFactory
import ge.yet.game.checkers.component.result.CheckersResultKind
import ge.yet.game.checkers.component.result.DefaultCheckersResultComponentFactory
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.sq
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

    private fun root(repository: FakeCheckersRepository): RootComponent {
        val lifecycle = LifecycleRegistry()
        val storeFactory = CheckersStoreFactory(
            storeFactory = DefaultStoreFactory(),
            repository = repository,
            visibility = MutableMiniAppVisibilitySource(),
            ai = FakeCheckersAi(),
            audio = RecordingCheckersAudio(),
            coin = CheckersCoin { CheckersColor.WHITE },
        )
        val component = DefaultRootComponent(DefaultComponentContext(lifecycle), DefaultCheckersComponentFactory(storeFactory), DefaultCheckersResultComponentFactory())
        lifecycle.resume()
        return component
    }

    private fun lastPiece() = FakeCheckersRepository(
        record = CheckersRecord(gameId = 4, setup = CheckersSetup(mode = CheckersMode.TWO_PLAYERS), startFen = "w:c3:d4"),
    )

    @Test
    fun a_win_pushes_the_result_and_back_there_goes_to_the_host() = runTest(dispatcher) {
        val root = root(lastPiece())
        advanceUntilIdle()
        val playing = assertIs<RootComponent.Child.Playing>(root.stack.value.active.instance).component
        playing.accept(Intent.TapSquare(sq("c3")))
        playing.accept(Intent.TapSquare(sq("e5")))
        advanceUntilIdle()
        val result = assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component
        assertEquals(CheckersResultKind.NO_PIECES, result.snapshot.kind)
        assertEquals(true, result.snapshot.whiteWon)
        assertEquals(MiniAppFrameMode.Standard, root.frameMode.value, "the host bar stays over the result panel")
        assertFalse(root.handleBack())
    }

    @Test
    fun review_and_new_game_return_to_the_board() = runTest(dispatcher) {
        val root = root(lastPiece())
        advanceUntilIdle()
        val playing = assertIs<RootComponent.Child.Playing>(root.stack.value.active.instance).component
        playing.accept(Intent.TapSquare(sq("c3")))
        playing.accept(Intent.TapSquare(sq("e5")))
        advanceUntilIdle()
        assertIs<RootComponent.Child.Result>(root.stack.value.active.instance).component.onNewGame()
        assertIs<RootComponent.Child.Playing>(root.stack.value.active.instance)
        assertTrue(playing.model.value.sheetOpen)
    }
}
