package ge.yet.game.dominoes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.miniapp.compose.MiniAppSession
import ge.yet.game.dominoes.component.root.RootComponent
import ge.yet.game.dominoes.ui.screen.root.RootContent

class DominoesSession internal constructor(
    private val component: RootComponent,
) : MiniAppSession {
    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
