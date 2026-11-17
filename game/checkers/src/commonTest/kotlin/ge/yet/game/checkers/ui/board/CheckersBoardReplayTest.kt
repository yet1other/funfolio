package ge.yet.game.checkers.ui.board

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.checkers.component.game.CheckersVisualEvent
import ge.yet.game.checkers.domain.rules.CheckersRules
import ge.yet.game.checkers.sq
import ge.yet.game.checkers.ui.checkersState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Reproduces the "board breaks" report: Android recreates the Activity when the
 * system theme changes, and the recreated board replayed the last move (the capture
 * run started again and the jumped discs reappeared) over the settled position. A
 * restored board must look exactly as it did before.
 */
@OptIn(ExperimentalTestApi::class)
class CheckersBoardReplayTest {
    @Test
    fun a_recreated_board_does_not_replay_the_last_move() = runComposeUiTest {
        val fen = "w:a1,h2:b2,b4,d4,f6,h8"
        val capture = CheckersRules.fromFen(fen).completions(listOf(sq("a1"))).maxBy { it.captured.size }
        val position = checkersState(listOf(capture.notation), fen = fen).position!!
        val event = CheckersVisualEvent.Moved(1, position.plies.last(), end = null)
        val model = CheckersBoardModel(pieces = position.pieces, lastPly = position.lastPly, event = event)
        val geometry = BoardGeometry.fit(sidePx = 320f, marginPx = 16f, flipped = false)
        val recreation = Recreation()
        mainClock.autoAdvance = false
        setContent {
            recreation.Host {
                FunfolioTheme(darkTheme = true) {
                    Box(Modifier.size(200.dp).testTag(TAG)) {
                        CheckersBoard(model, geometry, DarkBoardColors, reducedMotion = false, canDrag = { false }, onTap = {}, onDrag = { _, _ -> })
                    }
                }
            }
        }
        mainClock.advanceTimeBy(2_000)
        val settled = onNodeWithTag(TAG).captureToImage().toPixelMap()

        with(recreation) { recreate() }
        mainClock.advanceTimeBy(400)
        val restored = onNodeWithTag(TAG).captureToImage().toPixelMap()

        var differing = 0
        for (x in 0 until settled.width) for (y in 0 until settled.height) if (settled[x, y] != restored[x, y]) differing++
        assertEquals(0, differing, "pixels that changed after the board was recreated")
    }

    private companion object {
        const val TAG = "checkers_replay_board"
    }
}

/**
 * Saves the saveable state, disposes the content and composes it again from the
 * saved state, as an Activity recreation does. (StateRestorationTester is not
 * implemented on iOS.)
 */
@OptIn(ExperimentalTestApi::class)
internal class Recreation {
    private var registry by mutableStateOf(SaveableStateRegistry(null) { true })
    private var shown by mutableStateOf(true)

    @Composable
    fun Host(content: @Composable () -> Unit) {
        // The same composition position before and after, so the saveable keys match.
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
