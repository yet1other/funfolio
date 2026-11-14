import ComposeApp
import SwiftUI

/// A Decompose `Value` as an `ObservableObject`, for SwiftUI.
final class ObservableValue<T: AnyObject>: ObservableObject {
    @Published private(set) var value: T

    private var cancellation: (any Cancellation)?

    init(_ value: Value<T>) {
        self.value = value.value
        cancellation = value.subscribe { [weak self] newValue in self?.value = newValue }
    }

    deinit {
        cancellation?.cancel()
    }
}

/// A Kotlin `Value<Boolean>` read as `Bool`.
extension ObservableValue where T == KotlinBoolean {
    var bool: Bool { value.boolValue }
}
