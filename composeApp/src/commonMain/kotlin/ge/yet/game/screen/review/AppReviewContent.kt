package ge.yet.game.screen.review

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ge.yet.game.feature.review.AppReviewComponent
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.button.SecondaryWarmSandButton
import ge.yet.game.uikit.theme.NotchShape
import funfolio.composeapp.generated.resources.MR
import funfolio.composeapp.generated.resources.review_prompt_body
import funfolio.composeapp.generated.resources.review_prompt_dont_show
import funfolio.composeapp.generated.resources.review_prompt_leave_feedback
import funfolio.composeapp.generated.resources.review_prompt_title
import dev.icerock.moko.resources.compose.stringResource

@Composable
fun AppReviewContent(component: AppReviewComponent) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnthropicMark()
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(MR.strings.review_prompt_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(MR.strings.review_prompt_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.review_prompt_leave_feedback),
                onClick = component::onLeaveFeedbackClicked,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryWarmSandButton(
                text = stringResource(MR.strings.review_prompt_dont_show),
                onClick = component::onDontShowAgainClicked,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The folio tile: a Terracotta notch card carrying the asterisk mark. */
@Composable
private fun AnthropicMark() {
    val ink = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = Modifier
            .padding(top = 10.dp)
            .size(64.dp)
            .clip(NotchShape(cornerRadius = 16.dp, notch = 14.dp))
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val stroke = 2.4.dp.toPx()
            listOf(
                Offset(center.x, 0f) to Offset(center.x, size.height),
                Offset(0f, center.y) to Offset(size.width, center.y),
                Offset(size.width * 0.16f, size.height * 0.16f) to Offset(size.width * 0.84f, size.height * 0.84f),
                Offset(size.width * 0.84f, size.height * 0.16f) to Offset(size.width * 0.16f, size.height * 0.84f),
            ).forEach { (start, end) ->
                drawLine(color = ink, start = start, end = end, strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
    }
}
