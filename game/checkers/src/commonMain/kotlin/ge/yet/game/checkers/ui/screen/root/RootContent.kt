package ge.yet.game.checkers.ui.screen.root

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.component.root.RootComponent
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_level_tab
import ge.yet.game.checkers.generated.resources.checkers_mode_two_players
import ge.yet.game.checkers.ui.common.levelRes
import ge.yet.game.checkers.ui.common.rememberCheckersChromeColors
import ge.yet.game.checkers.ui.screen.game.CheckersScreen
import ge.yet.game.checkers.ui.screen.result.CheckersResultContent

/**
 * The Playing screen is always drawn from the Playing child kept at the bottom
 * of the stack; when Result is on top, the board stays exactly where it was
 * (chrome faded out, input off) and the result panel fades in over it.
 */
@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    val playing = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Playing)?.component }
    val resultShown = stack.active.instance is RootComponent.Child.Result
    Box(modifier) {
        if (playing != null) {
            CheckersScreen(playing, Modifier.fillMaxSize(), chromeVisible = !resultShown, interactive = !resultShown)
        }
        Children(stack = component.stack, modifier = Modifier.fillMaxSize(), animation = stackAnimation(fade())) { child ->
            when (val instance = child.instance) {
                is RootComponent.Child.Playing -> Unit
                is RootComponent.Child.Result -> CheckersResultContent(component = instance.component, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

internal const val TopBarLabelTag = "checkers_top_bar_label"

/**
 * The host toolbar's centre tab (canvas `.bar .tab`): the level ("Club ·
 * level 3") or "Two players". It stays over the result panel, which keeps the
 * host bar.
 */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val playing = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Playing)?.component } ?: return
    val state by playing.model.subscribeAsState()
    val position = state.position ?: return
    if (state.loading || state.tutorial != null) return
    val setup = position.setup
    val text = if (setup.mode == CheckersMode.AI) {
        stringResource(MR.strings.checkers_level_tab, stringResource(levelRes(setup.level)), setup.level.number)
    } else {
        stringResource(MR.strings.checkers_mode_two_players)
    }
    CheckersTopBarTab(text, Modifier.testTag(TopBarLabelTag))
}

/** The host-bar centre tab itself: 11 sp semibold on WarmSand (dark #252523). */
@Composable
internal fun CheckersTopBarTab(text: String, modifier: Modifier = Modifier) {
    val chrome = rememberCheckersChromeColors()
    Text(
        text = text,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = if (chrome.isDark) chrome.secondaryInk else chrome.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(chrome.button, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    )
}
