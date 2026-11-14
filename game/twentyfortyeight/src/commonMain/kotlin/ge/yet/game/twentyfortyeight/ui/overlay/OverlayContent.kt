package ge.yet.game.twentyfortyeight.ui.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.common.utils.formatScore
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.twentyfortyeight.component.overlay.OverlayComponent
import ge.yet.game.twentyfortyeight.generated.resources.MR
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_best
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_cancel
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_continue_game
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_restart
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_restart_confirmation_body
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_restart_confirmation_title
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_score
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_victory
import ge.yet.game.twentyfortyeight.ui.common.movesValue
import ge.yet.game.twentyfortyeight.ui.motion.MotionPolicy
import ge.yet.game.twentyfortyeight.ui.motion.finiteEntryReveal
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.button.SecondaryWarmSandButton
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun OverlayContent(
    component: OverlayComponent,
    modifier: Modifier = Modifier,
    victoryFocusRequester: FocusRequester? = null,
) {
    when (component) {
        is OverlayComponent.Victory -> {
            val model by component.model.subscribeAsState()
            VictoryOverlay(
                model = model,
                onContinue = component::onContinueRequested,
                onRestart = component::onRestartRequested,
                onDismiss = component::onDismissRequested,
                modifier = modifier,
                focusRequester = victoryFocusRequester,
            )
        }
        is OverlayComponent.RestartConfirmation -> {
            val model by component.model.subscribeAsState()
            RestartConfirmationOverlay(
                model = model,
                onConfirm = component::onConfirmRequested,
                onDismiss = component::onDismissRequested,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun VictoryOverlay(
    model: OverlayComponent.Model.Victory,
    onContinue: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    ClaudeBottomSheet(onDismiss = onDismiss, modifier = modifier) {
        OverlayColumn {
            Text(
                text = stringResource(MR.strings.twentyfortyeight_victory),
                modifier = Modifier
                    .then(
                        focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier,
                    )
                    .focusable()
                    .semantics { traversalIndex = 5f }
                    .finiteEntryReveal(
                        normalDurationMs = MotionPolicy.Normal.crownMs,
                        delayMs = 0,
                    ),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OverlayStatisticRow(
                stringResource(MR.strings.twentyfortyeight_score),
                model.score.formatScore(),
                Modifier.finiteEntryReveal(
                    normalDurationMs = MotionPolicy.Normal.crownMs,
                    delayMs = 40,
                ),
            )
            OverlayStatisticRow(
                stringResource(MR.strings.twentyfortyeight_best),
                model.bestScore.formatScore(),
                Modifier.finiteEntryReveal(
                    normalDurationMs = MotionPolicy.Normal.crownMs,
                    delayMs = 60,
                ),
            )
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.twentyfortyeight_continue_game),
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .finiteEntryReveal(
                        normalDurationMs = MotionPolicy.Normal.crownMs,
                        delayMs = MotionPolicy.Normal.victoryMaxStaggerMs,
                    ),
            )
            SecondaryWarmSandButton(
                text = stringResource(MR.strings.twentyfortyeight_restart),
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .finiteEntryReveal(
                        normalDurationMs = MotionPolicy.Normal.crownMs,
                        delayMs = MotionPolicy.Normal.victoryMaxStaggerMs,
                    ),
            )
        }
    }
}

@Composable
private fun RestartConfirmationOverlay(
    model: OverlayComponent.Model.RestartConfirmation,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ClaudeBottomSheet(onDismiss = onDismiss, modifier = modifier) {
        OverlayColumn {
            Text(
                text = stringResource(MR.strings.twentyfortyeight_restart_confirmation_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    MR.strings.twentyfortyeight_restart_confirmation_body,
                    model.score.formatScore(),
                    movesValue(model.successfulMovesInRun),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.twentyfortyeight_restart),
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryWarmSandButton(
                text = stringResource(MR.strings.twentyfortyeight_cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OverlayColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
private fun OverlayStatisticRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
