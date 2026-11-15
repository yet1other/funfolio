package ge.yet.game.blockblast.ui.game.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.theme.TabularFigures
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ge.yet.game.uikit.game.popup.PopupPlacer
import ge.yet.game.uikit.game.popup.PlacedPopupLayout
import ge.yet.game.uikit.game.popup.PopupBias

internal class FloatingScoreState {
    private var nextId = 0L

    val popups: List<ScorePopup>
        field = mutableStateListOf<ScorePopup>()

    fun add(points: Long, anchorInViewport: Offset) {
        popups.add(ScorePopup(id = nextId++, points = points, anchorInViewport = anchorInViewport))
    }

    fun remove(popup: ScorePopup) {
        popups.remove(popup)
    }
}

internal data class ScorePopup(
    val id: Long,
    val points: Long,
    val anchorInViewport: Offset,
) {
    val placementKey: String get() = "score_$id"
}

@Composable
internal fun FloatingScoreOverlay(
    state: FloatingScoreState,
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
                ?.let { it.anchorInViewport to PopupBias.Center }
        },
        modifier = modifier,
    ) {
        for (popup in state.popups) {
            key(popup.id) {
                Box(Modifier.layoutId(popup.placementKey)) {
                    FloatingScoreItem(
                        popup = popup,
                        reducedMotion = reducedMotion,
                        onFinished = {
                            placer.release(popup.placementKey)
                            state.remove(popup)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingScoreItem(
    popup: ScorePopup,
    reducedMotion: Boolean,
    onFinished: () -> Unit
) {
    val density = LocalDensity.current
    val animAlpha = remember { Animatable(1f) }
    val animY = remember { Animatable(0f) }
    val animScale = remember { Animatable(1f) }

    LaunchedEffect(popup) {
        if (reducedMotion) {
            animAlpha.animateTo(0f, tween(140))
            onFinished()
            return@LaunchedEffect
        }
        val duration = 240
        val travelPx = with(density) { -32.dp.toPx() }
        launch {
            animY.animateTo(
                targetValue = travelPx,
                animationSpec = tween(duration, easing = FastOutSlowInEasing)
            )
        }
        launch {
            animScale.animateTo(
                targetValue = 1.04f,
                animationSpec = tween(duration, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(100)
            animAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(140, easing = FastOutSlowInEasing)
            )
            onFinished()
        }
    }

    Box {
        // Reward tier S: Inter 600 14 sp on a surface-high pill.
        Text(
            text = "+${popup.points}",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = PopupTier.S.fontSize,
                fontFeatureSettings = TabularFigures,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .graphicsLayer {
                    translationY = animY.value
                    alpha = animAlpha.value
                    scaleX = animScale.value
                    scaleY = animScale.value
                }
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
