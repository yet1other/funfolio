package ge.yet.game.chess

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.chess.component.root.RootComponent
import ge.yet.game.chess.ui.screen.root.RootContent
import ge.yet.game.chess.ui.screen.root.RootTopBarContent
import ge.yet.game.miniapp.compose.DelegatingMiniAppSession

class ChessSession internal constructor(
    private val component: RootComponent,
) : DelegatingMiniAppSession(
    frameMode = component.frameMode,
    wantsBanner = false,
    onBack = component::handleBack,
) {
    @Composable
    override fun TopBarContent() {
        RootTopBarContent(component)
    }

    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
