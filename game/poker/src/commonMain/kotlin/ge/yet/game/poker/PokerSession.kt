package ge.yet.game.poker

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.miniapp.compose.DelegatingMiniAppSession
import ge.yet.game.poker.component.root.RootComponent
import ge.yet.game.poker.ui.screen.root.RootContent

class PokerSession internal constructor(
    private val component: RootComponent,
) : DelegatingMiniAppSession(
    frameMode = component.frameMode,
    wantsBanner = true,
    onBack = component::handleBack,
) {
    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
