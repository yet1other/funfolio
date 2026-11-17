package ge.yet.game.checkers.ui.screen.root

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ge.yet.game.checkers.component.root.RootComponent

@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    Box(modifier = modifier)
}

@Composable
internal fun RootTopBarContent(component: RootComponent) = Unit
