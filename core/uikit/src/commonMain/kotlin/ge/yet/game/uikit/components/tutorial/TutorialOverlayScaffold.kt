package ge.yet.game.uikit.components.tutorial

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.components.modifier.focusRing
import ge.yet.game.uikit.components.modifier.pressIn
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.Ivory

/** Scrim alpha of every wordless tutorial. */
const val TutorialScrimAlpha = 0.55f

/** Length of the one looped hint. */
const val TutorialHintLoopMillis = 1_200

/**
 * The shared wordless tutorial layer: a NearBlack scrim at 55% with dashed
 * [spotlights] cut out of it, and a ghost finger that travels [fingerPath] in
 * one 1.2 s loop. Touches pass through to the game underneath, so the player
 * can perform the gesture being shown.
 *
 * Each game supplies its own [content], which receives the finger's current
 * position (read it in a layout or draw lambda so the loop does not recompose),
 * and places its own Skip in [skip],
 * usually with [TutorialSkipButton]. Fruit Merge keeps Skip in the Next slot.
 * The loop stops when this leaves composition; in reduced motion the finger
 * rests at the start of the path.
 *
 * @param spotlights in this layer's own pixels (viewport coordinates); empty for none.
 * @param fingerPath two or more points in the same coordinates; empty for no finger.
 */
@Composable
fun TutorialOverlayScaffold(
    spotlights: List<Rect>,
    modifier: Modifier = Modifier,
    fingerPath: List<Offset> = emptyList(),
    spotlightCornerRadius: Dp = 18.dp,
    skip: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.(fingerAt: () -> Offset) -> Unit = {},
) {
    val reduced = rememberReducedMotion()
    val progress: State<Float> = if (reduced || fingerPath.size < 2) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "tutorialHint").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(TutorialHintLoopMillis, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "fingerProgress",
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag(TutorialScrimTag)
                .clearAndSetSemantics { },
        ) {
            val radius = CornerRadius(spotlightCornerRadius.toPx())
            val scrim = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                spotlights.forEach { addRoundRect(RoundRect(it, radius)) }
            }
            drawPath(scrim, AnthropicNearBlack.copy(alpha = TutorialScrimAlpha))
            spotlights.forEach {
                drawPath(
                    Path().apply { addRoundRect(RoundRect(it, radius)) },
                    Ivory,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                    ),
                )
            }
            if (fingerPath.isNotEmpty()) {
                drawCircle(
                    color = Ivory.copy(alpha = 0.9f),
                    radius = 16.dp.toPx(),
                    center = pointAlong(fingerPath, progress.value),
                )
            }
        }
        content { if (fingerPath.isEmpty()) Offset.Zero else pointAlong(fingerPath, progress.value) }
        skip()
    }
}

/** Position at [t] (0..1) along the polyline [points], evenly by segment. */
internal fun pointAlong(points: List<Offset>, t: Float): Offset {
    if (points.size == 1) return points.first()
    val scaled = t.coerceIn(0f, 1f) * (points.size - 1)
    val index = scaled.toInt().coerceAtMost(points.size - 2)
    return lerp(points[index], points[index + 1], scaled - index)
}

/** The 48 dp Skip pill for [TutorialOverlayScaffold]: Ivory text on Ivory at 16%. */
@Composable
fun TutorialSkipButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = TutorialSkipMinSize, minHeight = TutorialSkipMinSize)
            .pressIn(source)
            .focusRing(source, CircleShape)
            .background(Ivory.copy(alpha = 0.16f), CircleShape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = Ivory)
    }
}

val TutorialSkipMinSize = 48.dp
const val TutorialScrimTag = "tutorial_scrim"
