package ge.yet.game.chess.ui.screen.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.domain.model.ChessPly
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_captured_description
import ge.yet.game.chess.generated.resources.chess_material_lead
import ge.yet.game.chess.generated.resources.chess_moves_empty
import ge.yet.game.chess.generated.resources.chess_moves_strip_description
import ge.yet.game.chess.generated.resources.chess_nothing_captured
import ge.yet.game.chess.generated.resources.chess_thinking
import ge.yet.game.chess.ui.board.ChessBoardColors
import ge.yet.game.chess.ui.common.pieceRes
import ge.yet.game.chess.ui.piece.PieceStrokes
import ge.yet.game.chess.ui.piece.drawChessPiece
import ge.yet.game.uikit.components.modifier.focusRing
import ge.yet.game.uikit.components.modifier.pressIn
import ge.yet.game.uikit.components.result.cappedScoreStyle
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.TabularFigures

/** The pressed turn tab, captured tray and material lead for one side. */
@Composable
internal fun PlayerRow(
    name: String,
    toMove: Boolean,
    thinkingId: Long?,
    thinkingMillis: Long,
    captured: List<ChessPiece>,
    materialLead: Int,
    colors: ChessBoardColors,
    modifier: Modifier = Modifier,
    /** The last capture by this side: (event id, pawns gained) for the tier S "+n" popup by the tray. */
    gain: Pair<Long, Int>? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TurnTab(name = name, toMove = toMove, thinkingId = thinkingId, thinkingMillis = thinkingMillis)
        CapturedTray(owner = name, captured = captured, colors = colors, modifier = Modifier.weight(1f))
        if (gain != null) MaterialGainPopup(id = gain.first, pawns = gain.second)
        if (materialLead > 0) {
            Text(
                text = stringResource(MR.strings.chess_material_lead, materialLead),
                style = cappedScoreStyle(MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TabularFigures)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/**
 * A tab that reads as pressed into the paper when its side is to move. While
 * the AI thinks it shows "Thinking" and a finite ink bar that fills over the
 * level's max think time; it never loops.
 */
@Composable
private fun TurnTab(name: String, toMove: Boolean, thinkingId: Long?, thinkingMillis: Long) {
    val scheme = MaterialTheme.colorScheme
    val paper = LocalFunfolioColors.current
    val shape = RoundedCornerShape(10.dp)
    val container = if (toMove) scheme.surfaceVariant else scheme.surface
    Column(
        modifier = Modifier
            .background(container, shape)
            .border(width = if (toMove) 1.5.dp else 1.dp, color = if (toMove) scheme.primary else scheme.outlineVariant, shape = shape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) { selected = toMove },
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (toMove) FontWeight.SemiBold else FontWeight.Normal),
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (thinkingId != null) {
            val reduced = rememberReducedMotion()
            val fill = remember(thinkingId) { Animatable(0f) }
            LaunchedEffect(thinkingId) {
                fill.animateTo(1f, tween(thinkingMillis.toInt().coerceAtLeast(1), easing = LinearEasing))
            }
            Text(
                text = stringResource(MR.strings.chess_thinking),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            val ink = scheme.onSurface
            val track = paper.stateOverlay
            Canvas(Modifier.width(56.dp).height(3.dp)) {
                drawRect(track)
                // Reduced motion keeps the bar: it is progress, not movement; it only steps less often.
                val value = if (reduced) (fill.value * 4).toInt() / 4f else fill.value
                drawRect(ink, size = size.copy(width = size.width * value))
            }
        }
    }
}

/** Small paper pieces this side has taken, in capture order. */
@Composable
private fun CapturedTray(owner: String, captured: List<ChessPiece>, colors: ChessBoardColors, modifier: Modifier = Modifier) {
    val names = captured.map { stringResource(pieceRes(it.type)) }
    val description = stringResource(
        MR.strings.chess_captured_description,
        owner,
        if (names.isEmpty()) stringResource(MR.strings.chess_nothing_captured) else names.joinToString(", "),
    )
    val density = LocalDensity.current
    val pieceDp = 18.dp
    val strokes = remember(density.density, colors) {
        PieceStrokes(with(density) { pieceDp.toPx() }, density.density, colors)
    }
    Canvas(
        modifier = modifier
            .height(pieceDp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        val sizePx = pieceDp.toPx()
        val step = sizePx * 0.62f
        captured.forEachIndexed { index, piece ->
            val x = index * step
            if (x + sizePx <= size.width) {
                drawChessPiece(piece, androidx.compose.ui.geometry.Offset(x, 0f), sizePx, colors, strokes)
            }
        }
    }
}

/** One line with the last six plies; a tap opens the full list in a sheet. */
@Composable
internal fun MoveStrip(plies: List<ChessPly>, note: String?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val last = plies.takeLast(6)
    val text = if (last.isEmpty()) {
        stringResource(MR.strings.chess_moves_empty)
    } else {
        last.joinToString("  ") { ply ->
            if (ply.index % 2 == 0) "${ply.index / 2 + 1}. ${ply.san}" else ply.san
        }
    }
    val description = stringResource(MR.strings.chess_moves_strip_description, text)
    Column(modifier = modifier.fillMaxWidth()) {
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 2.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 36.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                .clickable(onClick = onOpen)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = description
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularFigures),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Undo, Hint and New game. Labels are words, so no icon has to be invented.
 * The tiles share the row evenly and wrap to two lines rather than truncate,
 * so the row works from a 220 dp side column to a tablet.
 */
@Composable
internal fun ActionRow(
    undoLabel: String,
    hintLabel: String,
    newGameLabel: String,
    undoEnabled: Boolean,
    hintVisible: Boolean,
    hintEnabled: Boolean,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ActionTile(undoLabel, undoEnabled, onUndo, Modifier.weight(1f).fillMaxHeight())
        if (hintVisible) ActionTile(hintLabel, hintEnabled, onHint, Modifier.weight(1f).fillMaxHeight())
        ActionTile(newGameLabel, true, onNewGame, Modifier.weight(1f).fillMaxHeight())
    }
}

/** A secondary paper tile: WarmSand-family surface, md corners, press-in and focus ring, at least 48 dp tall. */
@Composable
private fun ActionTile(label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .pressIn(source)
            .focusRing(source, shape)
            .background(scheme.surfaceVariant.copy(alpha = if (enabled) 1f else 0.6f), shape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.38f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2,
        )
    }
}

/** The tier S "+n" material popup next to the tray, never on the board. It rises and fades once. */
@Composable
private fun MaterialGainPopup(id: Long, pawns: Int) {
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
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = PopupTier.S.fontSize),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clearAndSetSemantics { }
            .graphicsLayer {
                val t = progress.value
                alpha = if (t > 0.6f) (1f - t) / 0.4f else 1f
                if (!reduced) translationY = -rise * t
            }
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 1.dp),
    )
}
