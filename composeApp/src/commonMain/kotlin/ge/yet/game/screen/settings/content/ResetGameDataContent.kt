package ge.yet.game.screen.settings.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import funfolio.composeapp.generated.resources.MR
import funfolio.composeapp.generated.resources.cancel
import funfolio.composeapp.generated.resources.clear_game_data_action
import funfolio.composeapp.generated.resources.clear_game_data_body
import funfolio.composeapp.generated.resources.clear_game_data_preferences_kept
import funfolio.composeapp.generated.resources.clear_game_data_title
import funfolio.composeapp.generated.resources.clearing_game_data
import funfolio.composeapp.generated.resources.done
import funfolio.composeapp.generated.resources.game_data_clear_failed
import funfolio.composeapp.generated.resources.game_data_cleared
import funfolio.composeapp.generated.resources.retry
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.feature.settings.reset.ResetGameDataComponent
import ge.yet.game.screen.settings.SettingsHeader
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.button.SecondaryWarmSandButton
import dev.icerock.moko.resources.compose.stringResource

@Composable
fun ResetGameDataContent(
    component: ResetGameDataComponent,
    modifier: Modifier = Modifier,
) {
    val model by component.model.subscribeAsState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        SettingsHeader(
            title = stringResource(MR.strings.clear_game_data_title),
            onBackClicked = component::onBackClicked,
        )
        Spacer(Modifier.height(24.dp))

        when (val status = model.status) {
            ResetGameDataComponent.Status.Confirming -> ConfirmingContent(component)
            ResetGameDataComponent.Status.Clearing -> ClearingContent()
            ResetGameDataComponent.Status.Success -> SuccessContent(component)
            is ResetGameDataComponent.Status.PartialFailure -> FailureContent(component, status)
        }
    }
}

/** Each reset state is one lg 22 card with a hairline, as on the Shell board. */
@Composable
private fun ResetCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun ConfirmingContent(component: ResetGameDataComponent) {
    ResetCard {
        Text(
            text = stringResource(MR.strings.clear_game_data_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(MR.strings.clear_game_data_preferences_kept),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryWarmSandButton(
                text = stringResource(MR.strings.cancel),
                onClick = component::onBackClicked,
                modifier = Modifier.weight(1f),
            )
            // Destructive: Crimson with a verb.
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.clear_game_data_action),
                onClick = component::onConfirmClicked,
                isError = true,
                modifier = Modifier.weight(1f).testTag("clear_game_data_confirm"),
            )
        }
    }
}

@Composable
private fun ClearingContent() {
    ResetCard(modifier = Modifier.testTag("clear_game_data_progress")) {
        Text(
            text = stringResource(MR.strings.clearing_game_data),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        // The reset reports no per-game progress yet, so the bar is indeterminate.
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun SuccessContent(component: ResetGameDataComponent) {
    ResetCard {
        Text(
            text = stringResource(MR.strings.game_data_cleared),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        PrimaryTerracottaButton(
            text = stringResource(MR.strings.done),
            onClick = component::onBackClicked,
            modifier = Modifier.fillMaxWidth().testTag("clear_game_data_done"),
        )
    }
}

@Composable
private fun FailureContent(
    component: ResetGameDataComponent,
    status: ResetGameDataComponent.Status.PartialFailure,
) {
    ResetCard {
        Text(
            text = stringResource(MR.strings.game_data_clear_failed),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = status.failedMiniAppIds.map { it.value }.sorted().joinToString(separator = "\n"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("clear_game_data_failed_ids"),
        )
        Spacer(Modifier.height(4.dp))
        SecondaryWarmSandButton(
            text = stringResource(MR.strings.retry),
            onClick = component::onRetryClicked,
            modifier = Modifier.fillMaxWidth().testTag("clear_game_data_retry"),
        )
        PrimaryTerracottaButton(
            text = stringResource(MR.strings.done),
            onClick = component::onBackClicked,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
