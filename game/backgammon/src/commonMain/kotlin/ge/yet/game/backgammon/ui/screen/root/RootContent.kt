package ge.yet.game.backgammon.ui.screen.root

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.component.root.RootComponent
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_level_tab
import ge.yet.game.backgammon.generated.resources.backgammon_mode_two_players
import ge.yet.game.backgammon.ui.common.levelName
import ge.yet.game.backgammon.ui.screen.result.BackgammonResultContent
import ge.yet.game.backgammon.ui.screen.game.BackgammonScreen
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.WarmSand

/**
 * The table is always drawn from the Game child kept at the bottom of the
 * stack; when Result is on top, the board stays exactly where it was (rows
 * faded out, input off) and the result panel fades in over it.
 */
@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    val game = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Game)?.component }
    val resultShown = stack.active.instance is RootComponent.Child.Result
    Box(modifier) {
        if (game != null) {
            BackgammonScreen(game, Modifier.fillMaxSize(), chromeVisible = !resultShown, interactive = !resultShown)
        }
        Children(stack = component.stack, modifier = Modifier.fillMaxSize(), animation = stackAnimation(fade())) { child ->
            when (val instance = child.instance) {
                is RootComponent.Child.Game -> Unit
                is RootComponent.Child.Result -> BackgammonResultContent(instance.component, Modifier.fillMaxSize())
            }
        }
    }
}

internal const val TopBarLabelTag = "backgammon_top_bar_label"

/**
 * The host toolbar's centre tab, the only place the mode and level show:
 * "Club · level 3" or "Two players", 11 sp semibold on WarmSand (dark #252523).
 */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val game = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Game)?.component } ?: return
    val state by game.model.subscribeAsState()
    val record = state.record ?: return
    if (state.loading) return
    BackgammonTopBarTab(modeTabText(record.setup.mode, record.setup.level), Modifier.testTag(TopBarLabelTag))
}

@Composable
internal fun BackgammonTopBarTab(text: String, modifier: Modifier = Modifier) {
    val dark = LocalFunfolioColors.current.isDark
    Text(
        text = text,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = if (dark) Ivory else AnthropicNearBlack,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(if (dark) MaterialTheme.colorScheme.outlineVariant else WarmSand, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
internal fun modeTabText(mode: BackgammonMode, level: BackgammonAiLevel): String =
    if (mode == BackgammonMode.AI) {
        stringResource(MR.strings.backgammon_level_tab, stringResource(levelName(level)), level.number)
    } else {
        stringResource(MR.strings.backgammon_mode_two_players)
    }
