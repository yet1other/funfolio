package ge.yet.game.backgammon.ui.screen.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.backgammon.component.root.RootComponent
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_level_tab
import ge.yet.game.backgammon.generated.resources.backgammon_mode_two_players
import ge.yet.game.backgammon.ui.common.levelName
import ge.yet.game.backgammon.ui.placeholder.PlaceholderGameScreen
import ge.yet.game.backgammon.ui.placeholder.PlaceholderResultScreen

/** The session UI entry. For now it shows the temporary placeholder screens (`ui/placeholder`). */
@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    Box(modifier = modifier) {
        when (val child = stack.active.instance) {
            is RootComponent.Child.Game -> PlaceholderGameScreen(child.component, Modifier.fillMaxSize())
            is RootComponent.Child.Result -> PlaceholderResultScreen(child.component, Modifier.fillMaxSize())
        }
    }
}

/** The host toolbar's centre tab: the mode, "Club · level 3" or "Two players". The UI agent styles it. */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val game = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Game)?.component } ?: return
    val state by game.model.subscribeAsState()
    val record = state.record ?: return
    if (state.loading) return
    Text(text = modeTabText(record.setup.mode, record.setup.level))
}

@Composable
internal fun modeTabText(mode: BackgammonMode, level: ge.yet.game.backgammon.ai.BackgammonAiLevel): String =
    if (mode == BackgammonMode.AI) {
        stringResource(MR.strings.backgammon_level_tab, stringResource(levelName(level)), level.number)
    } else {
        stringResource(MR.strings.backgammon_mode_two_players)
    }
