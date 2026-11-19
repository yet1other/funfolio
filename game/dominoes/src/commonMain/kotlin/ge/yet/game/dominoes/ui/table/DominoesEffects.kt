package ge.yet.game.dominoes.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.uikit.game.ParticleCanvas
import ge.yet.game.uikit.game.ParticleField
import ge.yet.game.uikit.game.popup.PlacedPopupLayout
import ge.yet.game.uikit.game.popup.PopupBias
import ge.yet.game.uikit.game.popup.PopupPlacer
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.MaxReducedFadeMillis
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.AnthropicSans
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/** Words the effects layer shows, resolved by the caller from moko strings. */
@Immutable
internal data class EffectLabels(val domino: String, val blocked: String, val match: String, val points: String)

private enum class FlightKind { PLAY, DRAW_YOURS, DRAW_SEAT }

private data class Flight(
    val kind: FlightKind,
    val tile: Tile?,
    val from: Rect,
    val to: Rect,
    /** The table tile lies across (it turns 90° on its way). */
    val lying: Boolean,
    val first: Int,
    val second: Int,
)

private data class TablePopup(val id: Long, val text: String, val tier: PopupTier, val anchor: Offset, val bias: PopupBias) {
    val key: String get() = "dominoes_popup_$id"
}

/**
 * The motion layer over the whole table, in the screen's pixels: tiles in
 * flight (a play slides to its end and turns, `snap` 160 + `drop` 180; a draw
 * slides from the boneyard and flips, `drop` 180 + `tap` 80; a fade of 120 ms
 * in reduced motion), the lifted drag preview, paper flecks through one
 * [ParticleField] and the tiered popups through the shared [PopupPlacer].
 * [event] is already de-duplicated, so a recreated table plays nothing again.
 * The XL punch moves only the mat, through [punch].
 */
@Composable
internal fun DominoesTableEffects(
    event: DominoesVisualEvent?,
    record: DominoesRecord,
    anchors: TableAnchors,
    motion: TableMotion,
    colors: DominoesColors,
    labels: EffectLabels,
    reducedMotion: Boolean,
    punch: Animatable<Float, *>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val cache = remember(density) { TilePathCache(density) }
    val placer = remember { PopupPlacer() }
    val popups = remember { mutableStateListOf<TablePopup>() }
    val flecks = remember { ParticleField() }
    val slide = remember { Animatable(1f) }
    val settle = remember { Animatable(1f) }
    val flip = remember { Animatable(1f) }
    var flight by remember { mutableStateOf<Flight?>(null) }
    val fleckColors = listOf(TerracottaBrand, colors.mark, if (colors.isDark) Ivory else WarmSand)

    LaunchedEffect(event?.id, reducedMotion) {
        flight = null
        motion.flyingTableTile = null
        motion.flyingHandTile = null
        slide.snapTo(1f); settle.snapTo(1f); flip.snapTo(1f)
        if (event is DominoesVisualEvent.Played) motion.flyingTableTile = event.placement.tile
        // The table is measured on this frame (a first frame, or a new tile's slot); anchors are read on the next.
        if (event != null) withFrameMillis { }
        when (event) {
            is DominoesVisualEvent.Played -> {
                val placement = event.placement
                val laid = anchors.layout?.tiles?.firstOrNull { it.placement.tile == placement.tile }
                if (laid == null) {
                    motion.flyingTableTile = null
                    return@LaunchedEffect
                }
                val to = anchors.matRect(laid.rect, density)
                val from = if (placement.seat == DominoesRecord.HUMAN) {
                    anchors.handTiles[placement.tile] ?: Rect(anchors.hand.center, 1f)
                } else {
                    anchors.plates[placement.seat]?.center?.let { Rect(it - Offset(5.5f, 11f) * density, Size(11f, 22f) * density) }
                        ?: Rect(Offset(anchors.mat.center.x, anchors.mat.top), 1f)
                }
                val lying = !laid.upright
                flight = Flight(FlightKind.PLAY, placement.tile, from, to, lying, laid.first, laid.second)
                motion.flyingTableTile = placement.tile
                slide.snapTo(0f)
                settle.snapTo(0f)
                if (reducedMotion) {
                    slide.animateTo(1f, MotionTokens.Snap.spec(true))
                } else {
                    slide.animateTo(1f, MotionTokens.Snap.spec(false))
                    settle.animateTo(1f, MotionTokens.Drop.spec(false))
                }
                motion.flyingTableTile = null
                flight = null
            }
            is DominoesVisualEvent.Drew -> {
                val yours = event.seat == DominoesRecord.HUMAN && event.tile != null
                if (!yours && reducedMotion) return@LaunchedEffect
                if (yours) motion.flyingHandTile = event.tile
                val from = anchors.boneyard.let { Rect(it.left + 12f * density, it.center.y - 10f * density, it.left + 22f * density, it.center.y + 10f * density) }
                val to = if (yours) {
                    anchors.handTiles[event.tile] ?: anchors.hand
                } else {
                    anchors.plates[event.seat]?.center?.let { Rect(it - Offset(2.5f, 5f) * density, Size(5f, 10f) * density) } ?: return@LaunchedEffect
                }
                val tile = event.tile
                flight = Flight(if (yours) FlightKind.DRAW_YOURS else FlightKind.DRAW_SEAT, tile, from, to, false, tile?.high ?: 0, tile?.low ?: 0)
                slide.snapTo(0f)
                flip.snapTo(0f)
                if (reducedMotion) {
                    slide.animateTo(1f, MotionTokens.Drop.spec(true))
                    flip.snapTo(1f)
                } else {
                    slide.animateTo(1f, MotionTokens.Drop.spec(false))
                    if (yours) flip.animateTo(1f, tween(MotionTokens.Tap.durationMillis * 2, easing = LinearEasing)) else flip.snapTo(1f)
                }
                motion.flyingHandTile = null
                flight = null
            }
            is DominoesVisualEvent.Domino -> {
                val laid = anchors.layout?.tiles?.lastOrNull()
                val at = laid?.let { anchors.matRect(it.rect, density).center } ?: anchors.mat.center
                if (!reducedMotion) {
                    withFrameMillis { now -> flecks.emit(at, PopupTier.M.particles, fleckColors, now, speedPx = 220f * density) }
                }
                val anchor = if (event.seat == DominoesRecord.HUMAN) anchors.hand.center else anchors.plates[event.seat]?.center ?: anchors.hand.center
                val bias = if (event.seat == DominoesRecord.HUMAN) PopupBias.Above else PopupBias.Below
                popups += TablePopup(event.id * 4, labels.domino, PopupTier.M, anchor, bias)
            }
            is DominoesVisualEvent.Blocked -> {
                popups += TablePopup(event.id * 4 + 1, labels.blocked, PopupTier.S, anchors.mat.center, PopupBias.Center)
            }
            is DominoesVisualEvent.RoundPoints -> {
                val score = record.match.scores.getOrElse(event.seat) { 0 }
                val rail = anchors.rail
                val inset = 8f * density
                val x = rail.left + inset + (rail.width - 2 * inset) * (score.toFloat() / record.match.target).coerceIn(0f, 1f)
                popups += TablePopup(event.id * 4 + 2, labels.points, PopupTier.L, Offset(x, rail.top + 9f * density), PopupBias.Below)
            }
            is DominoesVisualEvent.MatchWon -> {
                if (event.winner != DominoesRecord.HUMAN) return@LaunchedEffect
                val mat = anchors.mat
                popups += TablePopup(event.id * 4 + 3, labels.match, PopupTier.XL, Offset(mat.center.x, mat.top + mat.height * 0.4f), PopupBias.Center)
                if (!reducedMotion) {
                    withFrameMillis { now -> flecks.emit(mat.center, PopupTier.XL.particles, fleckColors, now, speedPx = 320f * density) }
                    punch.snapTo(0f)
                    punch.animateTo(1f, MotionTokens.Combo.spec(false, durationMillis = MotionTokens.Combo.maxDurationMillis))
                }
            }
            else -> Unit
        }
    }

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            flight?.let { drawFlight(it, slide.value, settle.value, flip.value, reducedMotion, colors, cache) }
            motion.dragTile?.let { tile ->
                val rect = anchors.handTiles[tile] ?: return@let
                val center = motion.dragAt - Offset(0f, DRAG_LIFT_DP * density)
                val w = rect.width * DRAG_SCALE
                val h = rect.height * DRAG_SCALE
                drawFaceTile(Rect(center - Offset(w / 2f, h / 2f), Size(w, h)), upright = true, tile.high, tile.low, colors, cache)
            }
        }
        ParticleCanvas(flecks, Modifier.fillMaxSize())
        PlacedPopupLayout(
            placer = placer,
            boundsInViewport = Rect.Zero,
            anchorOf = { key -> popups.firstOrNull { it.key == key }?.let { it.anchor to it.bias } },
            modifier = Modifier.fillMaxSize(),
        ) {
            for (popup in popups) {
                key(popup.id) {
                    Box(Modifier.layoutId(popup.key)) {
                        PopupLabel(popup, colors, reducedMotion) {
                            placer.release(popup.key)
                            popups.remove(popup)
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawFlight(f: Flight, t: Float, settle: Float, flip: Float, reduced: Boolean, colors: DominoesColors, cache: TilePathCache) {
    when (f.kind) {
        FlightKind.PLAY -> {
            // The flight draws the tile standing (as in the hand) and turns it as it goes.
            val endW = if (f.lying) f.to.height else f.to.width
            val endH = if (f.lying) f.to.width else f.to.height
            val top = if (f.lying) f.second else f.first
            val bottom = if (f.lying) f.first else f.second
            if (reduced) {
                val rect = Rect(f.to.center - Offset(endW / 2f, endH / 2f), Size(endW, endH))
                withTileTransform(f.to.center, if (f.lying) 90f else 0f, 1f) {
                    drawFaceTile(rect, upright = true, top, bottom, colors, cache, fill = colors.lastTint, alpha = t)
                }
                return
            }
            val center = lerp(f.from.center, f.to.center, t)
            val w = lerpF(f.from.width, endW, t)
            val h = lerpF(f.from.height, endH, t)
            val landing = if (t >= 1f) 1f + LAND_SCALE * (1f - settle) else 1f
            val rect = Rect(center - Offset(w / 2f, h / 2f), Size(w, h))
            withTileTransform(center, if (f.lying) 90f * t else 0f, 1f) {
                scale(landing, landing, pivot = center) {
                    drawFaceTile(rect, upright = true, top, bottom, colors, cache, fill = if (t >= 1f) colors.lastTint else colors.face)
                }
            }
        }
        FlightKind.DRAW_YOURS, FlightKind.DRAW_SEAT -> {
            if (reduced) {
                if (f.kind == FlightKind.DRAW_YOURS) drawFaceTile(f.to, upright = true, f.first, f.second, colors, cache, alpha = t)
                return
            }
            val center = lerp(f.from.center, f.to.center, t)
            val w = lerpF(f.from.width, f.to.width, t)
            val h = lerpF(f.from.height, f.to.height, t)
            val rect = Rect(center - Offset(w / 2f, h / 2f), Size(w, h))
            if (f.kind == FlightKind.DRAW_SEAT || t < 1f || flip <= 0f) {
                drawFaceDownTile(rect, colors, cache)
                return
            }
            // The flip at the hand: the back folds away (first half), the face opens (second half).
            val squeeze = abs(cos(flip * PI.toFloat())).coerceAtLeast(0.05f)
            withTileTransform(rect.center, 0f, squeeze) {
                if (flip < 0.5f) drawFaceDownTile(rect, colors, cache) else drawFaceTile(rect, upright = true, f.first, f.second, colors, cache)
            }
        }
    }
}

/**
 * The canvas popups: S is a sans 600 label on a pill (WarmSand, dark Dark400);
 * M is serif in ink on a plate; L and XL are serif Terracotta on a plate
 * (Ivory, dark Dark150), and XL carries the tally strokes. Popups keep their
 * size at large type, as the table does.
 */
@Composable
private fun PopupLabel(popup: TablePopup, colors: DominoesColors, reducedMotion: Boolean, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val risePx = with(density) { popup.tier.rise.toPx() }
    LaunchedEffect(popup.id) {
        val duration = if (reducedMotion) MaxReducedFadeMillis * 3 else popup.tier.durationMillis
        progress.animateTo(1f, tween(duration, easing = LinearEasing))
        onFinished()
    }
    val small = popup.tier == PopupTier.S
    val fontSize = (popup.tier.fontSize.value / density.fontScale).sp
    val ink = if (colors.isDark) Ivory else AnthropicNearBlack
    val style = TextStyle(
        fontFamily = if (small) AnthropicSans else AnthropicSerif,
        fontWeight = if (small) FontWeight.SemiBold else FontWeight.Normal,
        fontSize = fontSize,
        lineHeight = fontSize * 1.15f,
        color = if (popup.tier == PopupTier.L || popup.tier == PopupTier.XL) colors.popupAccent else ink,
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clearAndSetSemantics { }
            .graphicsLayer {
                val t = progress.value
                alpha = if (t > 0.7f) (1f - t) / 0.3f else 1f
                if (!reducedMotion) {
                    translationY = -risePx * t
                    val peak = popup.tier.overshoot
                    val s = if (t < 0.2f) 1f + (peak - 1f) * FunfolioEasing.Overshoot.transform(t / 0.2f) else peak - (peak - 1f) * ((t - 0.2f) / 0.8f).coerceAtMost(1f)
                    scaleX = s
                    scaleY = s
                }
            },
    ) {
        Text(
            text = popup.text,
            style = style,
            maxLines = 1,
            modifier = Modifier
                .background(if (small) colors.popupPill else colors.popupPlate, RoundedCornerShape(if (small) 50 else 10))
                .padding(horizontal = if (small) 11.dp else 8.dp, vertical = if (small) 4.dp else 2.dp),
        )
        if (popup.tier == PopupTier.XL) {
            // The tally: four strokes and the slash across them.
            Canvas(Modifier.padding(top = 2.dp).size(52.dp, 12.dp)) {
                val u = size.width / 52f
                val path = Path().apply {
                    for (x in listOf(4f, 14f, 24f, 34f)) { moveTo((x + 5f) * u, 1f * u); lineTo((x + 5f) * u, 11f * u) }
                    moveTo(5f * u, 10f * u); lineTo(47f * u, 2f * u)
                }
                drawPath(path, colors.popupAccent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

private fun lerp(a: Offset, b: Offset, t: Float): Offset = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private const val DRAG_LIFT_DP = 40f
private const val DRAG_SCALE = 1.06f
private const val LAND_SCALE = 0.08f
