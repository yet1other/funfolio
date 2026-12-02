package ge.yet.game.solitaire

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.miniapp.compose.DelegatingMiniAppSession
import ge.yet.game.solitaire.component.root.RootComponent
import ge.yet.game.solitaire.ui.screen.root.RootContent
import ge.yet.game.solitaire.ui.screen.root.RootTopBarContent

class SolitaireSession internal constructor(
    private val component: RootComponent,
) : DelegatingMiniAppSession(
    frameMode = component.frameMode,
    wantsBanner = true,
    onBack = component::handleBack,
) {
    /** The mode tab: "Draw 1" or "Draw 3". */
    @Composable
    override fun TopBarContent() {
        RootTopBarContent(component)
    }

    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
