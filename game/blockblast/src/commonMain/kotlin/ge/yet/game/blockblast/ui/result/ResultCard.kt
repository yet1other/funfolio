package ge.yet.game.blockblast.ui.result

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.common.utils.formatScore
import ge.yet.game.blockblast.component.result.GameResultComponent
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.game.NewBestSequence
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.theme.TabularFigures

/**
 * The Block Blast result on the shared [ResultPanel] (frame mode ContentOnly).
 *
 * - Revive phase: a countdown ring and "Continue (n)", marked as an ad when
 *   one will play.
 * - New best: the shared new-best sequence (strike, count, stamp).
 * - Otherwise: the best score under the result.
 */
@Composable
internal fun ResultCard(
    model: GameResultComponent.Model,
    scoreLabel: String,
    bestLabel: String,
    newBestLabel: String,
    continueLabel: String,
    newGameLabel: String,
    advertisementLabel: String?,
    layoutPolicy: ResultLayoutPolicy,
    onPrimaryClicked: () -> Unit,
    modifier: Modifier = Modifier,
    headline: String = "",
    subtitle: String? = null,
) {
    val snapshot = model.snapshot
    val primaryText = if (model.isContinuePhase) {
        "$continueLabel (${model.continueSecondsRemaining})"
    } else {
        newGameLabel
    }
    val showAdIcon = model.isContinuePhase && advertisementLabel != null
    ResultPanel(
        headline = if (snapshot.isNewBest && !model.isContinuePhase) newBestLabel else headline,
        score = snapshot.score.formatScore(),
        scoreDescription = "$scoreLabel ${snapshot.score}",
        primaryLabel = primaryText,
        onPrimary = onPrimaryClicked,
        modifier = modifier,
        primaryLeadingIcon = if (showAdIcon) {
            { tint -> AdPlayIcon(color = tint, modifier = Modifier.size(20.dp)) }
        } else {
            null
        },
        primaryContentDescription = resultPrimaryContentDescription(
            isContinuePhase = showAdIcon,
            primaryText = primaryText,
            advertisementLabel = advertisementLabel,
        ),
        supporting = {
            when {
                model.isContinuePhase -> ReviveCountdownRing(
                    secondsRemaining = model.continueSecondsRemaining,
                    modifier = Modifier.padding(vertical = layoutPolicy.scoreSpacingDp.dp),
                )
                snapshot.isNewBest && snapshot.previousBest > 0 -> NewBestSequence(
                    previousBest = snapshot.previousBest,
                    newBest = snapshot.bestScore,
                    stampLabel = newBestLabel,
                    format = { it.formatScore() },
                )
                !snapshot.isNewBest -> Text(
                    text = "$bestLabel · ${snapshot.bestScore.formatScore()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> Unit
            }
            if (subtitle != null && !model.isContinuePhase) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        },
    )
}

/** Share of the revive ring left with [seconds] of [total] to go. */
internal fun reviveRingFraction(seconds: Int, total: Int): Float =
    (seconds.coerceIn(0, total).toFloat() / total.coerceAtLeast(1))

/**
 * The revive countdown: a ring that drains once per second around the seconds
 * left. One of the two allowed loops; it stops as soon as the phase ends. In
 * reduced motion the ring steps instead of draining smoothly.
 */
@Composable
private fun ReviveCountdownRing(
    secondsRemaining: Int,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val total = remember { secondsRemaining.coerceAtLeast(1) }
    val ring = remember { Animatable(1f) }
    // Each second starts full for its digit and drains to the next one, so the
    // ring and the number always agree. Reduced motion steps once per second.
    LaunchedEffect(secondsRemaining, reduced) {
        val from = reviveRingFraction(secondsRemaining, total)
        ring.snapTo(from)
        if (!reduced) {
            ring.animateTo(reviveRingFraction(secondsRemaining - 1, total), tween(1_000, easing = LinearEasing))
        }
    }
    val fraction = ring.value
    val track = MaterialTheme.colorScheme.secondary
    val ink = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize().clearAndSetSemantics { }) {
            val stroke = 4.dp.toPx()
            drawCircle(track, radius = size.minDimension / 2f - stroke / 2f, style = Stroke(stroke))
            drawArc(
                color = ink,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(stroke / 2f, stroke / 2f),
                size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = secondsRemaining.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = TabularFigures),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AdPlayIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.09f
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(size.minDimension * 0.18f),
            style = Stroke(width = strokeWidth),
        )
        val triangle = Path().apply {
            moveTo(size.width * 0.42f, size.height * 0.30f)
            lineTo(size.width * 0.72f, size.height * 0.50f)
            lineTo(size.width * 0.42f, size.height * 0.70f)
            close()
        }
        drawPath(path = triangle, color = color)
    }
}

internal fun resultPrimaryContentDescription(
    isContinuePhase: Boolean,
    primaryText: String,
    advertisementLabel: String?,
): String? =
    if (isContinuePhase && advertisementLabel != null) {
        "$primaryText, $advertisementLabel"
    } else {
        null
    }
