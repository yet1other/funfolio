package ge.yet.game.dominoes.ui.screen.root

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.component.root.RootComponent
import ge.yet.game.dominoes.domain.model.DominoesSetup
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_mode_tab
import ge.yet.game.dominoes.generated.resources.dominoes_opponents

@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    Box(modifier = modifier)
}

internal const val TopBarLabelTag = "dominoes_top_bar_label"

/** The host toolbar's centre tab, the only place the mode and level show: "3 opponents · level 2". */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val game = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Game)?.component } ?: return
    val state by game.model.subscribeAsState()
    val record = state.record ?: return
    if (state.loading || state.preview) return
    Text(modeTabText(record.setup), modifier = Modifier.testTag(TopBarLabelTag), maxLines = 1)
}

@Composable
internal fun modeTabText(setup: DominoesSetup): String = stringResource(
    MR.strings.dominoes_mode_tab,
    pluralStringResource(MR.plurals.dominoes_opponents, setup.opponents, setup.opponents),
    setup.level.number,
)
