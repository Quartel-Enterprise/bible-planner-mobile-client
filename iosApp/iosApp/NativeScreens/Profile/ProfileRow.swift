import SwiftUI

/// What a profile row shows at its end: where its tap leads, or that it's working.
enum ProfileRowAccessory {
    /// Opens another screen of the app.
    case chevron
    /// Leaves the app for a web page or the App Store.
    case externalLink
    case progress
}

/// A row of the profile: a symbol in the tint, a title and an optional value. A row that deletes reads like the
/// others: red is for the button that confirms it.
struct ProfileRow: View {
    let title: String
    let systemImage: String
    var subtitle: String? = nil
    /// Draws a placeholder where the subtitle goes while its value loads.
    var isSubtitleLoading = false
    /// Marks the row whose screen is open beside the profile on a wide window.
    var isSelected = false
    var accessory = ProfileRowAccessory.chevron
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                ProfileRowSymbol(systemImage: systemImage)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .foregroundStyle(Color.primary)
                    subtitleView
                }
                Spacer(minLength: 8)
                accessoryView
            }
            .profileCardRowInsets()
            .contentShape(Rectangle())
        }
        .choiceRowButtonStyle()
        .disabled(accessory == .progress)
        .listRowBackground(isSelected ? ProfileRow.selectedBackground : nil)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    /// The neutral fill of a selected row: selected, not accented.
    static let selectedBackground = Color.primary.opacity(0.1)

    @ViewBuilder
    private var subtitleView: some View {
        if isSubtitleLoading {
            Text(verbatim: "Placeholder value")
                .font(.footnote)
                .redacted(reason: .placeholder)
                .accessibilityHidden(true)
        } else if let subtitle {
            // The colors by name: inside a button, the hierarchical styles are shades of the tint.
            Text(subtitle)
                .font(.footnote)
                .foregroundStyle(Color.secondary)
        }
    }

    @ViewBuilder
    private var accessoryView: some View {
        switch accessory {
        case .chevron:
            ProfileChevron()
        case .externalLink:
            ProfileChevron(systemImage: "arrow.up.forward")
        case .progress:
            ProgressView()
        }
    }
}

/// A row's symbol: an outline in the tint, in a column as wide as the widest symbol so the titles line up. It grows
/// with Dynamic Type.
struct ProfileRowSymbol: View {
    let systemImage: String
    @ScaledMetric(relativeTo: .body) private var width: CGFloat = 28

    var body: some View {
        Image(systemName: systemImage)
            .font(.body)
            .foregroundStyle(Color.accentColor)
            .frame(width: width)
            .accessibilityHidden(true)
    }
}

/// The small symbol at a row's end that says where its tap leads.
struct ProfileChevron: View {
    var systemImage = "chevron.forward"

    var body: some View {
        Image(systemName: systemImage)
            .font(.footnote.weight(.semibold))
            .foregroundStyle(Color(uiColor: .tertiaryLabel))
            .accessibilityHidden(true)
    }
}
