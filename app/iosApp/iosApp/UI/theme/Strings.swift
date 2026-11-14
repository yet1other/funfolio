import ComposeApp

extension StringResource {
    /// The moko string in the current app language.
    var localized: String { desc().localized() }
}
