package ge.yet.game.dominoes.ui.a11y

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import ge.yet.game.dominoes.component.game.store.DominoesStore
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.ui.screen.game.DominoesScreen
import ge.yet.game.dominoes.ui.screen.game.DominoesScreenTags
import ge.yet.game.dominoes.ui.selecting
import ge.yet.game.dominoes.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.TimeSource

@OptIn(ExperimentalTestApi::class)
class DominoesAccessibilityTest {
    @Test
    fun hand_table_ends_boneyard_seats_and_rail_read_as_the_brief_says() = runComposeUiTest {
        setContent { Table(uiState().selecting(t(3, 1))) }
        onNodeWithContentDescription("Your tile 3 and 1, playable on the right end, selected").assertExists()
        onNodeWithContentDescription("Your tile 6 and 3, playable on the right end").assertExists()
        onNodeWithContentDescription("Your tile 5 and 0, not playable").assertExists()
        onNodeWithContentDescription("Table tile 3 and 3, double, last played").assertExists()
        onNodeWithContentDescription("Table tile 6 and 6, double").assertExists()
        onNodeWithContentDescription("Left end, 4").assertExists()
        onNodeWithContentDescription("Right end, 3, legal end").assertExists()
        onNodeWithContentDescription("Boneyard, 2 tiles").assertExists()
        onNodeWithContentDescription("Kip, 4 tiles, 71 points").assertExists()
        onNodeWithContentDescription("Scores: you 64, Kip 71, Mo 58, Ada 40, target 100").assertExists()
        // The newest play is announced politely.
        onNodeWithContentDescription("Kip plays 3 and 3 on the right end", useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun a_thinking_seat_says_so() = runComposeUiTest {
        val thinking = DominoesStore.DominoesThinking(1, TimeSource.Monotonic.markNow(), 500, 150)
        setContent { Table(uiState(toAct = 1) { copy(thinking = thinking) }) }
        onNodeWithContentDescription("Kip, 4 tiles, 71 points, thinking").assertExists()
        onNodeWithContentDescription("Mo, 3 tiles, 58 points").assertExists()
    }

    @Test
    fun at_200_percent_type_the_plates_wrap_and_the_mat_shrinks() = runComposeUiTest {
        setContent { Table(uiState(), fontScale = 2f) }
        val plates = onNodeWithTag(DominoesScreenTags.OpponentRow).getUnclippedBoundsInRoot()
        val rail = onNodeWithTag(DominoesScreenTags.Rail).getUnclippedBoundsInRoot()
        val mat = onNodeWithTag(DominoesScreenTags.Mat).getUnclippedBoundsInRoot()
        val actions = onNodeWithTag(DominoesScreenTags.Actions).getUnclippedBoundsInRoot()
        assertTrue(plates.bottom - plates.top > 48.dp, "the plates wrapped: ${plates.bottom - plates.top}")
        // Rows stay stacked from the top: the rail under the plates, the mat under the rail.
        assertTrue(rail.top == plates.bottom && mat.top == rail.bottom, "plates $plates, rail $rail, mat $mat")
        assertTrue(mat.bottom - mat.top < 324.dp, "the mat gave way: ${mat.bottom - mat.top}")
        assertTrue(actions.bottom <= 568.dp + 0.5.dp, "the actions stay on screen: $actions")
    }

    @Composable
    private fun Table(state: DominoesStore.State, fontScale: Float = 1f) {
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(300.dp, 568.dp)) { DominoesScreen(state = state, onIntent = {}) }
            }
        }
    }
}
