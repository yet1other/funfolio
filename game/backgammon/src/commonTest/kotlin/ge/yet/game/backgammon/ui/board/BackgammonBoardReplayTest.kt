package ge.yet.game.backgammon.ui.board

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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.ui.canvasBoard
import ge.yet.game.backgammon.ui.screen.game.BackgammonScreen
import ge.yet.game.backgammon.ui.screen.game.BackgammonScreenTags
import ge.yet.game.backgammon.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Android recreates the Activity on a theme change, and the store keeps its
 * last event: a recreated table must show the settled position and must not
 * play the last move (the hit blot flipping to the bar, the "Hit" popup)
 * again.
 */
@OptIn(ExperimentalTestApi::class)
class BackgammonBoardReplayTest {
    @Test
    fun a_recreated_board_shows_the_settled_position_and_does_not_replay_the_last_event() = runComposeUiTest {
        val board = canvasBoard(
            white = mapOf(24 to 1, 13 to 3, 8 to 1, 6 to 7, 5 to 2, 4 to 1),
            black = mapOf(1 to 2, 12 to 4, 17 to 3, 19 to 4, 10 to 1, 20 to 1),
        )
        val played = uiState(board, dice = BackgammonDice(3, 2), moves = listOf(13 to 3))
        val state = played.copy(event = BackgammonVisualEvent.Hit(1, played.record!!.game.turnMoves.last()))
        val recreation = Recreation()
        mainClock.autoAdvance = false
        setContent {
            recreation.Host {
                FunfolioTheme(darkTheme = true) {
                    Box(Modifier.size(300.dp, 568.dp)) { BackgammonScreen(state = state, onIntent = {}) }
                }
            }
        }
        mainClock.advanceTimeBy(3_000)
        val settled = onNodeWithTag(BackgammonScreenTags.Board).captureToImage().toPixelMap()

        with(recreation) { recreate() }
        mainClock.advanceTimeBy(32)
        val restored = onNodeWithTag(BackgammonScreenTags.Board).captureToImage().toPixelMap()

        var differing = 0
        for (x in 0 until settled.width) for (y in 0 until settled.height) if (settled[x, y] != restored[x, y]) differing++
        assertEquals(0, differing, "pixels that changed after the board was recreated")
    }
}

/**
 * Saves the saveable state, disposes the content and composes it again from
 * the saved state, as an Activity recreation does (StateRestorationTester is
 * not implemented on iOS).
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
