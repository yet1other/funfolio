package ge.yet.game.solitaire.ui.table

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.solitaire.component.game.SolitaireVisualEvent
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_clubs_complete
import ge.yet.game.solitaire.generated.resources.solitaire_diamonds_complete
import ge.yet.game.solitaire.generated.resources.solitaire_finishing
import ge.yet.game.solitaire.generated.resources.solitaire_hearts_complete
import ge.yet.game.solitaire.generated.resources.solitaire_points
import ge.yet.game.solitaire.generated.resources.solitaire_solved
import ge.yet.game.solitaire.generated.resources.solitaire_spades_complete
import ge.yet.game.uikit.game.ParticleCanvas
import ge.yet.game.uikit.game.ParticleField
import ge.yet.game.uikit.game.popup.PlacedPopupLayout
import ge.yet.game.uikit.game.popup.PopupBias
import ge.yet.game.uikit.game.popup.PopupCoverLimitMillis
import ge.yet.game.uikit.game.popup.PopupFadedAlpha
import ge.yet.game.uikit.game.popup.PopupPlacer
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.MaxReducedFadeMillis
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.AnthropicSans
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand

private data class TablePopup(val id: Long, val text: String, val tier: PopupTier, val anchor: Offset, val bias: PopupBias) {
    val key: String get() = "solitaire_popup_$id"
}

/**
 * The reward layer over the table: the tiered popups through the shared [PopupPlacer], the
 * win's paper flecks and its one table punch ([punch] moves only the table). [fresh] is already
 * de-duplicated, so a recreated table plays nothing again.
 */
@Composable
internal fun SolitaireEffects(
    fresh: List<SolitaireVisualEvent>,
    layout: TableLayout,
    colors: SolitaireColors,
    reducedMotion: Boolean,
    punch: Animatable<Float, *>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val placer = remember { PopupPlacer() }
    val popups = remember { mutableStateListOf<TablePopup>() }
    val flecks = remember { ParticleField() }
    val fleckColors = listOf(TerracottaBrand, colors.mark, if (colors.isDark) Ivory else WarmSand)
    val shown = fresh.mapNotNull { popupOf(it, layout, density) }

    LaunchedEffect(fresh, reducedMotion) {
        popups += shown.filter { new -> popups.none { it.id == new.id } }
        if (fresh.any { it is SolitaireVisualEvent.Won } && !reducedMotion) {
            val center = Offset(layout.geometry.width / 2f, layout.geometry.height * 0.45f) * density
            withFrameMillis { now -> flecks.emit(center, PopupTier.XL.particles, fleckColors, now, speedPx = 320f * density) }
            punch.snapTo(0f)
            punch.animateTo(1f, MotionTokens.Combo.spec(false, durationMillis = MotionTokens.Combo.maxDurationMillis))
        }
    }

    Box(modifier.fillMaxSize()) {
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

/** The popup of one event (brief, "Feedback and rewards"), or null. */
@Composable
private fun popupOf(event: SolitaireVisualEvent, layout: TableLayout, density: Float): TablePopup? {
    val geometry = layout.geometry
    fun under(suit: Suit) = geometry.foundation(suit).bottomCenter * density
    return when (event) {
        is SolitaireVisualEvent.Revealed -> layout.placed(event.card)?.let {
            TablePopup(event.id, stringResource(MR.strings.solitaire_points, event.points), PopupTier.S, it.rect.center * density, PopupBias.Below)
        }
        is SolitaireVisualEvent.ToFoundation ->
            TablePopup(event.id, stringResource(MR.strings.solitaire_points, event.points), PopupTier.S, under(event.card.suit), PopupBias.Below)
        is SolitaireVisualEvent.SuitComplete ->
            // The finish completes all four suits within half a second: only the piles press then.
            if (layout.game.isFinishing()) null else TablePopup(event.id, suitComplete(event.suit), PopupTier.M, under(event.suit), PopupBias.Below)
        is SolitaireVisualEvent.Finishing -> TablePopup(
            event.id, stringResource(MR.strings.solitaire_finishing), PopupTier.L,
            Offset(geometry.foundation(Suit.HEARTS).right, geometry.foundation(Suit.HEARTS).bottom) * density, PopupBias.Below,
        )
        is SolitaireVisualEvent.Won -> TablePopup(
            event.id, stringResource(MR.strings.solitaire_solved), PopupTier.XL, Offset(geometry.width / 2f, geometry.height * 0.5f) * density, PopupBias.Center,
        )
        else -> null
    }
}

private fun ge.yet.game.solitaire.domain.model.SolitaireState.isFinishing(): Boolean =
    stock.isEmpty() && waste.isEmpty() && columns.all { it.faceDown.isEmpty() }

@Composable
private fun suitComplete(suit: Suit): String = stringResource(
    when (suit) {
        Suit.SPADES -> MR.strings.solitaire_spades_complete
        Suit.HEARTS -> MR.strings.solitaire_hearts_complete
        Suit.DIAMONDS -> MR.strings.solitaire_diamonds_complete
        Suit.CLUBS -> MR.strings.solitaire_clubs_complete
    },
)

/**
 * The canvas popups: S is a sans label on a pill, M serif ink on a plate, L and XL serif
 * Terracotta on a plate, XL with the tally strokes. After 300 ms a small popup fades to 40%, so
 * it does not hide the next move. Popups keep their size at large type, as the cards do.
 */
@Composable
private fun PopupLabel(popup: TablePopup, colors: SolitaireColors, reducedMotion: Boolean, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val tier = popup.tier
    val duration = if (reducedMotion) MaxReducedFadeMillis * 3 else tier.durationMillis
    LaunchedEffect(popup.id) {
        progress.animateTo(1f, tween(duration, easing = LinearEasing))
        onFinished()
    }
    val small = tier == PopupTier.S
    val large = tier == PopupTier.L || tier == PopupTier.XL
    val fontSize = (tier.fontSize.value / density.fontScale).sp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clearAndSetSemantics { }
            .graphicsLayer {
                val t = progress.value
                val faded = if (!large && t * duration > PopupCoverLimitMillis) PopupFadedAlpha else 1f
                alpha = if (t > 0.7f) faded * (1f - t) / 0.3f else faded
                if (!reducedMotion) {
                    translationY = -tier.rise.toPx() * t
                    val peak = tier.overshoot
                    val s = if (t < 0.2f) 1f + (peak - 1f) * FunfolioEasing.Overshoot.transform(t / 0.2f) else peak - (peak - 1f) * ((t - 0.2f) / 0.8f)
                    scaleX = s
                    scaleY = s
                }
            },
    ) {
        Text(
            text = popup.text,
            style = TextStyle(
                fontFamily = if (small) AnthropicSans else AnthropicSerif,
                fontWeight = if (small) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = fontSize,
                lineHeight = fontSize * 1.15f,
                color = if (large) colors.popupAccent else colors.text,
            ),
            maxLines = 1,
            modifier = Modifier
                .background(if (small) colors.popupPill else colors.popupPlate, RoundedCornerShape(if (small) 50 else 10))
                .padding(horizontal = if (small) 11.dp else 8.dp, vertical = if (small) 4.dp else 2.dp),
        )
        if (tier == PopupTier.XL) {
            // The tally: four strokes and the slash across them.
            Canvas(Modifier.padding(top = 2.dp).size(52.dp, 12.dp)) {
                val u = size.width / 52f
                val path = Path().apply {
                    for (x in listOf(9f, 19f, 29f, 39f)) {
                        moveTo(x * u, 1f * u)
                        lineTo(x * u, 11f * u)
                    }
                    moveTo(5f * u, 10f * u)
                    lineTo(47f * u, 2f * u)
                }
                drawPath(path, colors.popupAccent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}
