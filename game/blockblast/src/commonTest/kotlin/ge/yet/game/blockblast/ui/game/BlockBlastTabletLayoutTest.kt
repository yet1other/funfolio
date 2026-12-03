package ge.yet.game.blockblast.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import ge.yet.game.blockblast.component.game.GameComponent
import ge.yet.game.blockblast.component.tray.PieceTrayComponent
import ge.yet.game.blockblast.component.tray.TraySelection
import ge.yet.game.blockblast.component.tray.TraySlotComponent
import ge.yet.game.blockblast.domain.model.GameState
import ge.yet.game.blockblast.domain.model.Piece
import ge.yet.game.blockblast.domain.model.Polyomino
import ge.yet.game.blockblast.domain.model.Position
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class BlockBlastTabletLayoutTest {
    @Test
    fun on_a_landscape_tablet_a_piece_is_dragged_up_from_the_tray_under_the_board() = runComposeUiTest {
        val component = FakeGameComponent()
        setContent {
            FunfolioTheme {
                Box(Modifier.requiredSize(1000.dp, 700.dp).testTag("host")) { BlockBlastGameContent(component) }
            }
        }
        waitForIdle()

        onNodeWithTag("host").performTouchInput {
            // The first of three slots of the 560 dp tray, at the bottom under the centred board.
            val start = Offset(width / 2f - 176.dp.toPx(), height - 84.dp.toPx())
            down(start)
            moveTo(start - Offset(0f, 40.dp.toPx()))
            moveTo(Offset(width / 2f, 300.dp.toPx()))
            up()
        }
        waitForIdle()

        assertEquals(listOf(7L), component.placed)
    }

    private class FakeGameComponent : GameComponent {
        private val piece = Piece(pieceId = 7L, shape = Polyomino("dot", listOf(Position(0, 0))), colorId = 1)
        val placed = mutableListOf<Long>()

        override val model: Value<GameComponent.Model> =
            MutableValue(GameComponent.Model(GameState(currentPieces = listOf(piece))))
        override val tutorialSeen = MutableStateFlow(true)
        override val pieceTray = object : PieceTrayComponent {
            override val slots: Value<List<TraySlotComponent>> = MutableValue(
                listOf(
                    object : TraySlotComponent {
                        override val piece = this@FakeGameComponent.piece
                        override val spawnIndex = 0
                        override val isSelected = MutableValue(false)
                        override val canFit = MutableValue(true)
                        override fun onTap() = Unit
                    },
                ),
            )
            override val selection = MutableValue(TraySelection.NONE)
            override fun clearSelection() = Unit
        }

        override fun onCellClicked(pieceId: Long, x: Int, y: Int) { placed += pieceId }
        override fun onReviveClicked() = Unit
        override fun onTutorialSeen() = Unit
        override fun handleBack() = false
    }
}
