package ge.yet.game.fallingblocks.ui.screen.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.fallingblocks.component.game.FallingBlocksComponent
import ge.yet.game.fallingblocks.domain.model.Board
import ge.yet.game.fallingblocks.generated.resources.MR
import ge.yet.game.fallingblocks.generated.resources.fallingblocks_board_description
import ge.yet.game.fallingblocks.ui.board.BoardGeometry
import ge.yet.game.fallingblocks.ui.board.LedgerBoard
import ge.yet.game.fallingblocks.ui.board.MarginGap
import ge.yet.game.fallingblocks.ui.board.MarginWidth
import ge.yet.game.fallingblocks.ui.board.MetronomeMargin
import ge.yet.game.fallingblocks.ui.board.FallingBlocksBoardEffects
import ge.yet.game.fallingblocks.ui.input.GestureEvent
import ge.yet.game.fallingblocks.ui.input.fallingBlocksGestures
import ge.yet.game.fallingblocks.ui.motion.rememberFallingBlocksMotionPolicy
import ge.yet.game.fallingblocks.ui.tutorial.TutorialOverlay
import dev.icerock.moko.resources.compose.stringResource

internal object FallingBlocksTestTags {
    const val Board = "falling_blocks_board"
    const val Preview = "falling_blocks_preview"
    const val PreviewPiece = "falling_blocks_preview_piece"
    const val Effects = "falling_blocks_effects"
}

@Composable
internal fun FallingBlocksScreen(
    component: FallingBlocksComponent,
    modifier: Modifier = Modifier,
) {
    val model by component.model.subscribeAsState()
    val state = model.game
    val motion = rememberFallingBlocksMotionPolicy()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (model.loading || state == null) {
            CircularProgressIndicator()
            return@BoxWithConstraints
        }

        // The metronome margin takes a 10 dp column 8 dp before the well.
        val marginSpace = MarginWidth + MarginGap
        val geometry = BoardGeometry.fit(
            viewportWidth = (maxWidth - marginSpace).value.coerceAtLeast(1f),
            viewportHeight = maxHeight.value,
            edgeInset = 24f,
            supportReserve = if (maxHeight < 700.dp) 48f else 64f,
            maxBoardWidth = 340f,
        )
        val boardWidth = geometry.width.dp
        val boardHeight = geometry.height.dp
        val cellSize = boardWidth / Board.WIDTH
        val description = stringResource(
            MR.strings.fallingblocks_board_description,
            state.score,
            state.level,
            state.lines,
        )

        val tutorialProgress = model.tutorialProgress
        // The board's portrait layout: the margin column and the well, with the
        // next piece and the line count on one row under the well.
        Column(horizontalAlignment = Alignment.Start) {
            Row(verticalAlignment = Alignment.Top) {
                MetronomeMargin(
                    level = state.level,
                    step = state.active.origin.y,
                    modifier = Modifier.size(MarginWidth, boardHeight),
                )
                Spacer(Modifier.width(MarginGap))
                Box(Modifier.size(boardWidth, boardHeight)) {
                    FallingBlocksBoardEffects(
                        event = model.visualEvent,
                        motionPolicy = motion,
                        active = model.active,
                        modifier = Modifier
                            .fillMaxSize()
                            .fallingBlocksGestures(
                                enabled = model.active && model.tutorialProgress?.complete != true,
                                cellSize = cellSize,
                            ) { event ->
                                when (event) {
                                    GestureEvent.Rotate -> component.rotate()
                                    is GestureEvent.MoveHorizontal -> component.move(event.cells)
                                    is GestureEvent.SoftDrop -> component.softDrop(event.cells)
                                    GestureEvent.HardDrop -> component.hardDrop()
                                }
                            }
                            .testTag(FallingBlocksTestTags.Board)
                            .semantics { contentDescription = description },
                    ) {
                        LedgerBoard(
                            state = state,
                            spatialEffectsEnabled = motion.spatialMotionEnabled,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (tutorialProgress != null) {
                        TutorialOverlay(
                            progress = tutorialProgress,
                            reducedMotion = !motion.spatialMotionEnabled,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            NextAndLinesRow(
                next = if (tutorialProgress != null) null else state.preview.firstOrNull(),
                lines = state.lines,
                modifier = Modifier
                    .padding(start = marginSpace, top = 8.dp)
                    .width(boardWidth),
            )
        }
    }
}
