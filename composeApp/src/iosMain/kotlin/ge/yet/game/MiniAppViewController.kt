package ge.yet.game

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.operator.map
import ge.yet.game.feature.root.RootComponent
import ge.yet.game.miniapp.compose.MiniAppFrameMode
import ge.yet.game.screen.FunfolioAppShell
import ge.yet.game.screen.miniapp.LocalSystemChromeReporter
import ge.yet.game.screen.miniapp.shouldUseDarkSystemIcons
import ge.yet.game.screen.root.RootChildContent
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.UIKit.UIViewController

/**
 * One running MiniApp session in Compose for the SwiftUI host. Back and Settings are
 * native toolbar items on iOS, so the Compose frame keeps only `TopBarContent`. The back
 * swipe is the system's interactive pop (with its slide and cancel), not a Compose overlay.
 */
fun MiniAppViewController(
    root: RootComponent,
    child: RootComponent.Child.RunningMiniApp,
    onSystemChromeChanged: (darkIcons: Boolean) -> Unit,
): UIViewController = ComposeUIViewController {
    CompositionLocalProvider(
        LocalSystemChromeReporter provides { background ->
            onSystemChromeChanged(shouldUseDarkSystemIcons(background))
        },
    ) {
        FunfolioAppShell(root) {
            RootChildContent(
                child = child,
                onBack = root::onBackClicked,
                onSettings = root::onSettingsClicked,
                navigationControls = false,
                frameInsets = WindowInsets.safeDrawing.withoutNavigationBar(),
            )
        }
    }
}

/**
 * The transparent native navigation bar only carries Back and Settings; the frame's own top-bar row
 * (`TopBarContent`) belongs between them, as on Android. UIKit adds the bar's height to the hosted
 * view's safe area (and a child controller cannot subtract it), so without this the Compose row sat
 * below the bar and pushed the game down by an empty strip. Only what the bar adds over the window's
 * own insets is removed; the status bar, home indicator and device side insets stay.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
private fun WindowInsets.withoutNavigationBar(): WindowInsets {
    val view = LocalUIViewController.current.view
    // Reading the insets subscribes to safe-area changes (bar shown or hidden, rotation).
    val viewTop = getTop(LocalDensity.current)
    val barHeight = remember(view, viewTop) {
        val windowTop = view.window?.safeAreaInsets?.useContents { top } ?: return@remember 0.0
        (view.safeAreaInsets.useContents { top } - windowTop).coerceAtLeast(0.0)
    }
    return exclude(WindowInsets(top = barHeight.dp))
}

/** True while the session shows a frameless screen (e.g. a result); SwiftUI then hides the native toolbar. */
fun MiniAppContentOnly(child: RootComponent.Child.RunningMiniApp): Value<Boolean> {
    val session = (child.state as? RootComponent.MiniAppState.Content)?.session
        ?: return MutableValue(false)
    return session.frameMode.map { it == MiniAppFrameMode.ContentOnly }
}
