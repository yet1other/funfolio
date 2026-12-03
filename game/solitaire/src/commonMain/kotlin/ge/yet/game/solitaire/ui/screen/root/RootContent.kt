package ge.yet.game.solitaire.ui.screen.root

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
import com.app.common.decompose.firstInstanceOf
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.solitaire.component.root.RootComponent
import ge.yet.game.solitaire.ui.common.modeText
import ge.yet.game.solitaire.ui.screen.game.SolitaireScreen
import ge.yet.game.solitaire.ui.screen.result.SolitaireResultContent
import ge.yet.game.solitaire.ui.table.rememberSolitaireColors

/**
 * The table is always drawn from the Game child kept at the bottom of the stack; the result
 * panel fades in over it, with the actions faded out and the table still.
 */
@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    val game = stack.firstInstanceOf<RootComponent.Child.Game>()?.component
    Box(modifier) {
        if (game != null) SolitaireScreen(game, Modifier.fillMaxSize(), chromeVisible = stack.active.instance is RootComponent.Child.Game)
        Children(stack = component.stack, modifier = Modifier.fillMaxSize(), animation = stackAnimation(fade())) { child ->
            when (val instance = child.instance) {
                is RootComponent.Child.Game -> Unit
                is RootComponent.Child.Result -> SolitaireResultContent(instance.component, Modifier.fillMaxSize())
            }
        }
    }
}

internal const val TopBarLabelTag = "solitaire_top_bar_label"

/** The host toolbar's centre tab, the only place the draw mode shows. */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val game = stack.firstInstanceOf<RootComponent.Child.Game>()?.component ?: return
    val state by game.model.subscribeAsState()
    val mode = state.mode ?: return
    if (state.loading || state.preview) return
    val colors = rememberSolitaireColors()
    Text(
        text = modeText(mode),
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .testTag(TopBarLabelTag)
            .background(colors.chip, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
