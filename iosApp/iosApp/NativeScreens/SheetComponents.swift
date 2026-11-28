import SwiftUI

/// The top of a sheet that asks for a decision: a tinted symbol, a title and a short explanation.
struct SheetIconHeader: View {
    private let messageMaxWidth: CGFloat = 340

    let systemImage: String
    let title: String
    let message: String

    var body: some View {
        VStack(spacing: 12) {
            AccentIconTile(systemImage: systemImage)
            Text(title)
                .font(.title2.bold())
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
            Text(message)
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .frame(maxWidth: messageMaxWidth)
        }
        .frame(maxWidth: .infinity)
    }
}

/// A symbol in the accent color on a tinted tile, the mark at the top of a sheet or of the paywall.
struct AccentIconTile: View {
    private let tileSize: CGFloat = 64

    let systemImage: String

    var body: some View {
        Image(systemName: systemImage)
            .font(.system(size: 30, weight: .semibold))
            .foregroundStyle(Color.accentColor)
            .frame(width: tileSize, height: tileSize)
            .background(Color.accentColor.opacity(0.15), in: RoundedRectangle(cornerRadius: 18))
            .accessibilityHidden(true)
    }
}

/// A sheet's scrolling column, so long text in a large Dynamic Type size still reaches its buttons.
struct SheetScrollLayout<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                content
            }
            .padding(.horizontal, 24)
            .padding(.top, 32)
            .padding(.bottom, 16)
        }
        .scrollBounceBehavior(.basedOnSize)
    }
}

/// The label of a full-width button, with an optional leading symbol.
struct WideButtonLabel: View {
    let title: String
    var systemImage: String? = nil

    var body: some View {
        Group {
            if let systemImage {
                Label(title, systemImage: systemImage)
            } else {
                Text(title)
            }
        }
        .fontWeight(.semibold)
        .frame(maxWidth: .infinity)
    }
}
