package ge.yet.game.poker

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.miniapp.compose.DelegatingMiniAppSession
import ge.yet.game.poker.component.root.RootComponent
import ge.yet.game.poker.ui.screen.root.RootContent
import ge.yet.game.poker.ui.screen.root.RootTopBarContent

class PokerSession internal constructor(
    private val component: RootComponent,
) : DelegatingMiniAppSession(
    frameMode = component.frameMode,
    wantsBanner = true,
    onBack = component::handleBack,
) {
    /** The mode tab: "6 seats · Steady". */
    @Composable
    override fun TopBarContent() {
        RootTopBarContent(component)
    }

    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
