package ge.yet.game.fallingblocks.ui.screen.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.fallingblocks.domain.engine.cells
import ge.yet.game.fallingblocks.domain.model.ActivePiece
import ge.yet.game.fallingblocks.domain.model.Cell
import ge.yet.game.fallingblocks.domain.model.Rotation
import ge.yet.game.fallingblocks.domain.model.Tetromino
import ge.yet.game.fallingblocks.generated.resources.MR
import ge.yet.game.fallingblocks.generated.resources.fallingblocks_lines_label
import ge.yet.game.fallingblocks.generated.resources.fallingblocks_next_label
import ge.yet.game.fallingblocks.ui.board.pieceColorId
import ge.yet.game.uikit.game.themedPieceColor
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.TabularFigures

/** One square of the small next-piece preview. */
internal val NextCell = 9.dp
private val NextGap = 1.5.dp

/**
 * The row under the well, as on the Falling Blocks board: the NEXT overline
 * with the coming piece drawn as small squares on the start side, and the
 * line count on the end side.
 */
@Composable
internal fun NextAndLinesRow(
    next: Tetromino?,
    lines: Int,
    modifier: Modifier = Modifier,
) {
    val label = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp, lineHeight = 12.sp)
    val nextLabel = stringResource(MR.strings.fallingblocks_next_label)
    val linesLabel = stringResource(MR.strings.fallingblocks_lines_label)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .testTag(FallingBlocksTestTags.Preview)
                .semantics(mergeDescendants = true) { contentDescription = nextLabel },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(nextLabel.uppercase(), style = label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            NextPiece(next)
        }
        Text(
            text = "${linesLabel.uppercase()} $lines",
            style = label.copy(fontFeatureSettings = TabularFigures),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(LinesTag),
        )
    }
}

@Composable
private fun NextPiece(piece: Tetromino?) {
    val isDark = LocalFunfolioColors.current.isDark
    // Room for the widest piece (4 × 2 cells) so the row never jumps.
    Canvas(
        Modifier
            .size(width = NextCell * 4 + NextGap * 3, height = NextCell * 2 + NextGap)
            .testTag(FallingBlocksTestTags.PreviewPiece)
            .clearAndSetSemantics { },
    ) {
        if (piece == null) return@Canvas
        val cells = ActivePiece(piece, Rotation.SPAWN, Cell(0, 0)).cells()
        val minX = cells.minOf { it.x }
        val minY = cells.minOf { it.y }
        val cell = NextCell.toPx()
        val step = cell + NextGap.toPx()
        val colour = themedPieceColor(piece.pieceColorId(), isDark)
        cells.forEach { c ->
            drawRoundRect(
                color = colour,
                topLeft = Offset((c.x - minX) * step, (c.y - minY) * step),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }
    }
}

internal const val LinesTag = "falling_blocks_lines"
