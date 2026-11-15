package ge.yet.game.chess

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.miniapp.compose.MiniAppSession
import ge.yet.game.chess.component.root.RootComponent
import ge.yet.game.chess.ui.screen.root.RootContent

class ChessSession internal constructor(
    private val component: RootComponent,
) : MiniAppSession {
    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
