package ge.yet.game.fallingblocks.ui.screen.result

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.app.common.utils.formatScore
import ge.yet.game.fallingblocks.component.result.ResultComponent
import ge.yet.game.uikit.components.result.ResultPanel

@Composable
internal fun ResultCard(
    model: ResultComponent.Model,
    scoreLabel: String,
    bestLabel: String,
    continueLabel: String,
    newGameLabel: String,
    advertisementLabel: String?,
    layoutPolicy: ResultLayoutPolicy,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    headline: String = "",
) {
    val primaryText = if (model.isContinuePhase) {
        "$continueLabel (${model.continueSecondsRemaining})"
    } else {
        newGameLabel
    }
    val actionDescription = if (model.isContinuePhase && advertisementLabel != null) {
        "$primaryText. $advertisementLabel"
    } else {
        primaryText
    }
    val showAd = model.isContinuePhase && advertisementLabel != null

    // The family's shared result panel; frame mode stays ContentOnly.
    ResultPanel(
        headline = headline,
        score = model.score.formatScore(),
        primaryLabel = primaryText,
        onPrimary = onPrimary,
        modifier = modifier,
        primaryLeadingIcon = if (showAd) {
            { tint -> AdPlayIcon(tint, Modifier.size(20.dp)) }
        } else {
            null
        },
        primaryContentDescription = actionDescription,
        primaryModifier = Modifier.testTag(FallingBlocksResultTags.Primary),
        supporting = {
            Text(
                text = "$bestLabel · ${model.bestScore.formatScore()}",
                style = if (layoutPolicy.isUltraCompact) {
                    MaterialTheme.typography.bodySmall
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

@Composable
private fun AdPlayIcon(color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(size.minDimension * 0.18f),
            style = Stroke(stroke),
        )
        val path = Path().apply {
            moveTo(size.width * 0.42f, size.height * 0.30f)
            lineTo(size.width * 0.72f, size.height * 0.50f)
            lineTo(size.width * 0.42f, size.height * 0.70f)
            close()
        }
        drawPath(path, color)
    }
}
