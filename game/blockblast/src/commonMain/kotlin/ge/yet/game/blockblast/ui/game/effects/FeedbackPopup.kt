package ge.yet.game.blockblast.ui.game.effects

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
        Box(contentAlignment = Alignment.Center) {
            if (item.comboLevel != null && item.comboLevel >= 2) {
                ComboText(item.comboLevel)
            } else if (item.type != null) {
                FeedbackText(item.type)
                if (item.type == FeedbackType.UNBELIEVABLE && !reducedMotion) {
                    ConfettiEffect()
                }
            }
        }
    }
}

@Composable
private fun ComboText(level: Int) {
    val comboStr = stringResource(MR.strings.blockblast_feedback_combo)
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)) {
            append("$comboStr ")
        }
        withStyle(SpanStyle(color = MaterialTheme.colorScheme.tertiary, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)) {
            append("$level")
        }
    }

    // Shadow effect by drawing twice
    Text(
        text = text,
        modifier = Modifier.offset(x = 2.dp, y = 2.dp),
        style = TextStyle(color = MaterialTheme.colorScheme.surface)
    )
    Text(text = text)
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

    val brush = if (type == FeedbackType.UNBELIEVABLE || type == FeedbackType.EXCELLENT) {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.secondary,
                MaterialTheme.colorScheme.tertiary
            )
        )
    } else null

    val style = MaterialTheme.typography.displayMedium.copy(
        fontWeight = FontWeight.ExtraBold
    )

    if (brush != null) {
        Text(
            text = text,
            style = style.copy(brush = brush)
        )
    } else {
        Text(
            text = text,
            style = style,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
