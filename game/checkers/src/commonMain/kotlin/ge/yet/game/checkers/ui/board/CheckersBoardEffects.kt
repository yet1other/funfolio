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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import ge.yet.game.checkers.ui.common.CheckersChromeColors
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
    chrome: CheckersChromeColors,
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

    val played = rememberPlayedEvent()

    LaunchedEffect(event?.id) {
        val moved = event as? CheckersVisualEvent.Moved ?: return@LaunchedEffect
        // A recreated board does not replay the last move's popups, flecks or punch.
        if (!played.claim(moved.id)) return@LaunchedEffect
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
        if (ply.move.promotes) {
            // Canvas `king`: the chip sits beside the crowned disc on its row, toward the board's middle.
            val side = if (geometry.column(ply.move.to) < 4) 1f else -1f
            popups += BoardPopup(moved.id * 4 + 1, labels.king, PopupTier.M, to + Offset(side * geometry.cell * 1.4f, 0f), PopupBias.Center)
        }
        val end = moved.end
        when {
            end is CheckersEnd.ByRule && end.winner != null -> {
                // Canvas `win`: tier XL "Win".
                // Over the last landing, kept in the board's upper part so the result panel never covers it.
                val anchor = Offset(to.x, minOf(to.y, geometry.boardSize * 0.4f))
                popups += BoardPopup(moved.id * 4 + 2, labels.win, PopupTier.XL, anchor, PopupBias.Center)
                if (!reducedMotion) {
                    withFrameMillis { now -> flecks.emit(to, PopupTier.XL.particles, fleckColors, now, speedPx = geometry.cell * 5f) }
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
 * The canvas popup chip: a serif label on an Ivory (dark #252523) chip. M
 * ("King", "Draw") is ink at 0.42 of a cell; L ("×3") Terracotta at the tier
 * size; XL ("Win") Terracotta at 0.8 of a cell with a 3 dp Terracotta
 * underline, the same chip as Chess's "Checkmate".
 */
@Composable
private fun PopupText(popup: BoardPopup, cellPx: Float, chrome: CheckersChromeColors, reducedMotion: Boolean, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val risePx = with(density) { popup.tier.rise.toPx() }
    LaunchedEffect(popup.id) {
        progress.animateTo(1f, tween(if (reducedMotion) MaxReducedFadeMillis * 3 else popup.tier.durationMillis, easing = LinearEasing))
        onFinished()
    }
    val xl = popup.tier == PopupTier.XL
    val fontSize = when (popup.tier) {
        PopupTier.XL -> with(density) { (cellPx * 0.8f).toSp() }
        PopupTier.M -> with(density) { (cellPx * 0.42f).toSp() }
        else -> popup.tier.fontSize
    }
    val ink = if (popup.tier == PopupTier.L || xl) chrome.accent else chrome.ink
    val style = TextStyle(fontFamily = AnthropicSerif, fontSize = fontSize, lineHeight = fontSize * 1.1f, color = ink)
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
