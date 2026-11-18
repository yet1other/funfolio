package ge.yet.game.backgammon

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.miniapp.compose.MiniAppSession
import ge.yet.game.backgammon.component.root.RootComponent
import ge.yet.game.backgammon.ui.screen.root.RootContent

class BackgammonSession internal constructor(
    private val component: RootComponent,
) : MiniAppSession {
    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
