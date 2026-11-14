import ComposeApp
import SwiftUI
import UIKit

/// The native game frame: Back and Settings are standard toolbar items, so the system lays them out per device
/// (on iPhone Duo they move into the side column). The Compose session renders edge to edge underneath;
/// frameless screens (`MiniAppFrameMode.ContentOnly`) hide the toolbar.
struct MiniAppView: View {
    let root: RootComponent
    let child: RootComponentChildRunningMiniApp
    @ObservedObject var chrome: SystemChrome

    @StateObject private var contentOnly: ObservableValue<KotlinBoolean>

    init(root: RootComponent, child: RootComponentChildRunningMiniApp, chrome: SystemChrome) {
        self.root = root
        self.child = child
        self.chrome = chrome
        _contentOnly = StateObject(
            wrappedValue: ObservableValue(MiniAppViewControllerKt.MiniAppContentOnly(child: child))
        )
    }

    var body: some View {
        MiniAppComposeView(root: root, child: child, chrome: chrome)
            .ignoresSafeArea()
            .onAppear { chrome.update(gameOwnsEdges: true) }
            .onDisappear { chrome.update(gameOwnsEdges: false) }
            // Back is Kotlin's decision (the session may consume it), so the system back button is replaced by a
            // toolbar item. Hiding it disables the edge swipe; `InteractivePopEnabler` turns that back on.
            .navigationBarBackButtonHidden(true)
            .background(InteractivePopEnabler())
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(action: root.onBackClicked) {
                        Image(systemName: "chevron.backward")
                    }
                    .accessibilityLabel(MR.strings.shared.cd_back.localized)
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button(action: root.onSettingsClicked) {
                        Image(systemName: "gearshape")
                    }
                    .accessibilityLabel(MR.strings.shared.cd_settings.localized)
                }
            }
            .toolbarBackground(.hidden, for: .navigationBar)
            // Icons follow the session background reported by Compose.
            .toolbarColorScheme(chrome.darkIcons ? .light : .dark, for: .navigationBar)
            .toolbar(contentOnly.bool ? .hidden : .visible, for: .navigationBar)
    }
}

/// Hosts one running MiniApp session in its own Compose view controller.
private struct MiniAppComposeView: UIViewControllerRepresentable {
    let root: RootComponent
    let child: RootComponentChildRunningMiniApp
    let chrome: SystemChrome

    func makeUIViewController(context: Context) -> UIViewController {
        let controller = MiniAppViewControllerKt.MiniAppViewController(root: root, child: child) { [chrome] darkIcons in
            chrome.update(darkIcons: darkIcons.boolValue)
        }
        // Game layouts are tuned for the default text size.
        controller.view.minimumContentSizeCategory = .large
        controller.view.maximumContentSizeCategory = .large
        return controller
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// Restores the system edge-swipe back (interactive, with its slide and cancel) on a screen whose back button is
/// hidden. A completed swipe pops the `NavigationStack` path, which `StackView` reports to Kotlin as Back.
private struct InteractivePopEnabler: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> Controller { Controller() }

    func updateUIViewController(_ uiViewController: Controller, context: Context) {}

    final class Controller: UIViewController, UIGestureRecognizerDelegate {
        override func viewDidAppear(_ animated: Bool) {
            super.viewDidAppear(animated)
            guard let pop = navigationController?.interactivePopGestureRecognizer else { return }
            pop.delegate = self
            pop.isEnabled = true
        }

        func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
            (navigationController?.viewControllers.count ?? 0) > 1
        }
    }
}
