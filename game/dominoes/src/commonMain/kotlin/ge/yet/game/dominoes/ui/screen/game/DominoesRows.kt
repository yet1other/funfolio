package ge.yet.game.dominoes.ui.screen.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.dominoes.component.game.store.DominoesStore.DominoesThinking
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_more
import ge.yet.game.dominoes.generated.resources.dominoes_more_tiles
import ge.yet.game.dominoes.generated.resources.dominoes_pass
import ge.yet.game.dominoes.generated.resources.dominoes_thinking
import ge.yet.game.dominoes.ui.common.MoreDots
import ge.yet.game.dominoes.ui.table.DominoesColors
import ge.yet.game.dominoes.ui.table.TableAnchors
import ge.yet.game.dominoes.ui.table.TableMotion
import ge.yet.game.dominoes.ui.table.TilePathCache
import ge.yet.game.dominoes.ui.table.drawCornerTicks
import ge.yet.game.dominoes.ui.table.drawFaceDownTile
import ge.yet.game.dominoes.ui.table.drawFaceTile
import ge.yet.game.dominoes.ui.table.seatMark
import ge.yet.game.dominoes.ui.table.withTileTransform
import ge.yet.game.uikit.components.button.PaperIconButton
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.game.drawPieceMark
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import ge.yet.game.uikit.theme.TabularFigures
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min

/** Plate text: 12 sp, tabular figures. */
private val PlateText = TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontFeatureSettings = TabularFigures)

/** One opponent's plate: its seat, what it shows and how it reads aloud. */
internal data class SeatPlateModel(
    val seat: Int,
    val name: String,
    val score: Int,
    val tiles: Int,
    /** The hand turned face up after a block; null while it is hidden. */
    val faceUp: List<Tile>?,
    val acting: Boolean,
    val thinking: DominoesThinking?,
    val passing: Boolean,
    val description: String,
)

/**
 * The opponent row: up to three plates in the Left / Top / Right slots, each
 * `(B − 12) / 3` wide with 6 dp gaps. At large type the plates wrap to two
 * lines and the row grows (the mat gives way).
 */
@Composable
internal fun OpponentRow(
    plates: List<Pair<Int, SeatPlateModel>>,
    colors: DominoesColors,
    anchors: TableAnchors,
    event: DominoesVisualEvent?,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = OPPONENT_ROW_DP.dp).padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (slot in 0..2) {
            val plate = plates.firstOrNull { it.first == slot }?.second
            if (plate == null) {
                Spacer(Modifier.weight(1f))
            } else {
                SeatPlate(
                    plate, colors, event, reducedMotion,
                    Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { anchors.plates[plate.seat] = it.boundsInRoot() },
                )
            }
        }
    }
}

/**
 * A seat plate: Ivory with a 1 dp OliveGray outline (dark DarkSurface with
 * `edgeLight`), md corners; the seat's `PieceMark` disc, name and match score;
 * then the hand as face-down 5 × 10 tiles (up to 7, then "+n") and the count,
 * "Thinking" with its determinate bar, or "Pass". The seat to act has a 2 dp
 * mark-ink outline.
 */
@Composable
internal fun SeatPlate(
    model: SeatPlateModel,
    colors: DominoesColors,
    event: DominoesVisualEvent?,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(FunfolioShapeTokens.md)
    val border = when {
        model.acting -> Modifier.border(2.dp, colors.mark, shape)
        colors.plateOutline != null -> Modifier.border(1.dp, colors.plateOutline, shape)
        else -> Modifier
    }
    val passAlpha = remember { Animatable(1f) }
    LaunchedEffect(model.passing, reducedMotion) {
        if (model.passing && !reducedMotion) {
            passAlpha.snapTo(0f)
            passAlpha.animateTo(1f, MotionTokens.Tap.spec(false))
        } else {
            passAlpha.snapTo(1f)
        }
    }
    val reveal = remember { Animatable(1f) }
    LaunchedEffect(event?.id, reducedMotion) {
        if (event is DominoesVisualEvent.Blocked) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, MotionTokens.Clear.spec(reducedMotion))
        }
    }
    Column(
        modifier = modifier
            .background(colors.plate, shape)
            .then(border)
            .drawBehind {
                colors.plateEdge?.let { edge ->
                    val inset = 10.dp.toPx()
                    drawLine(edge, Offset(inset, 0.5.dp.toPx()), Offset(size.width - inset, 0.5.dp.toPx()), 1.dp.toPx())
                }
            }
            .clearAndSetSemantics { contentDescription = model.description }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Canvas(Modifier.size(16.dp)) {
                drawCircle(colors.plateText, size.minDimension / 2f - 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                drawPieceMark(seatMark(model.seat), center, 20.dp.toPx(), colors.plateText)
            }
            Text(
                text = model.name,
                style = PlateText.copy(fontWeight = FontWeight.SemiBold),
                color = colors.plateText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(model.score.toString(), style = PlateText, color = colors.secondaryText, maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 12.dp), contentAlignment = Alignment.CenterStart) {
            when {
                model.passing -> Text(
                    stringResource(MR.strings.dominoes_pass),
                    style = PlateText.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.plateText,
                    modifier = Modifier.graphicsLayer { alpha = passAlpha.value },
                )
                model.thinking != null -> Text(
                    stringResource(MR.strings.dominoes_thinking),
                    style = PlateText.copy(fontSize = 11.sp),
                    color = colors.secondaryText,
                )
                else -> MiniHand(model, colors, reveal.value, reducedMotion)
            }
        }
        model.thinking?.let { ThinkingBar(it, colors) }
    }
}

/** Up to 7 tiles of 5 × 10 dp, 3 dp apart, then "+n", and the count at the end. */
@Composable
private fun MiniHand(model: SeatPlateModel, colors: DominoesColors, reveal: Float, reducedMotion: Boolean) {
    val density = LocalDensity.current.density
    val cache = remember(density) { TilePathCache(density) }
    val shown = min(model.tiles, MAX_MINIS)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Canvas(Modifier.size((shown * 8 - 3).coerceAtLeast(0).dp, 10.dp)) {
            for (k in 0 until shown) {
                val rect = Rect(Offset(k * 8.dp.toPx(), 0f), Size(5.dp.toPx(), 10.dp.toPx()))
                val tile = model.faceUp?.getOrNull(k)
                if (tile == null) {
                    drawFaceDownTile(rect, colors, cache)
                } else if (reducedMotion) {
                    drawFaceDownTile(rect, colors, cache, alpha = 1f - reveal)
                    drawFaceTile(rect, upright = true, tile.high, tile.low, colors, cache, alpha = reveal)
                } else {
                    // The flip: the back folds away, the face opens (clear 280).
                    val squeeze = abs(cos(reveal * PI.toFloat())).coerceAtLeast(0.05f)
                    withTileTransform(rect.center, 0f, squeeze) {
                        if (reveal < 0.5f) drawFaceDownTile(rect, colors, cache) else drawFaceTile(rect, upright = true, tile.high, tile.low, colors, cache)
                    }
                }
            }
        }
        if (model.tiles > MAX_MINIS) {
            Text(stringResource(MR.strings.dominoes_more_tiles, model.tiles - MAX_MINIS), style = PlateText.copy(fontSize = 11.sp), color = colors.secondaryText)
        }
        Spacer(Modifier.weight(1f))
        Text(model.tiles.toString(), style = PlateText.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = colors.plateText)
    }
}

/**
 * The 2 dp determinate bar under "Thinking": it fills once from the turn's start
 * over the seat's minimum think time and holds full until the play. No loop.
 */
@Composable
private fun ThinkingBar(thinking: DominoesThinking, colors: DominoesColors) {
    val progress = remember(thinking) { Animatable(0f) }
    LaunchedEffect(thinking) {
        val total = thinking.minimumMillis.coerceAtLeast(1)
        val elapsed = thinking.startedAt.elapsedNow().inWholeMilliseconds.coerceIn(0, total)
        progress.snapTo(elapsed.toFloat() / total)
        progress.animateTo(1f, tween((total - elapsed).toInt(), easing = LinearEasing))
    }
    Canvas(Modifier.fillMaxWidth().height(2.dp)) {
        drawRect(colors.mark.copy(alpha = 0.2f))
        drawRect(colors.mark, size = Size(size.width * progress.value, size.height))
    }
}

/** The note line (24 dp): "Your turn", "No match: draw", "Kip passes"; refusals and no-match in the refused colour. */
@Composable
internal fun NoteLine(text: String, emphasis: Boolean, error: Boolean, colors: DominoesColors, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().heightIn(min = NOTE_ROW_DP.dp).padding(horizontal = 2.dp), contentAlignment = Alignment.CenterStart) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (emphasis) FontWeight.SemiBold else FontWeight.Normal),
            color = when {
                error -> MaterialTheme.colorScheme.error
                emphasis -> colors.refused
                else -> colors.secondaryText
            },
        )
    }
}

/** How the hand is laid: tile size, gap, rows and the row's height (brief "Hand overflow"). */
internal data class HandGeometry(val tileWidth: Float, val tileHeight: Float, val gap: Float, val perRow: Int, val rows: Int, val height: Float) {
    companion object {
        fun of(count: Int, widthDp: Float, landscape: Boolean, heightDp: Float = Float.MAX_VALUE): HandGeometry {
            if (landscape) return landscape(count, widthDp, heightDp)
            if (count <= 7) return HandGeometry(36f, 72f, 6f, count.coerceAtLeast(1), 1, HAND_ROW_DP)
            if (count <= 9) return HandGeometry(28f, 56f, 4f, count, 1, HAND_ROW_DP)
            // Ten or more: rows of 28 × 56 (narrower only if a row would not fit the board).
            val rows = if (count <= 18) 2 else 3
            val perRow = ceil(count / rows.toFloat()).toInt()
            val width = min(28f, (widthDp - (perRow - 1) * 4f) / perRow)
            return HandGeometry(width, 56f, 4f, perRow, rows, if (rows == 2) HAND_TWO_ROWS_DP else rows * 60f + 8f)
        }

        /**
         * Landscape follows the canvas, not the portrait overflow rule: the hand is one
         * row that fits the panel's [widthDp] and the height the other rows leave
         * ([heightDp]), so the actions stay on screen. Tiles are at most 36 × 72 and
         * keep their 1 : 2 shape. A second row is used only when one row would make the
         * tiles narrower than [MIN_LANDSCAPE_TILE_DP].
         */
        private fun landscape(count: Int, widthDp: Float, heightDp: Float): HandGeometry {
            val n = count.coerceAtLeast(1)
            val gap = 4f
            val pad = LANDSCAPE_HAND_PAD_DP
            fun tileWidth(rows: Int): Float {
                val perRow = ceil(n / rows.toFloat()).toInt()
                val byWidth = (widthDp - (perRow - 1) * gap) / perRow
                val byHeight = ((heightDp - 2 * pad - (rows - 1) * gap) / rows) / 2f
                return minOf(36f, byWidth, byHeight).coerceAtLeast(1f)
            }
            val rows = if (tileWidth(1) >= MIN_LANDSCAPE_TILE_DP || tileWidth(2) <= tileWidth(1)) 1 else 2
            val width = tileWidth(rows)
            val perRow = ceil(n / rows.toFloat()).toInt()
            return HandGeometry(width, 2 * width, gap, perRow, rows, rows * 2 * width + (rows - 1) * gap + 2 * pad)
        }
    }
}

/** Everything a hand tile needs to draw and describe itself. */
internal data class HandTileModel(val tile: Tile, val playable: Boolean, val selected: Boolean, val description: String)

/**
 * Your tiles, standing, centred. A tap selects (a second tap on a tile with one
 * legal end plays it); a drag lifts a preview that drops on a ringed end. The
 * selected tile lifts 8 dp with four corner ticks (`snap` 160). A refused tile
 * nudges 4 dp toward the line and back (`tap` 80, `snap` 160) inside a refused
 * outline. The hit area is the full tile, widened over the gaps.
 */
@Composable
internal fun HandRow(
    tiles: List<HandTileModel>,
    geometry: HandGeometry,
    colors: DominoesColors,
    interactive: Boolean,
    anchors: TableAnchors,
    motion: TableMotion,
    rootOrigin: () -> Offset,
    event: DominoesVisualEvent?,
    reducedMotion: Boolean,
    onSelect: (Tile) -> Unit,
    onDrop: (Tile, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val cache = remember(density) { TilePathCache(density) }
    // The gesture outlives a recomposition, and a drop reads the legal plays of the moment.
    val drop by rememberUpdatedState(onDrop)
    val nudge = remember { Animatable(0f) }
    var refusedTile by remember { mutableStateOf<Tile?>(null) }
    val outline = remember { Animatable(1f) }
    LaunchedEffect(event?.id, reducedMotion) {
        val refused = event as? DominoesVisualEvent.Refused ?: return@LaunchedEffect
        refusedTile = refused.tile
        outline.snapTo(0f)
        if (reducedMotion) {
            outline.animateTo(1f, MotionTokens.Merge.spec(true))
        } else {
            nudge.snapTo(0f)
            nudge.animateTo(1f, MotionTokens.Tap.spec(false))
            nudge.animateTo(0f, MotionTokens.Snap.spec(false))
            outline.animateTo(1f, MotionTokens.Merge.spec(false))
        }
        refusedTile = null
    }
    Box(modifier.fillMaxWidth().height(geometry.height.dp)) {
        val pitch = geometry.tileWidth + geometry.gap
        tiles.chunked(geometry.perRow).forEachIndexed { row, rowTiles ->
            val rowWidth = rowTiles.size * pitch - geometry.gap
            val top = HAND_PAD_DP + row * (geometry.tileHeight + geometry.gap)
            rowTiles.forEachIndexed { i, model ->
                // The hit area runs over half of each gap; the tile is drawn in its middle.
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = (-rowWidth / 2f + i * pitch + geometry.tileWidth / 2f).dp, y = (top - geometry.gap / 2f).dp)
                        .size((geometry.tileWidth + geometry.gap).dp, (geometry.tileHeight + geometry.gap).dp)
                        .onGloballyPositioned { coords ->
                            val bounds = coords.boundsInRoot().translate(-rootOrigin())
                            anchors.handTiles[model.tile] = bounds.deflate(geometry.gap / 2f * density)
                        }
                        .testTag("$HandTileTagPrefix${model.tile.code}")
                        .semantics {
                            contentDescription = model.description
                            role = Role.Button
                            onClick { onSelect(model.tile); true }
                        }
                        .handGestures(model.tile, interactive, anchors, motion, onSelect) { tile, at -> drop(tile, at) },
                ) {
                    HandTileCanvas(
                        model = model,
                        colors = colors,
                        cache = cache,
                        hidden = motion.flyingHandTile == model.tile,
                        dragged = motion.dragTile == model.tile,
                        nudge = if (refusedTile == model.tile) nudge.value else 0f,
                        refusal = if (refusedTile == model.tile) outline.value else 1f,
                        reducedMotion = reducedMotion,
                        gap = geometry.gap,
                    )
                }
            }
        }
    }
}

@Composable
private fun HandTileCanvas(
    model: HandTileModel,
    colors: DominoesColors,
    cache: TilePathCache,
    hidden: Boolean,
    dragged: Boolean,
    nudge: Float,
    refusal: Float,
    reducedMotion: Boolean,
    gap: Float,
) {
    val lift = remember { Animatable(0f) }
    LaunchedEffect(model.selected) {
        val target = if (model.selected) 1f else 0f
        if (reducedMotion) lift.snapTo(target) else lift.animateTo(target, MotionTokens.Snap.spec(false))
    }
    Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
        if (hidden) return@Canvas
        val inset = gap / 2f * density
        val up = (lift.value * SELECT_LIFT_DP + nudge * NUDGE_DP) * density
        val rect = Rect(inset, inset - up, size.width - inset, size.height - inset - up)
        drawFaceTile(rect, upright = true, model.tile.high, model.tile.low, colors, cache, alpha = if (dragged) 0.35f else 1f)
        if (model.selected && !dragged) drawCornerTicks(rect, colors.mark, cache)
        if (refusal < 1f) {
            val ring = rect.inflate(3f * density)
            drawRoundRect(
                colors.refused.copy(alpha = 1f - refusal * refusal),
                topLeft = ring.topLeft,
                size = ring.size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(7f * density),
                style = cache.refused,
            )
        }
    }
}

/** How far ahead a thrown tile lands: its speed at release times this. */
private const val THROW_SECONDS = 0.12f

/** Tap selects; a drag past the touch slop carries a lifted preview (drawn by the table overlay) to an end. */
private fun Modifier.handGestures(
    tile: Tile,
    interactive: Boolean,
    anchors: TableAnchors,
    motion: TableMotion,
    onSelect: (Tile) -> Unit,
    onDrop: (Tile, Offset) -> Unit,
): Modifier = this.then(
    Modifier.pointerInput(tile, interactive) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!interactive) return@awaitEachGesture
            val slop = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            if (slop == null) {
                val up = currentEvent.changes.firstOrNull { it.id == down.id }
                if (up == null || up.changedToUp()) onSelect(tile)
                return@awaitEachGesture
            }
            val origin = anchors.handTiles[tile]?.let { it.topLeft - Offset(size.width - it.width, size.height - it.height) / 2f } ?: Offset.Zero
            motion.dragTile = tile
            motion.dragAt = origin + slop.position
            val velocity = VelocityTracker()
            velocity.addPointerInputChange(down)
            velocity.addPointerInputChange(slop)
            val released = drag(slop.id) { change ->
                velocity.addPointerInputChange(change)
                motion.dragAt = origin + change.position
                change.consume()
            }
            // After a pause the up event clears the speed, so only a throw carries the tile on.
            currentEvent.changes.firstOrNull { it.id == slop.id }?.let(velocity::addPointerInputChange)
            val speed = velocity.calculateVelocity()
            val at = motion.dragAt + Offset(speed.x, speed.y) * THROW_SECONDS
            motion.dragTile = null
            if (released) onDrop(tile, at)
        }
    },
)

/**
 * The action row (52 dp): the boneyard (a face-down glyph and the count; it
 * draws when a draw is due), the primary Draw / Pass (Next round or New match
 * once a round or match is over) and ⋯ with New match and Rules.
 */
@Composable
internal fun ActionRow(
    boneyard: Int,
    boneyardDescription: String,
    canDraw: Boolean,
    primaryLabel: String,
    primaryEnabled: Boolean,
    onPrimary: () -> Unit,
    onDraw: () -> Unit,
    menu: List<Pair<String, () -> Unit>>,
    colors: DominoesColors,
    anchors: TableAnchors,
    rootOrigin: () -> Offset,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val cache = remember(density) { TilePathCache(density) }
    val draw by rememberUpdatedState(onDraw)
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = ACTION_ROW_DP.dp).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 72.dp)
                .heightIn(min = ActionSize)
                .background(colors.button, RoundedCornerShape(FunfolioShapeTokens.md))
                .onGloballyPositioned { anchors.boneyard = it.boundsInRoot().translate(-rootOrigin()) }
                .testTag(DominoesScreenTags.Boneyard)
                .clearAndSetSemantics {
                    contentDescription = boneyardDescription
                    if (canDraw) {
                        role = Role.Button
                        onClick { draw(); true }
                    }
                }
                .then(if (canDraw) Modifier.clickable { draw() } else Modifier)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(Modifier.size(10.dp, 20.dp)) { drawFaceDownTile(Rect(Offset.Zero, size), colors, cache) }
            Text(boneyard.toString(), style = PlateText.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
        }
        PrimaryTerracottaButton(
            text = primaryLabel,
            onClick = onPrimary,
            enabled = primaryEnabled,
            modifier = Modifier
                .weight(1f)
                .height(ActionSize)
                .onGloballyPositioned { anchors.primary = it.boundsInRoot().translate(-rootOrigin()) }
                .testTag(DominoesScreenTags.Primary),
        )
        Overflow(menu, colors)
    }
}

@Composable
private fun Overflow(items: List<Pair<String, () -> Unit>>, colors: DominoesColors) {
    var open by remember { mutableStateOf(false) }
    Box {
        PaperIconButton(
            icon = MoreDots,
            contentDescription = stringResource(MR.strings.dominoes_more),
            onClick = { open = true },
            modifier = Modifier.size(ActionSize).testTag(DominoesScreenTags.More),
        )
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = if (colors.isDark) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(FunfolioShapeTokens.md),
        ) {
            items.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(label, style = TextStyle(fontSize = 15.sp)) },
                    onClick = {
                        open = false
                        action()
                    },
                )
            }
        }
    }
}

internal const val HandTileTagPrefix = "dominoes_hand_"
internal const val OPPONENT_ROW_DP = 48f
internal const val NOTE_ROW_DP = 24f
internal const val HAND_ROW_DP = 92f
internal const val HAND_TWO_ROWS_DP = 124f
internal const val ACTION_ROW_DP = 52f
private const val HAND_PAD_DP = 10f
/** Room above a landscape hand for the 8 dp selection lift. */
internal const val LANDSCAPE_HAND_PAD_DP = 9f
/** Below this width a landscape hand wraps to a second row. */
internal const val MIN_LANDSCAPE_TILE_DP = 18f
private const val MAX_MINIS = 7
private const val SELECT_LIFT_DP = 8f
private const val NUDGE_DP = 4f
private val ActionSize: Dp = 44.dp
