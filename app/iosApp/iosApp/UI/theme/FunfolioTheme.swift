import SwiftUI

/// Funfolio brand accents applied to otherwise standard iOS controls.
enum FunfolioTheme {
    /// TerracottaBrand (#C96442) from core/uikit Color.kt.
    static let accent = Color(red: 0xC9 / 255, green: 0x64 / 255, blue: 0x42 / 255)
}

// MARK: - Pressed Paper tokens
// Mirrors core/uikit `Color.kt`, `Theme.kt`, `FunfolioColors.kt`, `Type.kt`,
// `Shape.kt` and `Spacing.kt`. Keep both sides in step.

extension UIColor {
    convenience init(funfolioHex hex: UInt32, alpha: CGFloat = 1) {
        self.init(
            red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: alpha
        )
    }

    /// A color that resolves to `light` or `dark` with the trait collection.
    static func funfolio(light: UIColor, dark: UIColor) -> UIColor {
        UIColor { $0.userInterfaceStyle == .dark ? dark : light }
    }
}

extension Color {
    private static func role(_ light: UInt32, _ dark: UInt32) -> Color {
        Color(uiColor: .funfolio(light: UIColor(funfolioHex: light), dark: UIColor(funfolioHex: dark)))
    }

    // Material 3 roles (light / dark), as in Theme.kt.
    static let funfolioBackground = role(0xF5F4ED, 0x000000)
    static let funfolioOnBackground = role(0x141413, 0xFAF9F5)
    static let funfolioSurface = role(0xFAF9F5, 0x30302E)
    static let funfolioSurfaceLow = role(0xFAF9F5, 0x1A1A18)
    static let funfolioSurfaceMid = role(0xF5F4ED, 0x1E1E1C)
    static let funfolioSurfaceHigh = role(0xE8E6DC, 0x30302E)
    static let funfolioSurfaceHighest = role(0xE8E6DC, 0x3A3A38)
    static let funfolioTextSecondary = role(0x5E5D59, 0xB0AEA5)
    static let funfolioTextTertiary = role(0x87867F, 0x87867F)
    static let funfolioPrimary = role(0xC96442, 0xC96442)
    static let funfolioOnPrimary = role(0xFFFFFF, 0xFAF9F5)
    static let funfolioPrimaryContainer = role(0xFFDDD0, 0x3D1A0A)
    static let funfolioTertiary = role(0xD97757, 0xD97757)
    static let funfolioSecondary = role(0xE8E6DC, 0x30302E)
    static let funfolioHairline = role(0xF0EEE6, 0x252523)
    static let funfolioRing = role(0xD1CFC5, 0x30302E)
    static let funfolioError = role(0xB53333, 0xB53333)
    static let funfolioErrorContainer = role(0xFFDAD6, 0x2D0A0A)
    static let funfolioFocus = role(0x3898EC, 0x3898EC)

    // Derived tokens, as in FunfolioColors.kt.
    static let funfolioPrimaryPressed = role(0xAE583A, 0xAE583A)
    static let funfolioPrimaryDisabled = Color(uiColor: UIColor(funfolioHex: 0xC96442, alpha: 0.38))
    static let funfolioSecondaryPressed = role(0xD1CFC5, 0x3A3A38)
    static let funfolioStateOverlay = Color(uiColor: .funfolio(
        light: UIColor(funfolioHex: 0x141413, alpha: 0.08),
        dark: UIColor(funfolioHex: 0xFAF9F5, alpha: 0.08)
    ))
    static let funfolioEdgeLight = Color(uiColor: .funfolio(
        light: .clear,
        dark: UIColor(funfolioHex: 0xFAF9F5, alpha: 0.06)
    ))
}

/// Pressed Paper type scale on the system faces (New York serif and SF), with
/// Dynamic Type. Sizes match core/uikit `Type.kt`.
enum FunfolioFont {
    static let scoreDisplay = Font.system(size: 56, weight: .regular, design: .serif).monospacedDigit()
    static let display = Font.system(size: 34, weight: .regular, design: .serif)
    static let headline = Font.system(size: 28, weight: .regular, design: .serif)
    static let titleSerif = Font.system(size: 22, weight: .regular, design: .serif)
    static let title = Font.system(size: 17, weight: .semibold)
    static let bodyLarge = Font.system(size: 17)
    static let body = Font.system(size: 15)
    static let label = Font.system(size: 15, weight: .medium)
    static let overline = Font.system(size: 13, weight: .medium)
    static let caption = Font.system(size: 12)
}

/// Dynamic-Type-aware versions of the scale, relative to the matching text style.
extension Font {
    static func funfolioScaled(
        size: CGFloat,
        relativeTo style: UIFont.TextStyle,
        weight: UIFont.Weight = .regular,
        serif: Bool = false
    ) -> Font {
        var descriptor = UIFont.systemFont(ofSize: size, weight: weight).fontDescriptor
        if serif, let serifDescriptor = descriptor.withDesign(.serif) {
            descriptor = serifDescriptor
        }
        let base = UIFont(descriptor: descriptor, size: size)
        return Font(UIFontMetrics(forTextStyle: style).scaledFont(for: base))
    }
}

/// Pressed Paper shape scale, in points.
enum FunfolioRadius {
    static let xs: CGFloat = 4
    static let sm: CGFloat = 8
    static let md: CGFloat = 14
    static let lg: CGFloat = 22
    static let xl: CGFloat = 28
    static let notch: CGFloat = 12
}

/// Pressed Paper spacing on a 4 pt grid.
enum FunfolioSpacing {
    static let s1: CGFloat = 4
    static let s2: CGFloat = 8
    static let s3: CGFloat = 12
    static let s4: CGFloat = 16
    static let s5: CGFloat = 20
    static let s6: CGFloat = 24
    static let s8: CGFloat = 32
    static let s10: CGFloat = 40
    static let s12: CGFloat = 48
    static let s16: CGFloat = 64
}

/// A rounded rectangle whose top-trailing corner is cut by a straight chamfer.
/// Mirrors `NotchShape` in core/uikit `Shape.kt`.
struct NotchShape: Shape {
    var cornerRadius: CGFloat = FunfolioRadius.lg
    var notch: CGFloat = FunfolioRadius.notch
    /// Pass `.rightToLeft` to cut the top-left corner instead. A `Shape` cannot
    /// read the environment, so the caller supplies the direction.
    var layoutDirection: LayoutDirection = .leftToRight

    func path(in rect: CGRect) -> Path {
        let maxCut = min(rect.width, rect.height) / 2
        let r = min(max(cornerRadius, 0), maxCut)
        let n = min(max(notch, 0), maxCut)
        var path = Path()
        // Drawn for left-to-right; mirrored below for right-to-left.
        path.move(to: CGPoint(x: rect.minX + r, y: rect.minY))
        path.addLine(to: CGPoint(x: rect.maxX - n, y: rect.minY))
        path.addLine(to: CGPoint(x: rect.maxX, y: rect.minY + n))
        path.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY - r))
        path.addArc(tangent1End: CGPoint(x: rect.maxX, y: rect.maxY), tangent2End: CGPoint(x: rect.maxX - r, y: rect.maxY), radius: r)
        path.addLine(to: CGPoint(x: rect.minX + r, y: rect.maxY))
        path.addArc(tangent1End: CGPoint(x: rect.minX, y: rect.maxY), tangent2End: CGPoint(x: rect.minX, y: rect.maxY - r), radius: r)
        path.addLine(to: CGPoint(x: rect.minX, y: rect.minY + r))
        path.addArc(tangent1End: CGPoint(x: rect.minX, y: rect.minY), tangent2End: CGPoint(x: rect.minX + r, y: rect.minY), radius: r)
        path.closeSubpath()
        guard layoutDirection == .rightToLeft else { return path }
        return path.applying(CGAffineTransform(translationX: rect.minX + rect.maxX, y: 0).scaledBy(x: -1, y: 1))
    }
}

extension View {
    /// Liquid Glass on iOS 26+, the Pressed Paper low surface on earlier versions.
    @ViewBuilder
    func funfolioCardSurface(cornerRadius: CGFloat = 22) -> some View {
        if #available(iOS 26.0, *) {
            glassEffect(.regular.interactive(), in: .rect(cornerRadius: cornerRadius))
        } else {
            background(
                Color.funfolioSurfaceLow,
                in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
            )
            .overlay(alignment: .top) {
                // Dark mode depth: a 1 pt Ivory top edge instead of a shadow.
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .stroke(Color.funfolioEdgeLight, lineWidth: 1)
                    .mask(alignment: .top) { Rectangle().frame(height: 1) }
            }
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
