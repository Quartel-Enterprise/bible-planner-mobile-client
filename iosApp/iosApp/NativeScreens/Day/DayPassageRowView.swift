import Shared
import SwiftUI

/// One chapter of the day, or a whole book: its read check and a button that opens it in the reader.
struct DayPassageRowView: View {
    let row: DayPassageRow
    let strings: DayText
    let onEvent: (DayUiEvent) -> Void

    var body: some View {
        let title = strings.rowTitle(row)
        HStack(spacing: 12) {
            Button {
                onEvent(DayUiEventOnChapterCheckboxClick(strategy: row.toggleStrategy))
            } label: {
                Image(systemName: row.isRead ? "checkmark.circle.fill" : "circle")
                    .font(.title2)
                    .foregroundStyle(row.isRead ? Color.accentColor : Color.secondary)
                    .contentTransition(.symbolEffect(.replace))
            }
            .buttonStyle(.borderless)
            .accessibilityLabel(strings.format(row.isRead ? "mark_passage_unread" : "mark_passage_read", title))
            Button {
                onEvent(DayUiEventOnChapterClick(strategy: row.clickStrategy))
            } label: {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(title)
                            .foregroundStyle(.primary)
                        if let verses = strings.versesText(row) {
                            Text(verses)
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                    }
                    Spacer(minLength: 8)
                    #if os(iOS)
                    DisclosureChevron()
                    #else
                    // A Mac row names its action instead of ending in a chevron.
                    Text(strings.text("open_passage"))
                        .font(.callout)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 3)
                        .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: 6))
                        .accessibilityHidden(true)
                    #endif
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityValue(strings.text(row.isRead ? "status_read" : "status_unread"))
            .accessibilityHint(strings.text("open_chapter_hint"))
        }
        .swipeActions(edge: .leading) {
            Button {
                onEvent(DayUiEventOnChapterCheckboxClick(strategy: row.toggleStrategy))
            } label: {
                Label(
                    strings.format(row.isRead ? "mark_passage_unread" : "mark_passage_read", title),
                    systemImage: row.isRead ? "circle" : "checkmark.circle"
                )
            }
            .tint(.accentColor)
        }
    }
}
