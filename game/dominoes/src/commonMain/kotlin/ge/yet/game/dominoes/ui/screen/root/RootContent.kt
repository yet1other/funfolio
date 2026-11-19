package ge.yet.game.dominoes.ui.screen.root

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
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.component.root.RootComponent
import ge.yet.game.dominoes.domain.model.DominoesSetup
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_mode_tab
import ge.yet.game.dominoes.generated.resources.dominoes_opponents
import ge.yet.game.dominoes.ui.screen.game.DominoesScreen
import ge.yet.game.dominoes.ui.screen.result.DominoesMatchResultContent
import ge.yet.game.dominoes.ui.screen.result.DominoesRoundResultContent
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.WarmSand

/**
 * The table is always drawn from the Game child kept at the bottom of the
 * stack; when a result is on top, the mat stays exactly where it was (rows
 * faded out, input off) and the result panel fades in over it.
 */
@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    val game = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Game)?.component }
    val resultShown = stack.active.instance !is RootComponent.Child.Game
    Box(modifier) {
        if (game != null) {
            DominoesScreen(game, Modifier.fillMaxSize(), chromeVisible = !resultShown, interactive = !resultShown)
        }
        Children(stack = component.stack, modifier = Modifier.fillMaxSize(), animation = stackAnimation(fade())) { child ->
            when (val instance = child.instance) {
                is RootComponent.Child.Game -> Unit
                is RootComponent.Child.RoundResult -> DominoesRoundResultContent(instance.component, Modifier.fillMaxSize())
                is RootComponent.Child.MatchResult -> DominoesMatchResultContent(instance.component, Modifier.fillMaxSize())
            }
        }
    }
}

internal const val TopBarLabelTag = "dominoes_top_bar_label"

/**
 * The host toolbar's centre tab, the only place the opponent count and the
 * level show: "3 opponents · level 2", 11 sp semibold on WarmSand (dark #252523).
 */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val game = stack.items.firstNotNullOfOrNull { (it.instance as? RootComponent.Child.Game)?.component } ?: return
    val state by game.model.subscribeAsState()
    val record = state.record ?: return
    if (state.loading || state.preview) return
    val dark = LocalFunfolioColors.current.isDark
    Text(
        text = modeTabText(record.setup),
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = if (dark) Ivory else AnthropicNearBlack,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .testTag(TopBarLabelTag)
            .background(if (dark) MaterialTheme.colorScheme.outlineVariant else WarmSand, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
internal fun modeTabText(setup: DominoesSetup): String = stringResource(
    MR.strings.dominoes_mode_tab,
    pluralStringResource(MR.plurals.dominoes_opponents, setup.opponents, setup.opponents),
    setup.level.number,
)
