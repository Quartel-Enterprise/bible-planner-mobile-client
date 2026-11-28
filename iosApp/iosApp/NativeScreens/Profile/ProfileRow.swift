import SwiftUI

/// What a profile row shows at its end: where its tap leads, or that it's working.
enum ProfileRowAccessory {
    /// Opens another screen of the app.
    case chevron
    /// Leaves the app for a web page or the App Store.
    case externalLink
    case progress
}

/// A row of the profile, laid out like the Settings app: a symbol on a colored tile, a title and an optional value.
struct ProfileRow: View {
    let title: String
    let systemImage: String
    let tint: Color
    var subtitle: String? = nil
    /// Draws a placeholder where the subtitle goes while its value loads.
    var isSubtitleLoading = false
    var isDestructive = false
    var accessory = ProfileRowAccessory.chevron
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                ProfileIconTile(systemImage: systemImage, tint: tint)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .foregroundStyle(isDestructive ? Color.red : Color.primary)
                    subtitleView
                }
                Spacer(minLength: 8)
                accessoryView
            }
            .contentShape(Rectangle())
        }
        .disabled(accessory == .progress)
    }

    @ViewBuilder
    private var subtitleView: some View {
        if isSubtitleLoading {
            Text(verbatim: "Placeholder value")
                .font(.footnote)
                .redacted(reason: .placeholder)
                .accessibilityHidden(true)
        } else if let subtitle {
            Text(subtitle)
                .font(.footnote)
                .foregroundStyle(.secondary)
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

/// The colored tile behind a row's symbol, which grows with Dynamic Type.
struct ProfileIconTile: View {
    let systemImage: String
    let tint: Color
    @ScaledMetric(relativeTo: .body) private var size: CGFloat = 30

    var body: some View {
        Image(systemName: systemImage)
            .font(.system(size: size * 0.55, weight: .semibold))
            .foregroundStyle(.white)
            .frame(width: size, height: size)
            .background(tint.gradient, in: RoundedRectangle(cornerRadius: size * 0.24, style: .continuous))
            .accessibilityHidden(true)
    }
}

/// The small symbol at a row's end that says where its tap leads.
struct ProfileChevron: View {
    var systemImage = "chevron.forward"

    var body: some View {
        Image(systemName: systemImage)
            .font(.footnote.weight(.semibold))
            .foregroundStyle(.tertiary)
            .accessibilityHidden(true)
    }
}
