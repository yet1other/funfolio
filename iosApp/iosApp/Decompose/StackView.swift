import ComposeApp
import SwiftUI
import UIKit

/// A Decompose `ChildStack` as a SwiftUI `NavigationStack`. The stack's own `Child` items are the path: they are Kotlin
/// objects and therefore already `Hashable`. A system pop (back button or swipe) calls `onBack` with the new top index;
/// Kotlin decides what happens. iOS 16.0 falls back to a `UINavigationController`.
struct StackView<T: AnyObject, Content: View>: View {
    @StateValue var stackValue: ChildStack<AnyObject, T>

    var onBack: (_ toIndex: Int32) -> Void

    @ViewBuilder var childContent: (T) -> Content

    private var stack: [ChildCreated<AnyObject, T>] { stackValue.items }

    var body: some View {
        if #available(iOS 16.1, *) {
            NavigationStack(
                path: Binding(
                    get: { Array(stack.dropFirst()) },
                    set: { updatedPath in onBack(Int32(updatedPath.count)) }
                )
            ) {
                if let first = stack.first?.instance {
                    childContent(first)
                        .navigationDestination(for: ChildCreated<AnyObject, T>.self) {
                            childContent($0.instance)
                        }
                }
            }
        } else {
            StackInteropView(
                components: stack.map { $0.instance },
                onBack: onBack,
                childContent: childContent
            )
        }
    }
}

private struct StackInteropView<T: AnyObject, Content: View>: UIViewControllerRepresentable {
    var components: [T]
    var onBack: (_ toIndex: Int32) -> Void
    var childContent: (T) -> Content

    func makeCoordinator() -> Coordinator {
        Coordinator(self)
    }

    func makeUIViewController(context: Context) -> UINavigationController {
        context.coordinator.syncChanges(self)
        return UINavigationController(rootViewController: context.coordinator.viewControllers.first!)
    }

    func updateUIViewController(_ navigationController: UINavigationController, context: Context) {
        context.coordinator.syncChanges(self)
        navigationController.setViewControllers(context.coordinator.viewControllers, animated: true)
    }

    private func createViewController(_ component: T, _ coordinator: Coordinator) -> NavigationItemHostingController {
        let controller = NavigationItemHostingController(rootView: childContent(component))
        controller.coordinator = coordinator
        controller.component = component
        controller.onBack = onBack
        return controller
    }

    final class Coordinator: NSObject {
        var parent: StackInteropView<T, Content>
        var viewControllers = [NavigationItemHostingController]()
        var preservedComponents = [T]()

        init(_ parent: StackInteropView<T, Content>) {
            self.parent = parent
        }

        func syncChanges(_ parent: StackInteropView<T, Content>) {
            self.parent = parent
            let count = max(preservedComponents.count, parent.components.count)
            for i in 0..<count {
                if i >= parent.components.count {
                    viewControllers.removeLast()
                } else if i >= preservedComponents.count {
                    viewControllers.append(parent.createViewController(parent.components[i], self))
                } else if parent.components[i] !== preservedComponents[i] {
                    viewControllers[i] = parent.createViewController(parent.components[i], self)
                }
            }
            preservedComponents = parent.components
        }
    }

    final class NavigationItemHostingController: UIHostingController<Content> {
        fileprivate(set) weak var coordinator: Coordinator?
        fileprivate(set) var component: T?
        fileprivate(set) var onBack: ((_ toIndex: Int32) -> Void)?

        override func viewDidAppear(_ animated: Bool) {
            super.viewDidAppear(animated)
            guard let components = coordinator?.preservedComponents,
                  let index = components.firstIndex(where: { $0 === component })
            else { return }
            if index < components.count - 1 {
                onBack?(Int32(index))
            }
        }
    }
}
