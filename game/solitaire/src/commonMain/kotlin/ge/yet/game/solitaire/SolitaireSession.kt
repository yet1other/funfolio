package ge.yet.game.solitaire

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.miniapp.compose.MiniAppSession
import ge.yet.game.solitaire.component.root.RootComponent
import ge.yet.game.solitaire.ui.screen.root.RootContent

class SolitaireSession internal constructor(
    private val component: RootComponent,
) : MiniAppSession {
    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
