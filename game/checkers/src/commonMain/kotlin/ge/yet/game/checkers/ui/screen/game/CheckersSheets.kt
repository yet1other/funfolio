package ge.yet.game.checkers.ui.screen.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.component.game.store.CheckersStore.CheckersDraft
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersPly
import ge.yet.game.checkers.domain.model.CheckersSideChoice
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_black
import ge.yet.game.checkers.generated.resources.checkers_level_title
import ge.yet.game.checkers.generated.resources.checkers_mode_ai
import ge.yet.game.checkers.generated.resources.checkers_mode_title
import ge.yet.game.checkers.generated.resources.checkers_mode_two_players
import ge.yet.game.checkers.generated.resources.checkers_moves_empty
import ge.yet.game.checkers.generated.resources.checkers_moves_row
import ge.yet.game.checkers.generated.resources.checkers_moves_row_black
import ge.yet.game.checkers.generated.resources.checkers_moves_row_white
import ge.yet.game.checkers.generated.resources.checkers_moves_title
import ge.yet.game.checkers.generated.resources.checkers_new_game
import ge.yet.game.checkers.generated.resources.checkers_resign
import ge.yet.game.checkers.generated.resources.checkers_side_random
import ge.yet.game.checkers.generated.resources.checkers_side_title
import ge.yet.game.checkers.generated.resources.checkers_start
import ge.yet.game.checkers.generated.resources.checkers_white
import ge.yet.game.checkers.ui.common.levelRes
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.button.SecondaryWarmSandButton
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.TabularFigures
import ge.yet.game.uikit.theme.TerracottaBrand

internal object CheckersSheetTags {
    const val NewGame = "checkers_new_game_sheet"
    const val Start = "checkers_start"
    const val Moves = "checkers_moves_sheet"
}

/** Mode, level and side, then Start. Resign appears while an AI game is in progress. */
@Composable
internal fun NewGameSheet(
    draft: CheckersDraft,
    canResign: Boolean,
    onDraft: (CheckersDraft) -> Unit,
    onStart: () -> Unit,
    onResign: () -> Unit,
    onDismiss: () -> Unit,
) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(CheckersSheetTags.NewGame),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(MR.strings.checkers_new_game),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Section(stringResource(MR.strings.checkers_mode_title)) {
                ChoiceRow(
                    options = listOf(CheckersMode.AI, CheckersMode.TWO_PLAYERS),
                    selected = draft.mode,
                    label = {
                        stringResource(if (it == CheckersMode.AI) MR.strings.checkers_mode_ai else MR.strings.checkers_mode_two_players)
                    },
                    onSelect = { onDraft(draft.copy(mode = it)) },
                )
            }
            if (draft.mode == CheckersMode.AI) {
                Section(stringResource(MR.strings.checkers_level_title)) {
                    ChoiceFlow(
                        options = CheckersAiLevel.entries,
                        selected = draft.level,
                        label = { "${it.number} ${stringResource(levelRes(it))}" },
                        onSelect = { onDraft(draft.copy(level = it)) },
                    )
                }
                Section(stringResource(MR.strings.checkers_side_title)) {
                    ChoiceRow(
                        options = CheckersSideChoice.entries,
                        selected = draft.side,
                        label = {
                            stringResource(
                                when (it) {
                                    CheckersSideChoice.WHITE -> MR.strings.checkers_white
                                    CheckersSideChoice.BLACK -> MR.strings.checkers_black
                                    CheckersSideChoice.RANDOM -> MR.strings.checkers_side_random
                                },
                            )
                        },
                        onSelect = { onDraft(draft.copy(side = it)) },
                    )
                }
            }
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.checkers_start),
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().testTag(CheckersSheetTags.Start),
            )
            if (canResign) {
                SecondaryWarmSandButton(
                    text = stringResource(MR.strings.checkers_resign),
                    onClick = onResign,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/** A row of single-choice paper tiles sharing the width evenly; each is at least 48 dp and announces its selection. */
@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            ChoiceTile(label(option), option == selected, { onSelect(option) }, Modifier.weight(1f))
        }
    }
}

/**
 * Single-choice tiles at their own one-line width that wrap onto the next line
 * instead of squeezing a label onto two lines ("1 Novice" stays whole).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceFlow(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            ChoiceTile(label(option), option == selected, { onSelect(option) }, Modifier.widthIn(min = 48.dp))
        }
    }
}

@Composable
private fun ChoiceTile(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .background(if (isSelected) scheme.primaryContainer else scheme.surfaceVariant, shape)
            .border(if (isSelected) 2.dp else 0.dp, if (isSelected) scheme.primary else scheme.surfaceVariant, shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** A move number with White's and Black's plies; either side can be missing (a game started with Black to move, or the newest move). */
internal data class MoveRow(val number: Int, val white: CheckersPly?, val black: CheckersPly?)

internal fun moveRows(plies: List<CheckersPly>): List<MoveRow> {
    val rows = mutableListOf<MoveRow>()
    for (ply in plies) {
        val last = rows.lastOrNull()
        if (ply.color == CheckersColor.BLACK && last != null && last.black == null) {
            rows[rows.lastIndex] = last.copy(black = ply)
        } else if (ply.color == CheckersColor.WHITE) {
            rows += MoveRow(rows.size + 1, white = ply, black = null)
        } else {
            rows += MoveRow(rows.size + 1, white = null, black = ply)
        }
    }
    return rows
}

/**
 * The full move list as a score sheet: a large sheet to almost full height with
 * a fixed title and header row (#, White, Black), then one row per move number
 * that scrolls inside. Tabular figures, fixed columns, a thin rule between rows
 * and a light zebra fill; the newest ply is semibold with a Terracotta mark on
 * its row, and the sheet opens scrolled to it. At large type the three columns
 * stay and long entries wrap in their cell; only a cell narrower than 72 dp
 * falls back to one ply per line.
 */
@Composable
internal fun MoveListSheet(plies: List<CheckersPly>, onDismiss: () -> Unit) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        MoveTable(plies, Modifier.fillMaxWidth().fillMaxHeight(MOVE_SHEET_HEIGHT))
    }
}

/** The sheet's content: the fixed title and header over the scrolling rows. */
@Composable
internal fun MoveTable(plies: List<CheckersPly>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.testTag(CheckersSheetTags.Moves),
    ) {
        Text(
            text = stringResource(MR.strings.checkers_moves_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = SheetGutter).padding(top = 8.dp, bottom = 12.dp).semantics { heading() },
        )
        if (plies.isEmpty()) {
            Text(
                text = stringResource(MR.strings.checkers_moves_empty),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = SheetGutter),
            )
            return@Column
        }
        val rows = remember(plies) { moveRows(plies) }
        val newest = plies.last().index
        val white = stringResource(MR.strings.checkers_white)
        val black = stringResource(MR.strings.checkers_black)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val columns = moveColumns(maxWidth, LocalDensity.current.fontScale)
            val numberWidth = columns.number
            val cellWidth = columns.cell
            val oneColumn = columns.oneColumn
            val list = rememberLazyListState()
            LaunchedEffect(plies.size) { list.scrollToItem(if (oneColumn) plies.lastIndex else rows.lastIndex) }
            Column(Modifier.fillMaxSize()) {
                if (!oneColumn) MoveHeader(numberWidth, white, black)
                LazyColumn(state = list, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (oneColumn) {
                        itemsIndexed(plies) { index, ply ->
                            val number = if (ply.color == CheckersColor.WHITE) "${ply.index / 2 + 1}." else "${ply.index / 2 + 1}…"
                            MoveRowLayout(zebra = index % 2 == 1, current = ply.index == newest) {
                                MoveCell("$number ${ply.move.notation}", ply.index == newest, Modifier.weight(1f))
                            }
                        }
                    } else {
                        itemsIndexed(rows) { index, row ->
                            val description = rowDescription(row)
                            MoveRowLayout(
                                zebra = index % 2 == 1,
                                current = row.white?.index == newest || row.black?.index == newest,
                                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                            ) {
                                MoveNumber(row.number, Modifier.width(numberWidth))
                                MoveCell(row.white?.move?.notation ?: "…", row.white?.index == newest, Modifier.width(cellWidth))
                                MoveCell(row.black?.move?.notation.orEmpty(), row.black?.index == newest, Modifier.width(cellWidth))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Fixed column widths: the number column grows with the type (to 2×), White and Black share the rest. */
internal data class MoveColumns(val number: Dp, val cell: Dp) {
    /** One ply per line only when a White or Black cell would be narrower than 72 dp. */
    val oneColumn: Boolean get() = cell < MinCellWidth
}

internal fun moveColumns(width: Dp, fontScale: Float): MoveColumns {
    val number = (NumberColumn * fontScale).coerceIn(NumberColumn, NumberColumn * 2)
    return MoveColumns(number = number, cell = (width - SheetGutter * 2 - number) / 2)
}

@Composable
private fun rowDescription(row: MoveRow): String = when {
    row.white != null && row.black != null -> stringResource(MR.strings.checkers_moves_row, row.number, row.white.move.notation, row.black.move.notation)
    row.white != null -> stringResource(MR.strings.checkers_moves_row_white, row.number, row.white.move.notation)
    else -> stringResource(MR.strings.checkers_moves_row_black, row.number, row.black?.move?.notation.orEmpty())
}

/** The fixed header: #, White, Black, over a rule. Each row describes itself, so the header is not read. */
@Composable
private fun MoveHeader(numberWidth: Dp, white: String, black: String) {
    val style = MaterialTheme.typography.labelLarge
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val rule = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { }
            .drawBehind { drawLine(rule, Offset(0f, size.height), Offset(size.width, size.height), RuleWidth.toPx()) }
            .padding(horizontal = SheetGutter, vertical = 6.dp),
    ) {
        Text("#", style = style, color = ink, modifier = Modifier.width(numberWidth))
        Text(white, style = style, color = ink, modifier = Modifier.weight(1f).padding(end = 4.dp))
        Text(black, style = style, color = ink, modifier = Modifier.weight(1f).padding(end = 4.dp))
    }
}

/** One table row: zebra fill on every other row, a thin rule under it and a Terracotta mark on the current one. */
@Composable
private fun MoveRowLayout(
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
                drawLine(rule, Offset(0f, size.height), Offset(size.width, size.height), RuleWidth.toPx())
                if (current) drawRect(TerracottaBrand, size = Size(CurrentMarkWidth.toPx(), size.height))
            }
            .heightIn(min = 40.dp)
            .padding(horizontal = SheetGutter, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
        content = content,
    )
}

@Composable
private fun MoveNumber(number: Int, modifier: Modifier) {
    Text(
        text = "$number.",
        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFigures),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun MoveCell(text: String, current: Boolean, modifier: Modifier) {
    Text(
        // A long capture wraps after a colon ("c3:e5:" / "g3"), never inside a square.
        text = text.replace(":", ":\u200B"),
        style = MaterialTheme.typography.bodyLarge.copy(
            fontFeatureSettings = TabularFigures,
            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(end = 4.dp),
    )
}

/** The sheet opens to almost the full height. */
private const val MOVE_SHEET_HEIGHT = 0.94f
private val SheetGutter = 20.dp
private val NumberColumn = 36.dp
private val MinCellWidth = 72.dp
private val RuleWidth = 1.dp
private val CurrentMarkWidth = 3.dp
