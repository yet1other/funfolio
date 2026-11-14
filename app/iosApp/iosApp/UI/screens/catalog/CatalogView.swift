import ComposeApp
import SwiftUI

/// Native catalog: large title, one column below 840 pt and two at or above it,
/// capped at 1200 pt. Each card is a single Play action.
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
                    // `MR_` is :feature:catalog's MR; `MR` is :composeApp's.
                    Text(verbatim: MR_.strings.shared.catalog_empty_title.localized)
                        .font(.headline)
                        .foregroundStyle(.secondary)
                        .frame(maxWidth: .infinity, minHeight: geometry.size.height * 0.6)
                } else {
                    LazyVGrid(columns: columns(for: geometry.size.width), spacing: 12) {
                        ForEach(manifests, id: \.self) { manifest in
                            CatalogCard(manifest: manifest) { component.onPlayClicked(id: manifest.id) }
                        }
                    }
                    .frame(maxWidth: 1200)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .background(Color(uiColor: .systemGroupedBackground).ignoresSafeArea())
        .navigationTitle(Text(verbatim: "Funfolio"))
        .navigationBarTitleDisplayMode(.large)
    }

    private func columns(for width: CGFloat) -> [GridItem] {
        Array(repeating: GridItem(.flexible(), spacing: 12), count: width >= 840 ? 2 : 1)
    }
}

private struct CatalogCard: View {
    let manifest: ComposeMiniAppManifest
    let onPlay: () -> Void

    var body: some View {
        Button(action: onPlay) {
            HStack(spacing: 16) {
                CatalogIcon(icon: manifest.icon)
                Text(verbatim: manifest.title.localized)
                    .font(.headline)
                    .foregroundStyle(.primary)
                    .lineLimit(1)
                Spacer(minLength: 0)
            }
            .padding(12)
            .frame(minHeight: 88)
            .contentShape(Rectangle())
            .funfolioCardSurface()
        }
        .buttonStyle(.plain)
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
        .frame(width: 64, height: 64)
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        .accessibilityHidden(true)
    }
}
