package ge.yet.game.uikit.components.modifier

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.theme.LocalFunfolioColors

/** Scale a Pressed Paper control presses in to. Nothing grows on touch. */
const val PressedScale = 0.97f

/** Icon buttons press a little deeper, as on the Components board. */
const val PressedIconScale = 0.94f

/**
 * The Pressed Paper press-in: a 60 ms linear scale to [pressedScale] while
 * pressed, and a spring back on release. Reduced motion keeps the control still.
 */
fun Modifier.pressIn(
    interactionSource: InteractionSource,
    pressedScale: Float = PressedScale,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = when {
            reduced -> snap()
            pressed -> MotionTokens.PressIn.spec(reducedMotion = false)
            else -> spring(
                dampingRatio = MotionTokens.PressReleaseDampingRatio,
                stiffness = MotionTokens.PressReleaseStiffness,
            )
        },
        label = "pressIn",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * The Pressed Paper focus ring: a [width] FocusBlue stroke drawn [offset]
 * outside the control's [shape] while [interactionSource] is focused, in both
 * modes. The ring draws outside the bounds and does not change layout.
 */
fun Modifier.focusRing(
    interactionSource: InteractionSource,
    shape: Shape,
    width: Dp = 2.dp,
    offset: Dp = 2.dp,
    color: Color = Color.Unspecified,
): Modifier = composed {
    val focused by interactionSource.collectIsFocusedAsState()
    val ringColor = color.takeOrElse { LocalFunfolioColors.current.focusRing }
    drawWithContent {
        drawContent()
        if (focused) {
            val stroke = width.toPx()
            val outset = offset.toPx() + stroke / 2f
            val outline = shape.createOutline(
                Size(size.width + outset * 2f, size.height + outset * 2f),
                layoutDirection,
                this,
            )
            translate(-outset, -outset) {
                drawOutline(outline, ringColor, style = Stroke(stroke))
            }
        }
    }
}

/**
 * The dark-mode depth cue: a 1 dp [color] line along the top edge. Apply it
 * after `clip` so the line follows the corners. A transparent color (light
 * mode) draws nothing.
 */
fun Modifier.edgeLight(color: Color, thickness: Dp = 1.dp): Modifier =
    if (color.alpha == 0f) {
        this
    } else {
        drawWithContent {
            drawContent()
            drawRect(color, size = Size(size.width, thickness.toPx()))
        }
    }
