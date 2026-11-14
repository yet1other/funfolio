import SwiftUI

/// Funfolio brand accents applied to otherwise standard iOS controls.
enum FunfolioTheme {
    /// TerracottaBrand (#C96442) from core/uikit Color.kt.
    static let accent = Color(red: 0xC9 / 255, green: 0x64 / 255, blue: 0x42 / 255)
}

extension View {
    /// Liquid Glass on iOS 26+, the standard grouped-cell surface on earlier versions.
    @ViewBuilder
    func funfolioCardSurface(cornerRadius: CGFloat = 22) -> some View {
        if #available(iOS 26.0, *) {
            glassEffect(.regular.interactive(), in: .rect(cornerRadius: cornerRadius))
        } else {
            background(
                Color(uiColor: .secondarySystemGroupedBackground),
                in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
            )
        }
    }

    /// Prominent glass buttons on iOS 26+, standard bordered-prominent buttons earlier.
    @ViewBuilder
    func funfolioProminentButton() -> some View {
        if #available(iOS 26.0, *) {
            buttonStyle(.glassProminent)
        } else {
            buttonStyle(.borderedProminent)
        }
    }

    @ViewBuilder
    func funfolioSecondaryButton() -> some View {
        if #available(iOS 26.0, *) {
            buttonStyle(.glass)
        } else {
            buttonStyle(.bordered)
        }
    }
}
