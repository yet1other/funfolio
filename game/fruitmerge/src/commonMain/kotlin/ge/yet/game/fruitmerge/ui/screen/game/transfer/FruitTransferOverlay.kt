package ge.yet.game.fruitmerge.ui.screen.game.transfer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import ge.yet.game.fruitmerge.ui.DangerVisual
import ge.yet.game.fruitmerge.ui.drawFruit

/** Draws [transfer] along a quadratic arc that peaks 54 dp above both ends, growing to its crate size. */
@Composable
internal fun FruitTransferOverlay(
    transfer: FruitTransfer,
    viewportOriginInWindow: Offset,
    onFinished: (id: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    val latestOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(transfer.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = TRANSFER_DURATION_MILLIS, easing = FastOutSlowInEasing),
        )
        latestOnFinished(transfer.id)
    }
    Canvas(modifier) {
        val t = progress.value
        val oneMinusT = 1f - t
        val source = transfer.sourceCenterInWindow - viewportOriginInWindow
        val target = transfer.targetCenterInWindow - viewportOriginInWindow
        val control = Offset(
            x = (source.x + target.x) * 0.5f,
            y = minOf(source.y, target.y) - ArcLift.toPx(),
        )
        val center = source * (oneMinusT * oneMinusT) +
            control * (2f * oneMinusT * t) +
            target * (t * t)
        drawFruit(
            level = transfer.level,
            center = center,
            radius = transfer.sourceRadius + (transfer.targetRadius - transfer.sourceRadius) * t,
            angleRadians = 0f,
            verticalVelocity = 0f,
            impact = 0f,
            danger = DangerVisual(0f, false),
            alpha = 1f,
        )
    }
}

private const val TRANSFER_DURATION_MILLIS: Int = 340
private val ArcLift = 54.dp
