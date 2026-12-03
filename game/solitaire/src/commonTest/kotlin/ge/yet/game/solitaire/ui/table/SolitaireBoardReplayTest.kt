package ge.yet.game.solitaire.ui.table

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
import ge.yet.game.solitaire.component.game.SolitaireVisualEvent
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.ui.screen.game.SolitaireScreen
import ge.yet.game.solitaire.ui.uiGame
import ge.yet.game.solitaire.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Android recreates the Activity on a theme change, and the store keeps its last events: a
 * recreated table must show the settled table and must not play the last event ("Solved" and its
 * flecks) again. After a process death the store is new and counts its events from 1 again: none
 * of them may be taken for one already played.
 */
@OptIn(ExperimentalTestApi::class)
class SolitaireBoardReplayTest {
    @Test
    fun a_recreated_table_does_not_replay_the_last_event() = runComposeUiTest {
        val base = uiState(uiGame(List(7) { "0 |" }, foundations = listOf(13, 13, 13, 13), stock = 0))
        var state by mutableStateOf(base)
        val recreation = Recreation()
        mainClock.autoAdvance = false
        setContent {
            recreation.Host {
                FunfolioTheme(darkTheme = true) {
                    Box(Modifier.size(300.dp, 568.dp)) { SolitaireScreen(state = state, onIntent = { if (it is Intent.EventPlayed) state = state.copy(playedEventId = it.id) }) }
                }
            }
        }
        mainClock.advanceTimeBy(500)
        state = base.copy(events = listOf(SolitaireVisualEvent.Won(2, 1_240)))
        mainClock.advanceTimeBy(4_000)
        val settled = onRoot().captureToImage().toPixelMap()

        with(recreation) { recreate() }
        // A replayed popup and its flecks would show from the third frame on.
        mainClock.advanceTimeBy(100)
        val restored = onRoot().captureToImage().toPixelMap()

        var differing = 0
        for (x in 0 until settled.width) for (y in 0 until settled.height) if (settled[x, y] != restored[x, y]) differing++
        assertEquals(0, differing, "pixels that changed after the table was recreated")
    }

    @Test
    fun after_a_process_death_every_new_event_is_played() = runComposeUiTest {
        val base = uiState()
        var state by mutableStateOf(base.copy(events = listOf(SolitaireVisualEvent.Refused(2, null))))
        val played = mutableListOf<Long>()
        val recreation = Recreation()
        setContent {
            recreation.Host {
                FunfolioTheme(darkTheme = true) {
                    Box(Modifier.size(300.dp, 568.dp)) { SolitaireScreen(state = state, onIntent = { if (it is Intent.EventPlayed) played += it.id }) }
                }
            }
        }
        waitForIdle()
        assertEquals(listOf(2L), played)

        // The saved UI state comes back, the store starts again.
        state = base
        with(recreation) { recreate() }
        for (id in 1L..3L) {
            state = base.copy(events = listOf(SolitaireVisualEvent.Refused(id, null)), playedEventId = id - 1)
            waitForIdle()
        }
        assertEquals(listOf(2L, 1L, 2L, 3L), played)
    }
}

/** Saves the saveable state, disposes the content and composes it again from the saved state, as an Activity recreation does. */
@OptIn(ExperimentalTestApi::class)
private class Recreation {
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
