package ge.yet.game.checkers.ui.a11y

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.ui.checkersState
import ge.yet.game.checkers.ui.screen.game.CheckersScreen
import ge.yet.game.checkers.ui.screen.game.CheckersScreenTags
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CheckersAccessibilityTest {
    @Test
    fun at_200_percent_type_the_board_keeps_36_dp_cells() = runComposeUiTest {
        setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 2f)) {
                FunfolioTheme(darkTheme = false) {
                    Box(Modifier.size(390.dp, 760.dp)) { CheckersScreen(state = checkersState(listOf("c3-d4", "f6-g5")), onIntent = {}) }
                }
            }
        }
        val board = onNodeWithTag(CheckersScreenTags.Board).getUnclippedBoundsInRoot()
        assertTrue((board.right - board.left).value >= 8 * 36f, "board ${board.right - board.left}")
    }

    @Test
    fun the_last_move_is_announced_politely() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(390.dp, 760.dp)) {
                    CheckersScreen(state = checkersState(listOf("c3-d4"), setup = CheckersSetup(mode = CheckersMode.TWO_PLAYERS)), onIntent = {})
                }
            }
        }
        onNodeWithContentDescription("White man c3-d4")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }
}
