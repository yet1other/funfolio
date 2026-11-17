package ge.yet.game.checkers

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.checkers.component.root.RootComponent
import ge.yet.game.checkers.ui.screen.root.RootContent
import ge.yet.game.checkers.ui.screen.root.RootTopBarContent
import ge.yet.game.miniapp.compose.DelegatingMiniAppSession

class CheckersSession internal constructor(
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
