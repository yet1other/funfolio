package ge.yet.game.dominoes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.dominoes.component.root.RootComponent
import ge.yet.game.dominoes.ui.screen.root.RootContent
import ge.yet.game.dominoes.ui.screen.root.RootTopBarContent
import ge.yet.game.miniapp.compose.DelegatingMiniAppSession

class DominoesSession internal constructor(
    private val component: RootComponent,
) : DelegatingMiniAppSession(
    frameMode = component.frameMode,
    wantsBanner = false,
    onBack = component::handleBack,
) {
    /** The mode tab: "3 opponents · level 2". */
    @Composable
    override fun TopBarContent() {
        RootTopBarContent(component)
    }

    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
