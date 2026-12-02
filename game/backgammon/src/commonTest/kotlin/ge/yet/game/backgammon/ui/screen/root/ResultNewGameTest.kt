package ge.yet.game.backgammon.ui.screen.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.backgammon.FakeBackgammonAi
import ge.yet.game.backgammon.FakeBackgammonRepository
import ge.yet.game.backgammon.RecordingBackgammonAudio
import ge.yet.game.backgammon.component.game.DefaultBackgammonComponentFactory
import ge.yet.game.backgammon.component.game.store.BackgammonStore.Intent
import ge.yet.game.backgammon.component.game.store.BackgammonStoreFactory
import ge.yet.game.backgammon.component.result.DefaultBackgammonResultComponentFactory
import ge.yet.game.backgammon.component.root.DefaultRootComponent
import ge.yet.game.backgammon.component.root.RootComponent
import ge.yet.game.backgammon.savedRecord
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
/**
 * Owner report: on the result panel, New game did nothing, live and after leaving and
 * reopening a finished game. The panel's container used to consume every pointer event
 * around the buttons, which cancels their clicks.
 */
class ResultNewGameTest {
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

    private fun androidx.compose.ui.test.ComposeUiTest.show(root: RootComponent) {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(400.dp, 800.dp)) { RootContent(root) }
            }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.resign(root: RootComponent) {
        waitUntil { (root.stack.value.active.instance as? RootComponent.Child.Game)?.component?.model?.value?.loading == false }
        runOnIdle { assertIs<RootComponent.Child.Game>(root.stack.value.active.instance).component.accept(Intent.Resign) }
        waitUntil { root.stack.value.active.instance is RootComponent.Child.Result }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.assertNewGameOpensTheSheet(root: RootComponent) {
        waitForIdle()
        onNodeWithText("New game").performClick()
        waitForIdle()
        val game = assertIs<RootComponent.Child.Game>(root.stack.value.active.instance, "the result closed").component
        assertTrue(game.model.value.sheetOpen, "the new-game sheet opened")
    }

    @Test
    fun new_game_on_the_live_result_opens_the_sheet() = runComposeUiTest {
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, FakeBackgammonRepository(savedRecord()))
        lifecycle.resume()
        show(root)
        resign(root)
        assertNewGameOpensTheSheet(root)
        lifecycle.destroy()
    }

    @Test
    fun new_game_on_a_reopened_result_opens_the_sheet() = runComposeUiTest {
        val repository = FakeBackgammonRepository(savedRecord())
        val first = MiniAppLifecycleHarness()
        resign(root(first, repository).also { first.resume() })
        first.destroy()

        // Leave and come back: the saved game is over and reopens on its result.
        val lifecycle = MiniAppLifecycleHarness()
        val root = root(lifecycle, repository)
        lifecycle.resume()
        show(root)
        waitUntil(timeoutMillis = 5_000) { root.stack.value.active.instance is RootComponent.Child.Result }
        assertNewGameOpensTheSheet(root)
        lifecycle.destroy()
    }
}
