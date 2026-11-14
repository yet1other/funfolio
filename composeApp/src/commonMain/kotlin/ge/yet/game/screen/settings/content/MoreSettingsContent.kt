package ge.yet.game.screen.settings.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import funfolio.composeapp.generated.resources.MR
import funfolio.composeapp.generated.resources.advertising
import funfolio.composeapp.generated.resources.advertising_disabled_subtitle
import funfolio.composeapp.generated.resources.advertising_enabled_subtitle
import funfolio.composeapp.generated.resources.github
import funfolio.composeapp.generated.resources.github_subtitle
import funfolio.composeapp.generated.resources.more
import funfolio.composeapp.generated.resources.open_source_libraries
import funfolio.composeapp.generated.resources.open_source_libraries_subtitle
import funfolio.composeapp.generated.resources.privacy_policy
import funfolio.composeapp.generated.resources.privacy_policy_subtitle
import funfolio.composeapp.generated.resources.support_game
import funfolio.composeapp.generated.resources.support_game_subtitle
import funfolio.composeapp.generated.resources.delete_game_data
import funfolio.composeapp.generated.resources.delete_game_data_subtitle
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.app.common.config.AppConfig
import ge.yet.game.feature.settings.more.MoreSettingsComponent
import ge.yet.game.uikit.components.icon.Github
import ge.yet.game.uikit.components.icon.OpenInNew
import ge.yet.game.uikit.components.icon.PrivacyTip
import ge.yet.game.uikit.components.icon.Settings
import ge.yet.game.screen.settings.SettingsDivider
import ge.yet.game.screen.settings.SettingsHeader
import ge.yet.game.screen.settings.SettingsLinkRow
import ge.yet.game.screen.settings.SettingsToggleRow
import dev.icerock.moko.resources.compose.stringResource

@Composable
fun MoreSettingsContent(component: MoreSettingsComponent) {
    val uriHandler = LocalUriHandler.current
    val model by component.model.subscribeAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        SettingsHeader(
            title = stringResource(MR.strings.more),
            onBackClicked = component::onBackClicked,
        )

        Spacer(Modifier.height(12.dp))

        SettingsToggleRow(
            icon = Settings,
            title = stringResource(MR.strings.advertising),
            subtitle = stringResource(
                if (model.adsEnabled) {
                    MR.strings.advertising_enabled_subtitle
                } else {
                    MR.strings.advertising_disabled_subtitle
                },
            ),
            checked = model.adsEnabled,
            onCheckedChange = component::onAdsToggled,
        )

        SettingsDivider()

        SettingsLinkRow(
            icon = PrivacyTip,
            title = stringResource(MR.strings.privacy_policy),
            subtitle = stringResource(MR.strings.privacy_policy_subtitle),
            external = true,
            onClick = { uriHandler.openUri(AppConfig.PRIVACY_POLICY_URL) },
        )

        SettingsDivider()

        if (model.adsEnabled) {
            SettingsLinkRow(
                icon = Github,
                title = stringResource(MR.strings.github),
                subtitle = stringResource(MR.strings.github_subtitle),
                external = true,
                onClick = { uriHandler.openUri(AppConfig.GITHUB_URL) },
            )
        } else {
            SettingsLinkRow(
                icon = Github,
                title = stringResource(MR.strings.support_game),
                subtitle = stringResource(MR.strings.support_game_subtitle),
                external = true,
                onClick = {
                    component.onSupportClicked()
                    uriHandler.openUri(AppConfig.GITHUB_SUPPORT_URL)
                },
            )
        }

        SettingsDivider()

        SettingsLinkRow(
            icon = OpenInNew,
            title = stringResource(MR.strings.open_source_libraries),
            subtitle = stringResource(MR.strings.open_source_libraries_subtitle),
            external = false,
            onClick = component::onLibrariesClicked,
        )

        SettingsDivider()

        SettingsLinkRow(
            icon = Settings,
            title = stringResource(MR.strings.delete_game_data),
            subtitle = stringResource(MR.strings.delete_game_data_subtitle),
            external = false,
            destructive = true,
            onClick = component::onResetGameDataClicked,
        )

        Spacer(Modifier.height(28.dp))
    }
}
