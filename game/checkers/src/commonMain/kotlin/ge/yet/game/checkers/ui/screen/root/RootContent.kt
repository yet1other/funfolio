package ge.yet.game.checkers.ui.screen.root

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.component.root.RootComponent
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_level_label
import ge.yet.game.checkers.generated.resources.checkers_mode_two_players
import ge.yet.game.checkers.ui.common.levelRes
import ge.yet.game.checkers.ui.screen.game.CheckersScreen
import ge.yet.game.checkers.ui.screen.result.CheckersResultContent

@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    // The final board under the result panel comes from the Playing child kept in the back stack.
    val playing = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Playing)?.component }
    Children(stack = component.stack, modifier = modifier, animation = stackAnimation(fade())) { child ->
        when (val instance = child.instance) {
            is RootComponent.Child.Playing -> CheckersScreen(instance.component, Modifier.fillMaxSize())
            is RootComponent.Child.Result -> CheckersResultContent(
                component = instance.component,
                playing = playing,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal const val TopBarLabelTag = "checkers_top_bar_label"

/** The host toolbar's centre: the opponent ("Level 2 · Casual" or "Two players"). */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val playing = (stack.active.instance as? RootComponent.Child.Playing)?.component ?: return
    val state by playing.model.subscribeAsState()
    val position = state.position ?: return
    if (state.loading || state.tutorial != null) return
    val setup = position.setup
    val text = if (setup.mode == CheckersMode.AI) {
        stringResource(MR.strings.checkers_level_label, setup.level.number, stringResource(levelRes(setup.level)))
    } else {
        stringResource(MR.strings.checkers_mode_two_players)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .testTag(TopBarLabelTag)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
