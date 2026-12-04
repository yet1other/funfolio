package ge.yet.game.poker.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.poker.ui.handWon
import ge.yet.game.poker.ui.moFolds
import ge.yet.game.poker.ui.screen.game.PokerScreen
import ge.yet.game.poker.ui.showdownTable
import ge.yet.game.poker.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Android recreates the Activity on a theme change, and the store keeps its last event: a
 * recreated table must show the settled table and must not play the last event (the pot's
 * flight to the winner, the "+60" popup and its flecks) again.
 */
@OptIn(ExperimentalTestApi::class)
class PokerBoardReplayTest {
    @Test
    fun a_recreated_table_shows_the_settled_table_and_does_not_replay_the_last_event() = runComposeUiTest {
        val table = showdownTable()
        val before = uiState(table, event = moFolds(id = 1))
        val won = uiState(table, event = handWon(table, id = 2))
        var state by mutableStateOf(before)
        val recreation = Recreation()
        mainClock.autoAdvance = false
        setContent {
            recreation.Host {
                FunfolioTheme(darkTheme = true) {
                    Box(Modifier.size(300.dp, 620.dp)) { PokerScreen(state = state, onIntent = {}) }
                }
            }
        }
        mainClock.advanceTimeBy(1_000)
        state = won
        mainClock.advanceTimeBy(4_000)
        val settled = onRoot().captureToImage().toPixelMap()

        with(recreation) { recreate() }
        // A replayed chip flight, popup or flecks would show from the third frame on; 100 ms is well inside their life.
        mainClock.advanceTimeBy(100)
        val restored = onRoot().captureToImage().toPixelMap()

        var differing = 0
        for (x in 0 until settled.width) for (y in 0 until settled.height) if (settled[x, y] != restored[x, y]) differing++
        assertEquals(0, differing, "pixels that changed after the table was recreated")
    }
}

/**
 * Saves the saveable state, disposes the content and composes it again from the saved state,
 * as an Activity recreation does (StateRestorationTester is not implemented on iOS).
 */
@OptIn(ExperimentalTestApi::class)
internal class Recreation {
    private var registry by mutableStateOf(SaveableStateRegistry(null) { true })
    private var shown by mutableStateOf(true)

    @Composable
    fun Host(content: @Composable () -> Unit) {
        if (shown) CompositionLocalProvider(LocalSaveableStateRegistry provides registry, content = content)
    }

    fun ComposeUiTest.recreate() {
        val saved = registry.performSave()
        shown = false
        mainClock.advanceTimeByFrame()
        registry = SaveableStateRegistry(saved) { true }
        shown = true
    }
}
