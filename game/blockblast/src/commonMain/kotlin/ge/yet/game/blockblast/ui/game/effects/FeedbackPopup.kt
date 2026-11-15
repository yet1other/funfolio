package ge.yet.game.blockblast.ui.game.effects

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.theme.AnthropicSans
import ge.yet.game.uikit.theme.AnthropicSerif
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.blockblast.generated.resources.MR
import ge.yet.game.blockblast.generated.resources.blockblast_feedback_amazing
import ge.yet.game.blockblast.generated.resources.blockblast_feedback_combo
import ge.yet.game.blockblast.generated.resources.blockblast_feedback_excellent
import ge.yet.game.blockblast.generated.resources.blockblast_feedback_good
import ge.yet.game.blockblast.generated.resources.blockblast_feedback_great
import ge.yet.game.blockblast.generated.resources.blockblast_feedback_unbelievable
import ge.yet.game.blockblast.domain.model.FeedbackType
import kotlinx.coroutines.delay
import kotlin.time.Clock
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.uikit.game.popup.PopupPlacer
import ge.yet.game.uikit.game.popup.PlacedPopupLayout
import ge.yet.game.uikit.game.popup.PopupBias

internal class FeedbackPopupState {
    private var nextId = 0L

    val popups: List<FeedbackItem>
        field = mutableStateListOf<FeedbackItem>()

    fun add(type: FeedbackType?, comboLevel: Int?, anchorInViewport: Offset) {
        popups.add(
            FeedbackItem(
                id = nextId++,
                type = type,
                comboLevel = comboLevel,
                anchorInViewport = anchorInViewport,
                timestamp = Clock.System.now().toEpochMilliseconds(),
            ),
        )
    }

    fun remove(item: FeedbackItem) {
        popups.remove(item)
    }
}

internal data class FeedbackItem(
    val id: Long,
    val type: FeedbackType?,
    val comboLevel: Int?,
    val anchorInViewport: Offset,
    val timestamp: Long,
) {
    val placementKey: String get() = "feedback_$id"

    /** Combo shouts sit above the cleared lines, praise on them. */
    val bias: PopupBias get() = if (comboLevel != null) PopupBias.Above else PopupBias.Center
}

@Composable
internal fun FeedbackPopupOverlay(
    state: FeedbackPopupState,
    placer: PopupPlacer,
    boundsInViewport: Rect,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    PlacedPopupLayout(
        placer = placer,
        boundsInViewport = boundsInViewport,
        anchorOf = { key ->
            state.popups.firstOrNull { it.placementKey == key }
                ?.let { it.anchorInViewport to it.bias }
        },
        modifier = modifier,
    ) {
        for (item in state.popups) {
            key(item.id) {
                Box(Modifier.layoutId(item.placementKey)) {
                    FeedbackPopupItem(
                        item = item,
                        reducedMotion = reducedMotion,
                        onFinished = {
                            placer.release(item.placementKey)
                            state.remove(item)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedbackPopupItem(
    item: FeedbackItem,
    reducedMotion: Boolean,
    onFinished: () -> Unit
) {
    val visible = remember { mutableStateOf(false) }

    LaunchedEffect(item) {
        visible.value = true
        delay(1200)
        visible.value = false
        delay(140) // wait for exit animation
        onFinished()
    }

    val enterTransition = if (reducedMotion) {
        fadeIn(tween(140))
    } else if (item.type == FeedbackType.UNBELIEVABLE) {
        scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        ) + fadeIn(tween(180))
    } else {
        scaleIn(
            initialScale = 0.95f,
            animationSpec = tween(180, easing = LinearOutSlowInEasing),
        ) + fadeIn(tween(180))
    }

    val exitTransition = if (reducedMotion) {
        fadeOut(tween(120))
    } else {
        scaleOut(targetScale = 0.95f, animationSpec = tween(140)) + fadeOut(tween(140))
    }

    AnimatedVisibility(
        visible = visible.value,
        enter = enterTransition,
        exit = exitTransition,
    ) {
        val tier = when {
            item.comboLevel != null && item.comboLevel >= 2 -> comboTier(item.comboLevel)
            item.type != null -> feedbackTier(item.type)
            else -> null
        }
        // The reward sits on a paper card so it stays readable over any piece
        // color: Ivory for S–L, NearBlack for XL (the reward ladder).
        Box(
            modifier = if (tier == null) {
                Modifier
            } else {
                Modifier
                    .background(popupCardColor(tier), MaterialTheme.shapes.medium)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            },
            contentAlignment = Alignment.Center,
        ) {
            if (item.comboLevel != null && item.comboLevel >= 2) {
                ComboText(item.comboLevel)
            } else if (item.type != null) {
                FeedbackText(item.type)
            }
        }
    }
}

/** Reward tier of a combo popup: L for a ×2–×3 chain, XL (with tally strokes) from ×4. */
internal fun comboTier(level: Int): PopupTier = if (level >= 4) PopupTier.XL else PopupTier.L

/** Reward tier of a praise popup, growing with the praise. */
internal fun feedbackTier(type: FeedbackType): PopupTier = when (type) {
    FeedbackType.GOOD, FeedbackType.GREAT -> PopupTier.M
    FeedbackType.EXCELLENT, FeedbackType.AMAZING -> PopupTier.L
    FeedbackType.UNBELIEVABLE -> PopupTier.XL
}

@Composable
private fun tierStyle(tier: PopupTier): TextStyle = MaterialTheme.typography.displayMedium.copy(
    fontFamily = if (tier.serif) AnthropicSerif else AnthropicSans,
    fontWeight = if (tier.serif) FontWeight.Normal else FontWeight.SemiBold,
    fontSize = tier.fontSize,
    lineHeight = tier.fontSize * 1.15f,
)

@Composable
private fun popupCardColor(tier: PopupTier): Color =
    if (tier == PopupTier.XL) MaterialTheme.colorScheme.inverseSurface else MaterialTheme.colorScheme.surface

@Composable
private fun tierColor(tier: PopupTier): Color = when (tier) {
    PopupTier.S, PopupTier.M -> MaterialTheme.colorScheme.onSurface
    PopupTier.L -> MaterialTheme.colorScheme.primary
    PopupTier.XL -> MaterialTheme.colorScheme.tertiary
}

@Composable
private fun ComboText(level: Int) {
    val tier = comboTier(level)
    val comboStr = stringResource(MR.strings.blockblast_feedback_combo)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "$comboStr ×$level", style = tierStyle(tier), color = tierColor(tier))
        if (tier == PopupTier.XL) TallyStrokes(count = level, color = tierColor(tier))
    }
}

/** One stroke per chain step, grouped in fives like a tally. */
@Composable
private fun TallyStrokes(count: Int, color: Color) {
    val strokes = count.coerceIn(1, 10)
    Canvas(Modifier.size(width = (strokes * 6 + 4).dp, height = 24.dp)) {
        val w = 2.dp.toPx()
        for (i in 0 until strokes) {
            val x = (i * 6 + 3).dp.toPx()
            if ((i + 1) % 5 == 0) {
                // Every fifth stroke crosses the previous four.
                drawLine(color, Offset(x - 24.dp.toPx(), size.height * 0.75f), Offset(x, size.height * 0.25f), w)
            } else {
                drawLine(color, Offset(x, size.height * 0.15f), Offset(x, size.height * 0.85f), w)
            }
        }
    }
}

@Composable
private fun FeedbackText(type: FeedbackType) {
    val text = when (type) {
        FeedbackType.AMAZING -> stringResource(MR.strings.blockblast_feedback_amazing)
        FeedbackType.GOOD -> stringResource(MR.strings.blockblast_feedback_good)
        FeedbackType.GREAT -> stringResource(MR.strings.blockblast_feedback_great)
        FeedbackType.EXCELLENT -> stringResource(MR.strings.blockblast_feedback_excellent)
        FeedbackType.UNBELIEVABLE -> stringResource(MR.strings.blockblast_feedback_unbelievable)
    }
    val tier = feedbackTier(type)
    Text(text = text, style = tierStyle(tier), color = tierColor(tier))
}
