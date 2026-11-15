package ge.yet.game.fallingblocks.ui.screen.game

import ge.yet.game.fallingblocks.ui.board.MarginGap
import ge.yet.game.fallingblocks.ui.board.MarginWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import ge.yet.game.fallingblocks.component.game.FallingBlocksComponent
import ge.yet.game.fallingblocks.component.game.FallingBlocksVisualEvent
import ge.yet.game.fallingblocks.domain.model.Cell
import ge.yet.game.fallingblocks.domain.model.Tetromino
import ge.yet.game.fallingblocks.domain.engine.DefaultFallingBlocksEngine
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FallingBlocksScreenTest {
    @Test
    fun `board is centred with the margin and next and lines sit under the well`() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(400.dp, 800.dp).testTag("falling_blocks_test_host")) {
                    FallingBlocksScreen(FakeComponent())
                }
            }
        }

        val bounds = onNodeWithTag(FallingBlocksTestTags.Board).getUnclippedBoundsInRoot()
        val host = onNodeWithTag("falling_blocks_test_host").getUnclippedBoundsInRoot()
        // The margin column and the well are centred together, so the well sits
        // half the margin's width (10 dp + 8 dp gap) right of centre.
        val marginSpace = (MarginWidth + MarginGap).value
        assertEquals(
            ((host.left + host.right) / 2).value + marginSpace / 2f,
            ((bounds.left + bounds.right) / 2).value,
            absoluteTolerance = 0.5f,
        )
        // The Next and lines row sits under the well, inside its width.
        val preview = onNodeWithTag(FallingBlocksTestTags.Preview).getUnclippedBoundsInRoot()
        val lines = onNodeWithTag(LinesTag).getUnclippedBoundsInRoot()
        assertTrue(preview.top >= bounds.bottom, "next sits under the well")
        assertTrue(lines.top >= bounds.bottom, "lines sit under the well")
        assertTrue(preview.left >= bounds.left - 0.5.dp && lines.right <= bounds.right + 0.5.dp)
        onNodeWithText("NEXT").assertExists()
        // Score and level belong to the host top bar, not the viewport.
        onNodeWithText("Score").assertDoesNotExist()
        onNodeWithTag("falling_blocks_level").assertDoesNotExist()
        onNodeWithText("Hold").assertDoesNotExist()
    }

    @Test
    fun `visual event mounts one board effect layer`() = runComposeUiTest {
        setContent {
            FunfolioTheme(darkTheme = true) {
                Box(Modifier.size(400.dp, 800.dp)) {
                    FallingBlocksScreen(
                        FakeComponent(
                            visualEvent = FallingBlocksVisualEvent.HardDrop(
                                id = 1,
                                type = Tetromino.I,
                                from = listOf(Cell(3, 3)),
                                to = listOf(Cell(3, 20)),
                            ),
                        ),
                    )
                }
            }
        }

        onAllNodesWithTag(FallingBlocksTestTags.Effects).assertCountEquals(1)
    }
}

private class FakeComponent(
    visualEvent: FallingBlocksVisualEvent? = null,
) : FallingBlocksComponent {
    override val model: Value<FallingBlocksComponent.Model> = MutableValue(
        FallingBlocksComponent.Model(
            game = DefaultFallingBlocksEngine.initial(seed = 1L, runId = 1L),
            loading = false,
            tutorialSeen = true,
            tutorialProgress = null,
            bestScore = 0L,
            active = true,
            visualEvent = visualEvent,
        ),
    )

    override fun rotate() = Unit
    override fun move(cells: Int) = Unit
    override fun softDrop(cells: Int) = Unit
    override fun hardDrop() = Unit
    override fun revive() = Unit
    override fun newGame() = Unit
}
