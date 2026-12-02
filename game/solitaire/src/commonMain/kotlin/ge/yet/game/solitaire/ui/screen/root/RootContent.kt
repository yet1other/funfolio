package ge.yet.game.solitaire.ui.screen.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.app.common.decompose.firstInstanceOf
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.solitaire.component.root.RootComponent
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_draw_1
import ge.yet.game.solitaire.generated.resources.solitaire_draw_3
import ge.yet.game.solitaire.ui.placeholder.SolitairePlaceholderResult
import ge.yet.game.solitaire.ui.placeholder.SolitairePlaceholderScreen

/** Stage 4 shows the placeholder screen; stage 5 replaces this body with the table design. */
@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    val game = stack.firstInstanceOf<RootComponent.Child.Game>()?.component
    Box(modifier) {
        when (val active = stack.active.instance) {
            is RootComponent.Child.Game -> if (game != null) SolitairePlaceholderScreen(game, Modifier.fillMaxSize())
            is RootComponent.Child.Result -> SolitairePlaceholderResult(active.component, Modifier.fillMaxSize())
        }
    }
}

internal const val TopBarLabelTag = "solitaire_top_bar_label"

/** The host toolbar's centre tab: the deal's draw mode, "Draw 1" or "Draw 3". */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val game = stack.firstInstanceOf<RootComponent.Child.Game>()?.component ?: return
    val state by game.model.subscribeAsState()
    val mode = state.mode ?: return
    if (state.loading || state.preview) return
    Text(text = modeTabText(mode), maxLines = 1, modifier = Modifier.testTag(TopBarLabelTag))
}

@Composable
internal fun modeTabText(mode: DrawMode): String =
    stringResource(if (mode == DrawMode.DRAW_1) MR.strings.solitaire_draw_1 else MR.strings.solitaire_draw_3)
