import ComposeApp
import SwiftUI
import UIKit

/// A Decompose `ChildStack` as a SwiftUI `NavigationStack`. The stack's own `Child` items are the path: they are Kotlin
/// objects and therefore already `Hashable`. A system pop (back button or swipe) calls `onBack` with the new top index;
/// Kotlin decides what happens. If Kotlin keeps its stack (a session consumed Back), the popped screen is pushed again,
/// so the native stack never shows a screen Kotlin did not navigate to. iOS 16.0 falls back to a `UINavigationController`.
struct StackView<T: AnyObject, Content: View>: View {
    @StateValue private var stackValue: ChildStack<AnyObject, T>

    /// The path NavigationStack shows. It follows Kotlin, except for the moment between a system pop and Kotlin's answer.
    @State private var path: [ChildCreated<AnyObject, T>]

    private let onBack: (_ toIndex: Int32) -> Void

    private let childContent: (T) -> Content

    init(
        _ value: Value<ChildStack<AnyObject, T>>,
        onBack: @escaping (_ toIndex: Int32) -> Void,
        @ViewBuilder childContent: @escaping (T) -> Content
    ) {
        _stackValue = StateValue(value)
        _path = State(initialValue: Array(value.value.items.dropFirst()))
        self.onBack = onBack
        self.childContent = childContent
    }

    private var stack: [ChildCreated<AnyObject, T>] { stackValue.items }

    private var kotlinPath: [ChildCreated<AnyObject, T>] { Array(stack.dropFirst()) }

    var body: some View {
        if #available(iOS 16.1, *) {
            NavigationStack(
                path: Binding(
                    get: { path },
                    set: { updatedPath in
                        path = updatedPath
                        onBack(Int32(updatedPath.count))
                        // Kotlin navigates synchronously; if its stack did not follow, restore the screen it kept.
                        if kotlinPath != updatedPath {
                            DispatchQueue.main.async { path = kotlinPath }
                        }
                    }
                )
            ) {
                if let first = stack.first?.instance {
                    childContent(first)
                        .navigationDestination(for: ChildCreated<AnyObject, T>.self) {
                            childContent($0.instance)
                        }
                }
            }
            .onChange(of: kotlinPath) { path = $0 }
        } else {
            StackInteropView(
                components: stack.map { $0.instance },
                liveComponentCount: { stack.count },
                onBack: onBack,
                childContent: childContent
            )
        }
    }
}

private struct StackInteropView<T: AnyObject, Content: View>: UIViewControllerRepresentable {
    var components: [T]
    /// Kotlin's current stack size, read after `onBack` (before SwiftUI re-renders this view).
    var liveComponentCount: () -> Int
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
            guard let coordinator,
                  let index = coordinator.preservedComponents.firstIndex(where: { $0 === component })
            else { return }
            guard index < coordinator.preservedComponents.count - 1 else { return }
            onBack?(Int32(index))
            // Kotlin kept the screens above this one (a session consumed Back): push them again.
            if coordinator.parent.liveComponentCount() > index + 1 {
                navigationController?.setViewControllers(coordinator.viewControllers, animated: true)
            }
        }
    }
}
