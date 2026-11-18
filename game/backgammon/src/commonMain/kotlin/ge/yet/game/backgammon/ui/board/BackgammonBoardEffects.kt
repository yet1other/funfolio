package ge.yet.game.backgammon.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.uikit.game.ParticleCanvas
import ge.yet.game.uikit.game.ParticleField
import ge.yet.game.uikit.game.popup.PlacedPopupLayout
import ge.yet.game.uikit.game.popup.PopupBias
import ge.yet.game.uikit.game.popup.PopupPlacer
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.MaxReducedFadeMillis
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.AnthropicSans
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import kotlin.math.PI
import kotlin.math.sin

/** Words the effects layer shows, resolved by the caller from moko strings. */
@Immutable
internal data class EffectLabels(val hit: String, val win: String, val gammon: String, val backgammon: String)

private data class BoardPopup(val id: Long, val text: String, val tier: PopupTier, val anchor: Offset, val bias: PopupBias) {
    val key: String get() = "backgammon_popup_$id"
}

/**
 * The reward layer over the table: tiered popups through the shared
 * [PopupPlacer] (8 dp inside the board), paper flecks through one
 * [ParticleField], and the 6 dp punch of the board layer. "Hit" (S) anchors
 * on the bar band, "Win" (L) on the winner's tray; a gammon or backgammon is
 * XL with 24 flecks and the punch (`combo` 900). In reduced motion popups
 * only fade, no flecks are drawn and nothing punches. [event] is already
 * de-duplicated, so a recreated board plays nothing again.
 */
@Composable
internal fun BackgammonBoardEffects(
    event: BackgammonVisualEvent?,
    geometry: BoardGeometry,
    labels: EffectLabels,
    colors: BackgammonColors,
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
    val fleckColors = listOf(TerracottaBrand, colors.mark, if (colors.isDark) Ivory else WarmSand)

    LaunchedEffect(event?.id) {
        when (event) {
            is BackgammonVisualEvent.Hit -> popups += BoardPopup(event.id * 4, labels.hit, PopupTier.S, geometry.bar.center, PopupBias.Center)
            is BackgammonVisualEvent.Won -> {
                if (event.result.resigned || event.move == null) return@LaunchedEffect
                val tray = geometry.tray(event.result.winner)
                when (event.result.kind) {
                    BackgammonWinKind.SINGLE -> popups += BoardPopup(
                        event.id * 4 + 1, labels.win, PopupTier.L, tray.center,
                        if (tray.center.y > geometry.fieldRect.center.y) PopupBias.Above else PopupBias.Below,
                    )
                    else -> {
                        val word = if (event.result.kind == BackgammonWinKind.GAMMON) labels.gammon else labels.backgammon
                        val anchor = Offset(geometry.fieldRect.center.x, geometry.fieldRect.top + geometry.fieldRect.height * 0.25f)
                        popups += BoardPopup(event.id * 4 + 2, word, PopupTier.XL, anchor, PopupBias.Center)
                        if (!reducedMotion) {
                            withFrameMillis { now ->
                                flecks.emit(tray.center, PopupTier.XL.particles, fleckColors, now, speedPx = geometry.checker * 5f)
                            }
                            punch.snapTo(0f)
                            punch.animateTo(1f, MotionTokens.Combo.spec(false, durationMillis = MotionTokens.Combo.maxDurationMillis))
                        }
                    }
                }
            }
            else -> Unit
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            // XL punch: one damped 6 dp shake of the board layer only.
            val t = punch.value
            if (t < 1f) translationX = sin(t * 3f * PI.toFloat()) * punchPx * (1f - t)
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

/**
 * The canvas popups: S is a sans 600 label on a pill (WarmSand, dark Dark400);
 * L and XL are serif Terracotta on a plate (Ivory, dark Dark150), and XL
 * carries the tally strokes. The board keeps its size at large type, so the
 * popups do not scale with it.
 */
@Composable
private fun PopupLabel(popup: BoardPopup, colors: BackgammonColors, reducedMotion: Boolean, onFinished: () -> Unit) {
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
    val style = TextStyle(
        fontFamily = if (small) AnthropicSans else AnthropicSerif,
        fontWeight = if (small) FontWeight.SemiBold else FontWeight.Normal,
        fontSize = fontSize,
        lineHeight = fontSize * 1.15f,
        color = if (small) (if (colors.isDark) Ivory else AnthropicNearBlack) else colors.popupAccent,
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
                    val s = if (t < 0.2f) 1f + (peak - 1f) * (t / 0.2f) else peak - (peak - 1f) * ((t - 0.2f) / 0.8f).coerceAtMost(1f)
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
