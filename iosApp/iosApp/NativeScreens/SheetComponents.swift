import SwiftUI

/// The top of a sheet that asks for a decision: a symbol in the tint, a title and a short explanation.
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
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .frame(maxWidth: messageMaxWidth)
        }
        .frame(maxWidth: .infinity)
    }
}

/// A symbol in the accent color on a neutral tile, the mark at the top of a sheet: the sheet's one filled control
/// stays its main button.
struct AccentIconTile: View {
    /// How large the tile is: the mark of a sheet or a screen, the same on a screen too short for it, or the symbol
    /// beside a row's title.
    enum Size {
        case regular
        case compact
        case row

        var tile: CGFloat {
            switch self {
            case .regular: 64
            case .compact: 48
            case .row: 44
            }
        }

        var symbol: CGFloat {
            switch self {
            case .regular: 28
            case .compact: 22
            case .row: 20
            }
        }

        var cornerRadius: CGFloat {
            switch self {
            case .regular: 20
            case .compact: 15
            case .row: 12
            }
        }
    }

    let systemImage: String
    var size = Size.regular

    var body: some View {
        Image(systemName: systemImage)
            .font(.system(size: size.symbol, weight: .medium))
            .foregroundStyle(Color.accentColor)
            .frame(width: size.tile, height: size.tile)
            .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: size.cornerRadius))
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
            .padding(.horizontal, 20)
            .padding(.top, 28)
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

extension View {
    /// A sheet's or a study screen's main button: the one filled control, a large capsule in the tint.
    func sheetMainButtonStyle() -> some View {
        buttonStyle(.borderedProminent)
            .buttonBorderShape(.capsule)
            .controlSize(.large)
    }

    /// A sheet's second action: a large tonal capsule with its label in the tint.
    func sheetSecondaryButtonStyle() -> some View {
        buttonStyle(.bordered)
            .buttonBorderShape(.capsule)
            .controlSize(.large)
    }
}
