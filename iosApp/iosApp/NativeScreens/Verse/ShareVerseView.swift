import Shared
import SwiftUI

/// The first step of sharing a passage: as text through the system share sheet, or as an image card, whose composer
/// (`ShareVerseImageView`) opens over this sheet. Reads the in-app language once: the sheet covers the screen, so the
/// app language screen can't open while it shows.
struct ShareVerseView: View {
    let model: NativeScreenModel<ShareVerseViewModel, ShareVerseUiState, any ShareVerseUiEvent>
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = VerseText(localization: localization)
        let state = model.state
        let isReady = state?.isReady ?? false
        // The state is there from the first frame with an empty reference until the passage loads.
        let reference = state?.reference ?? ""
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(strings.text("share_verse_title"))
                        .font(.title2.bold())
                        .accessibilityAddTraits(.isHeader)
                    Text(reference.isEmpty ? " " : reference)
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(Color.accentColor)
                }
                ShareOptionRow(
                    systemImage: "text.alignleft",
                    title: strings.text("share_as_text"),
                    description: strings.text("share_as_text_description"),
                    isEnabled: isReady
                ) {
                    model.send(ShareVerseUiEventOnShareAsTextClick.shared)
                }
                ShareOptionRow(
                    systemImage: "photo",
                    title: strings.text("share_as_image"),
                    description: strings.text("share_as_image_description"),
                    isEnabled: isReady
                ) {
                    model.send(ShareVerseUiEventOnShareAsImageClick.shared)
                }
            }
            .padding(.horizontal, 20)
            .padding(.top, 28)
            .padding(.bottom, 16)
        }
        .scrollBounceBehavior(.basedOnSize)
        .environment(\.locale, localization.locale)
    }
}

/// One way to share: a tinted symbol, a title and what it does.
private struct ShareOptionRow: View {
    private let iconSize: CGFloat = 44

    let systemImage: String
    let title: String
    let description: String
    let isEnabled: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                Image(systemName: systemImage)
                    .font(.title3.weight(.semibold))
                    .foregroundStyle(Color.accentColor)
                    .frame(width: iconSize, height: iconSize)
                    .background(Color.accentColor.opacity(0.15), in: RoundedRectangle(cornerRadius: 12))
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.headline)
                        .foregroundStyle(.primary)
                    Text(description)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                .multilineTextAlignment(.leading)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(.tertiary)
                    .accessibilityHidden(true)
            }
            .padding(12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
            .contentShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
        .opacity(isEnabled ? 1 : 0.5)
        .accessibilityElement(children: .combine)
    }
}
