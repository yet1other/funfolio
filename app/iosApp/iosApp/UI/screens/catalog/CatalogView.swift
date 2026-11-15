import ComposeApp
import SwiftUI

/// Native catalog: large title, one column below 840 pt and two at or above it,
/// capped at 1200 pt. A medium window (a flat-open foldable, about 700 pt) keeps
/// one centred column capped at 560 pt, so no card crosses the hinge. Each card
/// is a single Play action.
struct CatalogView: View {
    let component: CatalogComponent

    @StateValue private var model: CatalogComponentModel

    init(component: CatalogComponent) {
        self.component = component
        _model = StateValue(component.model)
    }

    private var manifests: [ComposeMiniAppManifest] { model.manifests }

    var body: some View {
        GeometryReader { geometry in
            ScrollView {
                if manifests.isEmpty {
                    CatalogEmptyState()
                        .frame(maxWidth: .infinity, minHeight: geometry.size.height * 0.6)
                } else {
                    let width = geometry.size.width
                    LazyVGrid(columns: columns(for: width), spacing: 12) {
                        ForEach(manifests, id: \.self) { manifest in
                            CatalogCard(manifest: manifest) { component.onPlayClicked(id: manifest.id) }
                        }
                    }
                    .frame(maxWidth: maxContentWidth(for: width))
                    .padding(.horizontal, gutter(for: width))
                    .padding(.vertical, FunfolioSpacing.s2)
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .background(Color.funfolioBackground.ignoresSafeArea())
        .navigationTitle(Text(verbatim: "Funfolio"))
        .navigationBarTitleDisplayMode(.large)
    }

    private func columns(for width: CGFloat) -> [GridItem] {
        Array(repeating: GridItem(.flexible(), spacing: 12), count: width >= 840 ? 2 : 1)
    }

    private func gutter(for width: CGFloat) -> CGFloat {
        width >= 840 ? FunfolioSpacing.s8 : FunfolioSpacing.s4
    }

    private func maxContentWidth(for width: CGFloat) -> CGFloat {
        if width >= 840 { return 1200 }
        if width >= 600 { return 560 }
        return .infinity
    }
}

private struct CatalogCard: View {
    let manifest: ComposeMiniAppManifest
    let onPlay: () -> Void

    var body: some View {
        Button(action: onPlay) {
            HStack(spacing: 14) {
                CatalogIcon(icon: manifest.icon)
                Text(verbatim: manifest.title.localized)
                    .font(.headline)
                    .foregroundStyle(Color.funfolioOnBackground)
                    .lineLimit(1)
                Spacer(minLength: 0)
            }
            .padding(12)
            .frame(minHeight: 72)
            .contentShape(Rectangle())
            .funfolioCardSurface(cornerRadius: FunfolioRadius.lg)
        }
        .buttonStyle(CatalogCardButtonStyle())
        .accessibilityIdentifier("catalog_card_\(manifest.id)")
    }
}

private struct CatalogIcon: View {
    let icon: ComposeApp.ImageResource

    var body: some View {
        Group {
            if let image = icon.toUIImage() {
                Image(uiImage: image).resizable()
            } else {
                Color(uiColor: .tertiarySystemFill)
            }
        }
        .frame(width: 52, height: 52)
        .clipShape(RoundedRectangle(cornerRadius: FunfolioRadius.md, style: .continuous))
        .accessibilityHidden(true)
    }
}

/// The Pressed Paper press-in: scale 0.98 and a state overlay; nothing grows.
private struct CatalogCardButtonStyle: ButtonStyle {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .overlay {
                RoundedRectangle(cornerRadius: FunfolioRadius.lg, style: .continuous)
                    .fill(Color.funfolioStateOverlay)
                    .opacity(configuration.isPressed ? 1 : 0)
            }
            .scaleEffect(configuration.isPressed && !reduceMotion ? 0.98 : 1)
            .animation(reduceMotion ? nil : .linear(duration: 0.06), value: configuration.isPressed)
    }
}

/// Shown only for an empty registry: a dashed folio tile over the serif title.
private struct CatalogEmptyState: View {
    var body: some View {
        VStack(spacing: 14) {
            NotchShape(cornerRadius: 18, notch: 16)
                .stroke(Color.funfolioTextTertiary, style: StrokeStyle(lineWidth: 1.5, dash: [6, 4]))
                .frame(width: 72, height: 72)
                .accessibilityHidden(true)
            Text(verbatim: MR.strings.shared.catalog_empty_title.localized)
                .font(.funfolioScaled(size: 22, relativeTo: .title2, serif: true))
                .foregroundStyle(Color.funfolioOnBackground)
                .multilineTextAlignment(.center)
        }
        .padding(.horizontal, FunfolioSpacing.s8)
    }
}
