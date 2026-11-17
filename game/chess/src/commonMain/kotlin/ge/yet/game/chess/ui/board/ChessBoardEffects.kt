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
import androidx.compose.ui.text.font.FontWeight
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
import ge.yet.game.uikit.theme.AnthropicSans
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

    LaunchedEffect(event?.id) {
        val moved = event as? ChessVisualEvent.Moved ?: return@LaunchedEffect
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
                popups += BoardPopup(moved.id * 4 + 1, labels.checkmate, PopupTier.XL, kingAnchor, PopupBias.Center)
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
                        PopupText(popup, reducedMotion) {
                            placer.release(popup.key)
                            popups.remove(popup)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupText(popup: BoardPopup, reducedMotion: Boolean, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val risePx = with(density) { popup.tier.rise.toPx() }
    LaunchedEffect(popup.id) {
        val duration = if (reducedMotion) MaxReducedFadeMillis * 3 else popup.tier.durationMillis
        progress.animateTo(1f, tween(duration, easing = LinearEasing))
        onFinished()
    }
    val scheme = MaterialTheme.colorScheme
    val style = when (popup.tier) {
        PopupTier.S -> TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.SemiBold, fontSize = popup.tier.fontSize, color = scheme.onSurface)
        PopupTier.M -> TextStyle(fontFamily = AnthropicSerif, fontSize = popup.tier.fontSize, color = scheme.onSurface)
        PopupTier.L -> TextStyle(fontFamily = AnthropicSerif, fontSize = popup.tier.fontSize, color = scheme.primary)
        PopupTier.XL -> TextStyle(fontFamily = AnthropicSerif, fontSize = popup.tier.fontSize, color = scheme.onSurface)
    }
    val background = if (popup.tier == PopupTier.S) scheme.surfaceContainerHigh else scheme.surface.copy(alpha = 0.86f)
    Text(
        text = popup.text,
        style = style,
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
            .background(background, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

/** Geometry rect helpers for callers that place overlays relative to cells. */
internal fun BoardGeometry.cellRects(squares: List<Int>): List<Rect> = squares.map(::cellRect)
