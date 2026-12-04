import Shared
import SwiftUI

/// A version with its date, tag and changes; a released one opens its GitHub release when tapped.
struct ReleaseNoteCard: View {
    let note: VisibleReleaseNote
    let strings: ReleaseNotesText
    let onOpen: () -> Void

    var body: some View {
        if note.type.isClickable {
            Button(action: onOpen) { card }
                .buttonStyle(.plain)
                .accessibilityHint(strings.text("view_all_github"))
        } else {
            card
        }
    }

    private var card: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .center) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(note.note.version)
                        .font(.title2.bold())
                        .foregroundStyle(.primary)
                    if let date = note.note.dateRepresentation {
                        Text(strings.dates.dateRepresentation(date))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
                Spacer()
                let kind = ReleaseVersionKind(note.type)
                if let tag = strings.tag(kind) {
                    tagLabel(tag, kind: kind)
                }
            }
            VStack(alignment: .leading, spacing: 8) {
                ForEach(Array(note.note.changes.enumerated()), id: \.offset) { _, change in
                    HStack(alignment: .firstTextBaseline, spacing: 8) {
                        Text(verbatim: "•")
                            .foregroundStyle(.tint)
                            .accessibilityHidden(true)
                        Text(change)
                            .foregroundStyle(.secondary)
                    }
                    .font(.callout)
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
        .contentShape(RoundedRectangle(cornerRadius: 12))
    }

    private func tagLabel(_ text: String, kind: ReleaseVersionKind) -> some View {
        let color: Color
        switch kind {
        case .upcoming: color = .secondary
        case .latest, .past: color = .accentColor
        }
        return Text(text)
            .font(.caption2.bold())
            .foregroundStyle(color)
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(color.opacity(0.15), in: RoundedRectangle(cornerRadius: 4))
    }
}
