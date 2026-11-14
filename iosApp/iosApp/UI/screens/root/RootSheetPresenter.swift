import ComposeApp
import SwiftUI
import UIKit

/// Presents Root's Compose sheets (`RootSheetViewController`) in a transparent full-screen controller while
/// `sheetSlot` holds a child, and removes it otherwise. Compose draws the scrim and handles drag-to-dismiss.
struct RootSheetPresenter: UIViewControllerRepresentable {
    let root: RootComponent
    let isPresented: Bool

    func makeUIViewController(context: Context) -> AnchorController {
        AnchorController()
    }

    func updateUIViewController(_ anchor: AnchorController, context: Context) {
        anchor.update(root: root, isPresented: isPresented)
    }

    final class AnchorController: UIViewController {
        private weak var overlay: UIViewController?

        override func viewDidLoad() {
            super.viewDidLoad()
            view.isUserInteractionEnabled = false
        }

        func update(root: RootComponent, isPresented: Bool) {
            guard isPresented != (overlay != nil) else { return }
            guard isPresented else {
                overlay?.dismiss(animated: false)
                overlay = nil
                return
            }
            let sheet = RootSheetViewControllerKt.RootSheetViewController(root: root)
            sheet.view.backgroundColor = .clear
            sheet.modalPresentationStyle = .overFullScreen
            sheet.modalTransitionStyle = .crossDissolve
            overlay = sheet
            DispatchQueue.main.async { [weak self] in
                guard let self, self.overlay === sheet else { return }
                self.topPresenter(excluding: sheet).present(sheet, animated: false)
            }
        }

        private func topPresenter(excluding sheet: UIViewController) -> UIViewController {
            var presenter: UIViewController = view.window?.rootViewController ?? self
            while let next = presenter.presentedViewController, next !== sheet {
                presenter = next
            }
            return presenter
        }
    }
}
