package ge.yet.game.chess.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import ge.yet.game.chess.ui.common.ChessChromeColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import ge.yet.game.chess.component.game.ChessVisualEvent
import ge.yet.game.chess.domain.model.ChessEnd
import ge.yet.game.chess.domain.rules.ChessOutcome
import ge.yet.game.uikit.game.ParticleCanvas
import ge.yet.game.uikit.game.ParticleField
import ge.yet.game.uikit.game.popup.PlacedPopupLayout
import ge.yet.game.uikit.game.popup.PopupBias
import ge.yet.game.uikit.game.popup.PopupPlacer
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.MaxReducedFadeMillis
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.AnthropicSerif
import kotlin.math.sin

/** One popup on the board: its text, tier and anchor cell centre (viewport pixels). */
internal data class BoardPopup(val id: Long, val text: String, val tier: PopupTier, val anchor: Offset, val bias: PopupBias) {
    val key: String get() = "chess_popup_$id"
}

/** Words the effects layer shows; resolved by the caller from moko strings. */
internal data class EffectLabels(val check: String, val checkmate: String, val draw: String)

/**
 * The reward layer over the board: tiered popups through the shared
 * [PopupPlacer] (clamped 8 dp inside the board), paper flecks through one
 * [ParticleField], and the 6 dp XL punch of the board on checkmate. In reduced
 * motion popups only fade, flecks are not drawn and nothing punches.
 */
@Composable
internal fun ChessBoardEffects(
    event: ChessVisualEvent?,
    geometry: BoardGeometry,
    labels: EffectLabels,
    chrome: ChessChromeColors,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val placer = remember { PopupPlacer() }
    val popups = remember { mutableStateListOf<BoardPopup>() }
    val flecks = remember { ParticleField() }
    val punch = remember { Animatable(1f) }
    val density = LocalDensity.current
    val punchPx = with(density) { PopupTier.XL.punch.toPx() }
    val flecksColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.tertiary,
    )

    val played = rememberPlayedEvent()

    LaunchedEffect(event?.id) {
        val moved = event as? ChessVisualEvent.Moved ?: return@LaunchedEffect
        // A recreated board does not replay the last move's popups, flecks or punch.
        if (!played.claim(moved.id)) return@LaunchedEffect
        val to = geometry.cellCenter(moved.ply.move.to)
        if (moved.ply.captured != null && !reducedMotion) {
            withFrameMillis { now -> flecks.emit(to, PopupTier.M.particles, flecksColors, now, speedPx = geometry.cell * 4f) }
        }
        moved.ply.move.promotion?.let { type ->
            popups += BoardPopup(moved.id * 4, "=${type.san}", PopupTier.M, to, PopupBias.Above)
        }
        val end = moved.end
        val kingAnchor = moved.checkedKing?.let(geometry::cellCenter) ?: to
        when {
            end is ChessEnd.ByRule && end.outcome is ChessOutcome.Checkmate -> {
                // Canvas `mate`: centred across the board on the row next to the king, so the king stays visible.
                val king = moved.checkedKing?.let(geometry::cellRect)
                val topHalf = king == null || king.center.y < geometry.boardSize / 2f
                val y = when {
                    king == null -> geometry.boardRect.center.y
                    topHalf -> king.bottom
                    else -> king.top
                }
                val bias = if (topHalf) PopupBias.Below else PopupBias.Above
                popups += BoardPopup(moved.id * 4 + 1, labels.checkmate, PopupTier.XL, Offset(geometry.boardRect.center.x, y), bias)
                if (!reducedMotion) {
                    withFrameMillis { now -> flecks.emit(kingAnchor, PopupTier.XL.particles, flecksColors, now, speedPx = geometry.cell * 5f) }
                    punch.snapTo(0f)
                    punch.animateTo(1f, MotionTokens.Combo.spec(false, durationMillis = MotionTokens.Combo.maxDurationMillis))
                }
            }
            end != null -> popups += BoardPopup(moved.id * 4 + 2, labels.draw, PopupTier.M, geometry.boardRect.center, PopupBias.Center)
            moved.check -> popups += BoardPopup(moved.id * 4 + 3, labels.check, PopupTier.S, kingAnchor, PopupBias.Above)
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            // XL punch: one damped 6 dp shake of the board layer only.
            val t = punch.value
            if (t < 1f) translationX = sin(t * 3f * kotlin.math.PI.toFloat()) * punchPx * (1f - t)
        },
    ) {
        content()
        ParticleCanvas(flecks, Modifier.fillMaxSize())
        PlacedPopupLayout(
            placer = placer,
            boundsInViewport = geometry.boardRect,
            anchorOf = { key -> popups.firstOrNull { it.key == key }?.let { it.anchor to it.bias } },
            modifier = Modifier.fillMaxSize(),
        ) {
            for (popup in popups) {
                key(popup.id) {
                    Box(Modifier.layoutId(popup.key)) {
                        PopupText(popup, geometry.cell, chrome, reducedMotion) {
                            placer.release(popup.key)
                            popups.remove(popup)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The canvas popup chip: a serif label on an Ivory (dark #252523) chip. S and
 * M read in ink at the tier size; XL ("Checkmate") is Terracotta at 0.62 of a
 * cell with a 3 dp Terracotta underline, as the canvas `mate` label.
 */
@Composable
private fun PopupText(popup: BoardPopup, cellPx: Float, chrome: ChessChromeColors, reducedMotion: Boolean, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val risePx = with(density) { popup.tier.rise.toPx() }
    LaunchedEffect(popup.id) {
        val duration = if (reducedMotion) MaxReducedFadeMillis * 3 else popup.tier.durationMillis
        progress.animateTo(1f, tween(duration, easing = LinearEasing))
        onFinished()
    }
    val xl = popup.tier == PopupTier.XL || popup.tier == PopupTier.L
    val fontSize = if (xl) with(density) { (cellPx * XL_CELL_FRACTION).toSp() } else popup.tier.fontSize
    val style = TextStyle(fontFamily = AnthropicSerif, fontSize = fontSize, lineHeight = fontSize * 1.1f, color = if (xl) chrome.accent else chrome.ink)
    val shape = RoundedCornerShape(if (xl) 14.dp else 10.dp)
    val underline = with(density) { 3.dp.toPx() }
    Text(
        text = popup.text,
        style = style,
        maxLines = 1,
        modifier = Modifier
            .clearAndSetSemantics { }
            .graphicsLayer {
                val t = progress.value
                alpha = if (t > 0.7f) (1f - t) / 0.3f else 1f
                if (!reducedMotion) {
                    translationY = -risePx * t
                    val peak = popup.tier.overshoot
                    val s = if (t < 0.2f) 1f + (peak - 1f) * (t / 0.2f) else peak - (peak - 1f) * ((t - 0.2f) / 0.8f).coerceAtMost(1f)
                    scaleX = s
                    scaleY = s
                }
            }
            .clip(shape)
            .background(chrome.chip)
            .drawBehind {
                if (xl) drawRect(chrome.accent, topLeft = Offset(0f, size.height - underline), size = Size(size.width, underline))
            }
            .padding(horizontal = if (xl) 14.dp else 10.dp, vertical = if (xl) 4.dp else 2.dp)
            .padding(bottom = if (xl) 3.dp else 0.dp),
    )
}

/** Geometry rect helpers for callers that place overlays relative to cells. */
internal fun BoardGeometry.cellRects(squares: List<Int>): List<Rect> = squares.map(::cellRect)

/** The canvas mate label: font size 0.62 of a cell. */
private const val XL_CELL_FRACTION = 0.62f
