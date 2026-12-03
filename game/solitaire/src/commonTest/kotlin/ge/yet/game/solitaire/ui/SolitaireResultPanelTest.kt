package ge.yet.game.solitaire.ui

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ge.yet.game.solitaire.component.result.SolitaireResultSnapshot
import ge.yet.game.solitaire.ui.screen.result.SolitaireResultPanel
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SolitaireResultPanelTest {
    /** A new best on a 300 dp phone (10 dp margins), with text 60% wider, as a long translation is. */
    @Test
    fun a_new_best_shows_the_score_once_and_its_stamp_on_one_line() = runComposeUiTest {
        val won = SolitaireResultSnapshot(seed = 1, drawCount = 3, score = 12_405, moves = 142, previousBest = 11_980, newBest = 12_405)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                FunfolioTheme(darkTheme = false) { SolitaireResultPanel(won, {}, {}, Modifier.width(280.dp)) }
            }
        }
        onAllNodes(hasContentDescription("12405", substring = true)).assertCountEquals(1)
        val stamp = onNodeWithContentDescription("Best score").getUnclippedBoundsInRoot()
        assertTrue(stamp.bottom - stamp.top < 40.dp, "the stamp wraps: $stamp")
    }
}
