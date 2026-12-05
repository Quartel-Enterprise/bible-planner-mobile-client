import SwiftUI

extension EnvironmentValues {
    /// Whether the profile draws its sections as cards by hand, in two columns on a wide screen, instead of as the
    /// sections of one list.
    @Entry var profileUsesCards = false
}

/// A section of the profile. In the list it is a list section. In two columns, which one list can't lay out (two
/// lists side by side would scroll apart), it is a card drawn by hand with the grouped section's fill and corners,
/// its rows parted by hairlines.
struct ProfileSection<Content: View>: View {
    var title: String? = nil
    /// Content that stands on the page with no card around it, such as the Sign out button.
    var isPlain = false
    @ViewBuilder let content: Content

    @Environment(\.profileUsesCards) private var usesCards

    var body: some View {
        if usesCards {
            VStack(alignment: .leading, spacing: 6) {
                if let title {
                    Text(title)
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .padding(.horizontal, 16)
                        .accessibilityAddTraits(.isHeader)
                }
                if isPlain {
                    content
                } else {
                    card
                }
            }
        } else if let title {
            Section(title) { rows }
        } else {
            Section { rows }
        }
    }

    /// The rows of the list: on the Mac a button that names no style of its own is a row, not a push button.
    private var rows: some View {
        content
            .choiceRowButtonStyle()
    }

    private var card: some View {
        VStack(spacing: 0) {
            Group(subviews: content) { rows in
                ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                    if index > 0 {
                        Divider()
                            .padding(.leading, 16)
                    }
                    // Each row pads itself (`profileCardRowInsets()`), inside its button, so its whole area takes taps.
                    row
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
        }
        // Outside a list a row is a button like any other, which the Mac would draw as a push button.
        .buttonStyle(.plain)
        .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius))
    }
}

extension View {
    /// The insets a row takes in a card of the two-column profile, where no list gives it any. A row that is a
    /// button applies them to its label, so a tap anywhere in the row counts; nothing in the list.
    func profileCardRowInsets() -> some View {
        modifier(ProfileCardRowInsets())
    }
}

private struct ProfileCardRowInsets: ViewModifier {
    @Environment(\.profileUsesCards) private var usesCards

    func body(content: Content) -> some View {
        content
            .padding(.horizontal, usesCards ? 16 : 0)
            .padding(.vertical, usesCards ? 10 : 0)
    }
}
