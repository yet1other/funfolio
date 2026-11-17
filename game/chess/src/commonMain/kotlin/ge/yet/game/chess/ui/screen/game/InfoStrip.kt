package ge.yet.game.chess.ui.screen.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.domain.model.ChessPly
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_all_moves
import ge.yet.game.chess.generated.resources.chess_captured_description
import ge.yet.game.chess.generated.resources.chess_check_label
import ge.yet.game.chess.generated.resources.chess_material_lead
import ge.yet.game.chess.generated.resources.chess_moves_empty
import ge.yet.game.chess.generated.resources.chess_moves_strip_description
import ge.yet.game.chess.generated.resources.chess_nothing_captured
import ge.yet.game.chess.ui.board.ChessBoardColors
import ge.yet.game.chess.ui.common.ChessChromeColors
import ge.yet.game.chess.ui.common.pieceRes
import ge.yet.game.chess.ui.piece.PieceStrokes
import ge.yet.game.chess.ui.piece.drawChessPiece
import ge.yet.game.uikit.components.modifier.focusRing
import ge.yet.game.uikit.components.modifier.pressIn
import ge.yet.game.uikit.components.result.cappedScoreStyle
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.TabularFigures

/** Canvas `.row`: 8 dp above and below, 12 dp at the sides, 12.5 sp. */
internal val PlayerRowPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
private val RowTextSize = 12.5.sp

/**
 * One player's row: the turn tab, the captured pieces as 16 dp icons and the
 * right-aligned material difference. The side to move has the filled
 * Terracotta tab; the other side the NearBlack (dark: DarkSurface) one. While
 * the AI thinks its tab says "Thinking" and a finite bar fills over the level's
 * maximum think time.
 */
@Composable
internal fun PlayerRow(
    label: String,
    active: Boolean,
    inCheck: Boolean,
    thinkingId: Long?,
    thinkingMillis: Long,
    captured: List<ChessPiece>,
    materialLead: Int,
    owner: String,
    boardColors: ChessBoardColors,
    chrome: ChessChromeColors,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PlayerRowPadding,
    /** The last capture by this side: (event id, pawns gained) for the tier S "+n" popup by the tray. */
    gain: Pair<Long, Int>? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TurnTab(label = label, active = active, live = thinkingId != null, chrome = chrome)
        if (inCheck) {
            Text(
                text = stringResource(MR.strings.chess_check_label),
                style = TextStyle(fontSize = RowTextSize, fontWeight = FontWeight.Bold),
                color = chrome.check,
                maxLines = 1,
            )
        }
        if (thinkingId != null) ThinkBar(thinkingId, thinkingMillis, chrome, Modifier.width(48.dp))
        CapturedTray(owner = owner, captured = captured, colors = boardColors, modifier = Modifier.weight(1f))
        if (gain != null) MaterialGainPopup(id = gain.first, pawns = gain.second, chrome = chrome)
        Text(
            text = if (materialLead > 0) stringResource(MR.strings.chess_material_lead, materialLead) else "0",
            style = cappedScoreStyle(
                TextStyle(
                    fontSize = RowTextSize,
                    fontWeight = if (materialLead > 0) FontWeight.SemiBold else FontWeight.Normal,
                    fontFeatureSettings = TabularFigures,
                ),
            ),
            color = if (materialLead > 0) chrome.ink else chrome.secondaryInk,
            maxLines = 1,
        )
    }
}

/** The canvas `.tab`: 11 sp semibold, 4 × 9 dp padding, 8 dp corners, always filled. */
@Composable
internal fun TurnTab(label: String, active: Boolean, live: Boolean, chrome: ChessChromeColors, modifier: Modifier = Modifier) {
    Text(
        text = label,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = if (active) chrome.activeTabInk else chrome.idleTabInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(if (active) chrome.activeTab else chrome.idleTab, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .semantics {
                selected = active
                if (live) liveRegion = LiveRegionMode.Polite
            },
    )
}

/** A determinate 4 dp bar that fills over the think time once; it never loops. */
@Composable
private fun ThinkBar(id: Long, millis: Long, chrome: ChessChromeColors, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    val fill = remember(id) { Animatable(0f) }
    LaunchedEffect(id) {
        fill.animateTo(1f, tween(millis.toInt().coerceAtLeast(1), easing = LinearEasing))
    }
    Canvas(modifier.height(4.dp).clearAndSetSemantics { }) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(chrome.button, cornerRadius = radius)
        // Reduced motion keeps the bar: it is progress, not movement; it only steps less often.
        val value = if (reduced) (fill.value * 4).toInt() / 4f else fill.value
        drawRoundRect(chrome.accent, size = size.copy(width = size.width * value), cornerRadius = radius)
    }
}

/** The pieces this side has taken, as 16 dp icons 1 dp apart, in capture order. */
@Composable
private fun CapturedTray(owner: String, captured: List<ChessPiece>, colors: ChessBoardColors, modifier: Modifier = Modifier) {
    val names = captured.map { stringResource(pieceRes(it.type)) }
    val description = stringResource(
        MR.strings.chess_captured_description,
        owner,
        if (names.isEmpty()) stringResource(MR.strings.chess_nothing_captured) else names.joinToString(", "),
    )
    val density = LocalDensity.current
    val pieceDp = 16.dp
    val strokes = remember(density.density, colors) {
        PieceStrokes(with(density) { pieceDp.toPx() }, density.density, colors)
    }
    Canvas(
        modifier = modifier
            .height(pieceDp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        if (captured.isEmpty()) return@Canvas
        val sizePx = pieceDp.toPx()
        val natural = sizePx + 1.dp.toPx()
        // Pieces overlap only when a long tray would not fit the row.
        val step = if (captured.size < 2) natural else minOf(natural, (size.width - sizePx) / (captured.size - 1))
        captured.forEachIndexed { index, piece ->
            drawChessPiece(piece, Offset(index * step, 0f), sizePx, colors, strokes)
        }
    }
}

/** Spoken summary of the last plies, shared by the strip and the landscape list. */
@Composable
private fun movesDescription(plies: List<ChessPly>): String {
    val summary = if (plies.isEmpty()) {
        stringResource(MR.strings.chess_moves_empty)
    } else {
        plies.takeLast(4).joinToString(" ") { if (it.index % 2 == 0) "${it.index / 2 + 1}. ${it.san}" else it.san }
    }
    return stringResource(MR.strings.chess_moves_strip_description, summary)
}

private val MoveTextStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = TabularFigures)

/**
 * The move strip: the last full move pairs on one line in tabular figures,
 * move numbers in the secondary ink, the newest ply semibold, and a
 * right-aligned "All moves" that opens the full list.
 */
@Composable
internal fun MoveStrip(
    plies: List<ChessPly>,
    note: String?,
    chrome: ChessChromeColors,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = movesDescription(plies)
    Column(modifier = modifier.fillMaxWidth()) {
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 2.dp, bottom = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .strip(chrome)
                .clickable(onClick = onOpen)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = description
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (plies.isEmpty()) {
                Text(
                    text = stringResource(MR.strings.chess_moves_empty),
                    style = MoveTextStyle,
                    color = chrome.secondaryInk,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            } else {
                LastPairs(plies, chrome, Modifier.weight(1f))
            }
            Text(
                text = stringResource(MR.strings.chess_all_moves),
                style = MoveTextStyle.copy(fontWeight = FontWeight.SemiBold),
                color = chrome.accent,
                maxLines = 1,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
    }
}

/** Ivory with a BorderCream outline, or Dark150 with a top hairline only in dark mode. 8 dp corners. */
internal fun Modifier.strip(chrome: ChessChromeColors): Modifier {
    val shape = RoundedCornerShape(8.dp)
    return if (chrome.isDark) {
        background(chrome.strip, shape).drawBehind {
            val r = 8.dp.toPx()
            drawLine(chrome.stripLine, Offset(r, 0.5f), Offset(size.width - r, 0.5f), 1.dp.toPx())
        }
    } else {
        background(chrome.strip, shape).border(1.dp, chrome.stripLine, shape)
    }
}

/** One token of the strip: a move number or a ply. */
private data class MoveToken(val text: String, val number: Boolean, val newest: Boolean)

/**
 * The last two move pairs ("4. Nc3 Nf6 5. Nf3 d5"), 10 dp apart. Whole pairs
 * drop from the left when the line is too narrow, so the newest ply always shows.
 */
@Composable
private fun LastPairs(plies: List<ChessPly>, chrome: ChessChromeColors, modifier: Modifier = Modifier) {
    val firstPly = ((plies.last().index / 2) - 1).coerceAtLeast(0) * 2
    val newest = plies.last().index
    val tokens = buildList {
        plies.filter { it.index >= firstPly }.forEach { ply ->
            if (ply.index % 2 == 0) add(MoveToken("${ply.index / 2 + 1}.", number = true, newest = false))
            add(MoveToken(ply.san, number = false, newest = ply.index == newest))
        }
    }
    Layout(
        modifier = modifier,
        content = {
            tokens.forEach { token ->
                Text(
                    text = token.text,
                    style = if (token.newest) MoveTextStyle.copy(fontWeight = FontWeight.SemiBold) else MoveTextStyle,
                    color = if (token.number) chrome.moveNumberInk else chrome.ink,
                    maxLines = 1,
                )
            }
        },
    ) { measurables, constraints ->
        val gap = 10.dp.roundToPx()
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        // Pairs start at move numbers (or at the first token); drop whole pairs until the rest fits.
        val starts = tokens.indices.filter { it == 0 || tokens[it].number }
        fun widthFrom(start: Int) = placeables.drop(start).sumOf { it.width } + gap * (placeables.size - start - 1)
        val start = starts.firstOrNull { widthFrom(it) <= constraints.maxWidth } ?: starts.last()
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(constraints.maxWidth, height) {
            var x = 0
            for (i in start until placeables.size) {
                placeables[i].placeRelative(x, (height - placeables[i].height) / 2)
                x += placeables[i].width + gap
            }
        }
    }
}

/** The landscape move list: the whole game in a 22 dp number column and two ply columns, newest at the bottom. */
@Composable
internal fun MoveListBox(plies: List<ChessPly>, chrome: ChessChromeColors, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val description = movesDescription(plies)
    val scroll = rememberScrollState()
    LaunchedEffect(plies.size, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .strip(chrome)
            .clickable(onClick = onOpen)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = description
            }
            .padding(8.dp),
    ) {
        if (plies.isEmpty()) {
            Text(stringResource(MR.strings.chess_moves_empty), style = MoveTextStyle, color = chrome.secondaryInk)
        }
        Column(Modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val newest = plies.lastOrNull()?.index
            plies.chunked(2).forEachIndexed { index, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${index + 1}.", style = MoveTextStyle, color = chrome.moveNumberInk, modifier = Modifier.width(22.dp), maxLines = 1)
                    pair.forEach { ply ->
                        Text(
                            text = ply.san,
                            style = if (ply.index == newest) MoveTextStyle.copy(fontWeight = FontWeight.SemiBold) else MoveTextStyle,
                            color = chrome.ink,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

/** The canvas action row: 44 dp buttons 8 dp apart, 10 dp above and below, 12 dp at the sides. */
@Composable
internal fun ActionRow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ActionRowPadding,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

internal val ActionRowPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
private val ActionHeight = 44.dp
private val ActionShape = RoundedCornerShape(14.dp)

/** A secondary action: 44 dp, 14 dp corners, 13 sp semibold, WarmSand (dark #252523), press-in and focus ring. */
@Composable
internal fun ChessActionButton(
    label: String,
    onClick: () -> Unit,
    chrome: ChessChromeColors,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val source = remember { MutableInteractionSource() }
    val ink = if (enabled) chrome.ink else chrome.ink.copy(alpha = 0.38f)
    Row(
        modifier = modifier
            .heightIn(min = ActionHeight)
            .pressIn(source)
            .focusRing(source, ActionShape)
            .background(chrome.button.copy(alpha = if (enabled) 1f else 0.6f), ActionShape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** One overflow entry. */
internal data class OverflowItem(val label: String, val onClick: () -> Unit)

/** The square 44 dp "⋯" button and its menu. */
@Composable
internal fun OverflowActionButton(description: String, items: List<OverflowItem>, chrome: ChessChromeColors, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    Box(modifier) {
        Box(
            modifier = Modifier
                .size(ActionHeight)
                .pressIn(source)
                .focusRing(source, ActionShape)
                .background(chrome.button, ActionShape)
                .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = { open = true })
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            // Three dots, the canvas "⋯", drawn so the glyph does not depend on the platform font.
            Canvas(Modifier.size(width = 16.dp, height = 4.dp)) {
                val r = 1.75.dp.toPx()
                for (i in 0 until 3) drawCircle(chrome.ink, r, Offset(r + i * (size.width - 2 * r) / 2f, size.height / 2f))
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = if (chrome.isDark) chrome.button else chrome.strip,
            shape = RoundedCornerShape(14.dp),
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label, style = TextStyle(fontSize = 15.sp), color = chrome.ink) },
                    onClick = {
                        open = false
                        item.onClick()
                    },
                )
            }
        }
    }
}

/** The tier S "+n" material popup next to the tray, never on the board: a serif label on a chip; it rises and fades once. */
@Composable
private fun MaterialGainPopup(id: Long, pawns: Int, chrome: ChessChromeColors) {
    val reduced = rememberReducedMotion()
    val progress = remember(id) { Animatable(0f) }
    LaunchedEffect(id) {
        progress.animateTo(1f, tween(PopupTier.S.durationMillis, easing = LinearEasing))
    }
    if (progress.value >= 1f) return
    val density = LocalDensity.current
    val rise = with(density) { PopupTier.S.rise.toPx() }
    Text(
        text = "+$pawns",
        style = TextStyle(fontFamily = AnthropicSerif, fontSize = PopupTier.S.fontSize),
        color = chrome.ink,
        modifier = Modifier
            .clearAndSetSemantics { }
            .graphicsLayer {
                val t = progress.value
                alpha = if (t > 0.6f) (1f - t) / 0.4f else 1f
                if (!reduced) translationY = -rise * t
            }
            .background(chrome.chip, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp),
    )
}
