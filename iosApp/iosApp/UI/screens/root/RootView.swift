import ComposeApp
import SwiftUI

/// The root (`RootComponent.stack`): Catalog at the bottom and a running MiniApp pushed over it, mapped by
/// `StackView`. Root's sheets (Settings, Review) stay Compose and are presented over everything while
/// `sheetSlot` holds a child. Navigation decisions stay in Kotlin; this view only mirrors them.
struct RootView: View {
    let root: RootComponent
    let chrome: SystemChrome

    @StateValue private var stack: ChildStack<AnyObject, RootComponentChild>
    @StateValue private var sheet: ChildSlot<AnyObject, RootComponentSheetChild>
    @StateObject private var darkTheme: ObservableValue<KotlinBoolean>

    init(root: RootComponent, chrome: SystemChrome) {
        self.root = root
        self.chrome = chrome
        _stack = StateValue(root.stack)
        _sheet = StateValue(root.sheetSlot)
        _darkTheme = StateObject(wrappedValue: ObservableValue(IosRootBindingsKt.DarkTheme(root: root)))
    }

    private var catalogIsActive: Bool { stack.active.instance is RootComponentChildCatalog }

    var body: some View {
        StackView(
            root.stack,
            // Root has one level above Catalog; only a real pop is a Back, which the session may still consume
            // (StackView then pushes the running MiniApp again).
            onBack: { toIndex in
                if toIndex < Int32(stack.items.count - 1) { root.onBackClicked() }
            }
        ) { child in
            switch child {
            case let catalog as RootComponentChildCatalog:
                CatalogView(component: catalog.component)
            case let running as RootComponentChildRunningMiniApp:
                MiniAppView(root: root, child: running, chrome: chrome)
            default:
                EmptyView()
            }
        }
        .background(RootSheetPresenter(root: root, isPresented: sheet.child != nil))
        .tint(FunfolioTheme.accent)
        .onAppear(perform: applyTheme)
        .onChange(of: darkTheme.bool) { _ in applyTheme() }
        .onChange(of: catalogIsActive) { _ in applyTheme() }
    }

    /// The Settings theme on every window (the Compose overlay included); native screens follow it, a running
    /// MiniApp reports its own status-bar icons from Compose.
    private func applyTheme() {
        let style: UIUserInterfaceStyle = darkTheme.bool ? .dark : .light
        for scene in UIApplication.shared.connectedScenes {
            (scene as? UIWindowScene)?.windows.forEach { $0.overrideUserInterfaceStyle = style }
        }
        if catalogIsActive { chrome.update(darkIcons: !darkTheme.bool) }
    }
}
