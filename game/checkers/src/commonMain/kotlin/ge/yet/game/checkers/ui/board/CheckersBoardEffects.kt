package ge.yet.game.checkers.ui.board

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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ge.yet.game.checkers.component.game.CheckersVisualEvent
import ge.yet.game.checkers.domain.model.CheckersEnd
import ge.yet.game.uikit.game.MaxParticlesPerEvent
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
import kotlinx.coroutines.delay
import kotlin.math.sin

internal data class BoardPopup(val id: Long, val text: String, val tier: PopupTier, val anchor: Offset, val bias: PopupBias) {
    val key: String get() = "checkers_popup_$id"
}

/** Words the effects layer shows (resolved from moko strings by the caller); [multi] formats "×n". */
internal data class EffectLabels(val king: String, val win: String, val draw: String, val multi: (Int) -> String)

/**
 * Rewards over the board: 8 flecks per captured disc (capped at 24 per event)
 * as the discs lift off, tier L "×n" at the final landing for three or more
 * captures, tier M "King" on promotion, tier XL "Win" with the 6 dp punch and
 * 24 flecks, tier M "Draw". Reduced motion: popups fade only, no flecks, no punch.
 */
@Composable
internal fun CheckersBoardEffects(
    event: CheckersVisualEvent?,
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
    val punchPx = with(LocalDensity.current) { PopupTier.XL.punch.toPx() }
    val fleckColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.tertiary)

    LaunchedEffect(event?.id) {
        val moved = event as? CheckersVisualEvent.Moved ?: return@LaunchedEffect
        val ply = moved.ply
        val to = geometry.cellCenter(ply.move.to)
        val n = ply.move.captured.size
        if (!reducedMotion) delay(StitchTimeline.arrival(ply).toLong())
        if (n > 0 && !reducedMotion) {
            val perDisc = (MaxParticlesPerEvent / n).coerceAtMost(8)
            withFrameMillis { now ->
                ply.move.captured.forEach { square -> flecks.emit(geometry.cellCenter(square), perDisc, fleckColors, now, speedPx = geometry.cell * 4f) }
            }
        }
        if (n >= 3) popups += BoardPopup(moved.id * 4, labels.multi(n), PopupTier.L, to, PopupBias.Above)
        if (ply.move.promotes) popups += BoardPopup(moved.id * 4 + 1, labels.king, PopupTier.M, to, PopupBias.Below)
        val end = moved.end
        when {
            end is CheckersEnd.ByRule && end.winner != null -> {
                popups += BoardPopup(moved.id * 4 + 2, labels.win, PopupTier.XL, geometry.boardRect.center, PopupBias.Center)
                if (!reducedMotion) {
                    withFrameMillis { now -> flecks.emit(geometry.boardRect.center, PopupTier.XL.particles, fleckColors, now, speedPx = geometry.cell * 5f) }
                    punch.snapTo(0f)
                    punch.animateTo(1f, MotionTokens.Combo.spec(false, durationMillis = MotionTokens.Combo.maxDurationMillis))
                }
            }
            end != null -> popups += BoardPopup(moved.id * 4 + 3, labels.draw, PopupTier.M, geometry.boardRect.center, PopupBias.Center)
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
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
    val risePx = with(LocalDensity.current) { popup.tier.rise.toPx() }
    LaunchedEffect(popup.id) {
        progress.animateTo(1f, tween(if (reducedMotion) MaxReducedFadeMillis * 3 else popup.tier.durationMillis, easing = LinearEasing))
        onFinished()
    }
    val scheme = MaterialTheme.colorScheme
    val style = when (popup.tier) {
        PopupTier.S -> TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.SemiBold, fontSize = popup.tier.fontSize, color = scheme.onSurface)
        PopupTier.M -> TextStyle(fontFamily = AnthropicSerif, fontSize = popup.tier.fontSize, color = scheme.onSurface)
        PopupTier.L -> TextStyle(fontFamily = AnthropicSerif, fontSize = popup.tier.fontSize, color = scheme.primary)
        PopupTier.XL -> TextStyle(fontFamily = AnthropicSerif, fontSize = popup.tier.fontSize, color = scheme.onSurface)
    }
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
            .background(if (popup.tier == PopupTier.S) scheme.surfaceContainerHigh else scheme.surface.copy(alpha = 0.86f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp),
    )
}
