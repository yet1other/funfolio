package ge.yet.game.backgammon

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.backgammon.component.root.RootComponent
import ge.yet.game.backgammon.ui.screen.root.RootContent
import ge.yet.game.backgammon.ui.screen.root.RootTopBarContent
import ge.yet.game.miniapp.compose.DelegatingMiniAppSession

class BackgammonSession internal constructor(
    private val component: RootComponent,
) : DelegatingMiniAppSession(
    frameMode = component.frameMode,
    wantsBanner = false,
    onBack = component::handleBack,
) {
    /** The mode tab: "Club · level 3" or "Two players". */
    @Composable
    override fun TopBarContent() {
        RootTopBarContent(component)
    }

    @Composable
    override fun Content(modifier: Modifier) {
        RootContent(component = component, modifier = modifier)
    }
}
