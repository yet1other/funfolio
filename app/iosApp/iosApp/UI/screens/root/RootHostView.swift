import ComposeApp
import SwiftUI
import UIKit

/// Status-bar and toolbar icon appearance, and system edge gestures, requested by the active screen.
final class SystemChrome: ObservableObject {
    var onChange: ((Bool) -> Void)?
    var onGameEdgesChange: ((Bool) -> Void)?

    @Published private(set) var darkIcons = true

    func update(darkIcons: Bool) {
        DispatchQueue.main.async { [weak self] in
            guard let self, self.darkIcons != darkIcons else { return }
            self.darkIcons = darkIcons
            self.onChange?(darkIcons)
        }
    }

    /// While a game is on screen, touches that start at the top or bottom edge go to the game first; Notification
    /// Center and the home gesture need a second swipe, as in other full-screen games.
    func update(gameOwnsEdges: Bool) {
        onGameEdgesChange?(gameOwnsEdges)
    }
}

/// Window root: a UIKit container that owns the status-bar style and hosts `RootView`.
struct RootHostView: UIViewControllerRepresentable {
    let root: RootComponent
    let onFirstVisible: (UIViewController) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        let chrome = SystemChrome()
        let content = UIHostingController(
            rootView: RootView(root: root, chrome: chrome)
        )
        let container = HostContainerController(content: content, onFirstVisible: onFirstVisible)
        chrome.onChange = { [weak container] darkIcons in
            container?.updateStatusBarStyle(darkIcons: darkIcons)
        }
        chrome.onGameEdgesChange = { [weak container] owned in
            container?.updateGameEdges(owned: owned)
        }
        return container
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

private final class HostContainerController: UIViewController {
    private let content: UIViewController
    private let onFirstVisible: (UIViewController) -> Void
    private var didNotifyVisible = false
    private var darkStatusBarIcons = true

    override var preferredStatusBarStyle: UIStatusBarStyle {
        darkStatusBarIcons ? .darkContent : .lightContent
    }

    override var childForStatusBarStyle: UIViewController? { nil }

    private var gameOwnsEdges = false

    override var preferredScreenEdgesDeferringSystemGestures: UIRectEdge { gameOwnsEdges ? [.top, .bottom] : [] }

    override var childForScreenEdgesDeferringSystemGestures: UIViewController? { nil }

    init(content: UIViewController, onFirstVisible: @escaping (UIViewController) -> Void) {
        self.content = content
        self.onFirstVisible = onFirstVisible
        super.init(nibName: nil, bundle: nil)
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        addChild(content)
        view.addSubview(content.view)
        content.view.translatesAutoresizingMaskIntoConstraints = false
        NSLayoutConstraint.activate([
            content.view.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            content.view.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            content.view.topAnchor.constraint(equalTo: view.topAnchor),
            content.view.bottomAnchor.constraint(equalTo: view.bottomAnchor),
        ])
        content.didMove(toParent: self)
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        guard !didNotifyVisible else { return }
        didNotifyVisible = true
        onFirstVisible(self)
    }

    func updateStatusBarStyle(darkIcons: Bool) {
        guard darkStatusBarIcons != darkIcons else { return }
        darkStatusBarIcons = darkIcons
        setNeedsStatusBarAppearanceUpdate()
    }

    func updateGameEdges(owned: Bool) {
        guard gameOwnsEdges != owned else { return }
        gameOwnsEdges = owned
        setNeedsUpdateOfScreenEdgesDeferringSystemGestures()
    }
}
