package ge.yet.game.uikit.components.scoresheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.TabularFigures
import ge.yet.game.uikit.theme.TerracottaBrand

/**
 * A two-sided game's move list as a score sheet: a fixed title and header row
 * (#, [firstLabel], [secondLabel]), then one row per move number that scrolls
 * inside. Tabular figures, fixed columns, a thin rule between rows and a light
 * zebra fill; the newest ply is semibold with a Terracotta mark on its row,
 * and the list opens scrolled to it. At large type the three columns stay and
 * long entries wrap in their cell (a capture wraps after a colon, never inside
 * a square); only a cell narrower than 72 dp falls back to one ply per line.
 *
 * Each row is read as [rowDescription]; the header is not read.
 */
@Composable
fun ScoreSheet(
    title: String,
    emptyText: String,
    firstLabel: String,
    secondLabel: String,
    plies: List<ScoreSheetPly>,
    rowDescription: @Composable (ScoreSheetRow) -> String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(horizontal = ScoreSheetGutter)
                .padding(top = 8.dp, bottom = 12.dp)
                .semantics { heading() },
        )
        if (plies.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = ScoreSheetGutter),
            )
        } else {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val columns = scoreSheetColumns(maxWidth, LocalDensity.current.fontScale)
                Column(Modifier.fillMaxSize()) {
                    if (!columns.oneColumn) ScoreHeader(columns.number, firstLabel, secondLabel)
                    ScoreRows(
                        plies = plies,
                        columns = columns,
                        rowDescription = rowDescription,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreRows(
    plies: List<ScoreSheetPly>,
    columns: ScoreSheetColumns,
    rowDescription: @Composable (ScoreSheetRow) -> String,
    modifier: Modifier = Modifier,
) {
    val rows = remember(plies) { scoreSheetRows(plies) }
    val newest = plies.last().index
    val list = rememberLazyListState()
    LaunchedEffect(plies.size, columns.oneColumn) {
        list.scrollToItem(if (columns.oneColumn) plies.lastIndex else rows.lastIndex)
    }
    LazyColumn(state = list, modifier = modifier) {
        if (columns.oneColumn) {
            itemsIndexed(plies) { index, ply ->
                val number = ply.index / 2 + 1
                ScoreRowLayout(zebra = index % 2 == 1, current = ply.index == newest) {
                    ScoreCell(
                        text = if (ply.first) "$number. ${ply.notation}" else "$number… ${ply.notation}",
                        current = ply.index == newest,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            itemsIndexed(rows) { index, row ->
                val description = rowDescription(row)
                ScoreRowLayout(
                    zebra = index % 2 == 1,
                    current = row.first?.index == newest || row.second?.index == newest,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                ) {
                    ScoreNumber(row.number, Modifier.width(columns.number))
                    ScoreCell(row.first?.notation ?: "…", row.first?.index == newest, Modifier.width(columns.cell))
                    ScoreCell(row.second?.notation.orEmpty(), row.second?.index == newest, Modifier.width(columns.cell))
                }
            }
        }
    }
}

/** The fixed header: #, first side, second side, over a rule. Each row describes itself, so the header is not read. */
@Composable
private fun ScoreHeader(numberWidth: Dp, firstLabel: String, secondLabel: String, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelLarge
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val rule = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { }
            .drawBehind { drawRule(rule) }
            .padding(horizontal = ScoreSheetGutter, vertical = 6.dp),
    ) {
        Text("#", style = style, color = ink, modifier = Modifier.width(numberWidth))
        Text(firstLabel, style = style, color = ink, modifier = Modifier.weight(1f).padding(end = 4.dp))
        Text(secondLabel, style = style, color = ink, modifier = Modifier.weight(1f).padding(end = 4.dp))
    }
}

/** One table row: zebra fill on every other row, a thin rule under it and a Terracotta mark on the current one. */
@Composable
private fun ScoreRowLayout(
    zebra: Boolean,
    current: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val fill = if (zebra) LocalFunfolioColors.current.stateOverlay else Color.Transparent
    val rule = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(fill)
            .drawBehind {
                drawRule(rule)
                if (current) drawRect(TerracottaBrand, size = Size(CurrentMarkWidth.toPx(), size.height))
            }
            .heightIn(min = 40.dp)
            .padding(horizontal = ScoreSheetGutter, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
        content = content,
    )
}

@Composable
private fun ScoreNumber(number: Int, modifier: Modifier = Modifier) {
    Text(
        text = "$number.",
        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFigures),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun ScoreCell(text: String, current: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = text.replace(":", ":​"),
        style = MaterialTheme.typography.bodyLarge.copy(
            fontFeatureSettings = TabularFigures,
            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(end = 4.dp),
    )
}

private fun DrawScope.drawRule(color: Color) =
    drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), RuleWidth.toPx())

private val RuleWidth = 1.dp
private val CurrentMarkWidth = 3.dp
