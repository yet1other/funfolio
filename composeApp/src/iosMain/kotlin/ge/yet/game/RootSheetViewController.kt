package ge.yet.game

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeUIViewController
import ge.yet.game.feature.root.RootComponent
import ge.yet.game.screen.root.RootSheet
import ge.yet.game.uikit.theme.FunfolioTheme
import platform.UIKit.UIViewController

/**
 * Root's Compose sheets (Settings and Review) in a transparent view controller that
 * SwiftUI presents over the whole app while `sheetSlot` holds a child, so a sheet
 * survives Root navigating to Catalog during a game-data reset.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun RootSheetViewController(root: RootComponent): UIViewController =
    ComposeUIViewController(configure = { opaque = false }) {
        val darkTheme by root.darkTheme.collectAsState()
        FunfolioTheme(darkTheme = darkTheme) {
            RootSheet(component = root)
        }
    }
