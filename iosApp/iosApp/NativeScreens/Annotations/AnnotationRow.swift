import Shared
import SwiftUI

/// An annotated passage: what was marked, its reference and version, its text and note, and its actions in a menu,
/// a long press or a swipe.
struct AnnotationRow: View {
    private let textLineLimit = 2
    private let noteLineLimit = 3

    let item: AnnotationItemUiModel
    /// On a wide screen the verse text shows whole, as the shared wide layout does.
    let isWide: Bool
    let strings: AnnotationsText
    let onEvent: (AnnotationsUiEvent) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Button {
                onEvent(AnnotationsUiEventOnItemClick(item: item))
            } label: {
                details
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            Menu {
                menuItems
            } label: {
                // The color by name: inside a button, the hierarchical styles are shades of the tint.
                Image(systemName: "ellipsis")
                    .foregroundStyle(Color.secondary)
                    .frame(width: 32, height: 32)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.borderless)
            .accessibilityLabel(strings.text("more_options"))
        }
        .contextMenu { menuItems }
        .swipeActions(edge: .trailing) {
            // Not a destructive role: the removal waits for the confirmation, so the row must stay in the list.
            Button {
                onEvent(AnnotationsUiEventOnRemoveClick(item: item))
            } label: {
                Label(strings.text("remove"), systemImage: "trash")
            }
            .tint(.red)
        }
    }

    private var details: some View {
        let passage = item.passage
        return HStack(alignment: .top, spacing: 12) {
            AnnotationTile(passage: passage)
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 6) {
                    Text(strings.reference(passage))
                        .font(.subheadline.bold())
                    Text(verbatim: "· \(item.versionAbbreviation)")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
                if !item.text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    Text(item.text)
                        .font(.system(.subheadline, design: .serif))
                        .lineLimit(isWide ? nil : textLineLimit)
                }
                if let note = passage.note {
                    Text(verbatim: "“\(note.text)”")
                        .font(.footnote.italic())
                        .foregroundStyle(.secondary)
                        .lineLimit(noteLineLimit)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    private var menuItems: some View {
        let hasNote = item.passage.note != nil
        Button {
            onEvent(AnnotationsUiEventOnOpenInChapterClick(item: item))
        } label: {
            Label(strings.text("open_in_chapter"), systemImage: "book")
        }
        Button {
            onEvent(AnnotationsUiEventOnNoteClick(item: item))
        } label: {
            Label(strings.text(hasNote ? "edit_note" : "add_note"), systemImage: hasNote ? "pencil" : "square.and.pencil")
        }
        Button {
            onEvent(AnnotationsUiEventOnShareClick(item: item))
        } label: {
            Label(strings.text("share"), systemImage: "square.and.arrow.up")
        }
        Button(role: .destructive) {
            onEvent(AnnotationsUiEventOnRemoveClick(item: item))
        } label: {
            Label(strings.text("remove"), systemImage: "trash")
        }
    }
}

/// What was marked on a passage: its highlight color behind the icons of a highlight, a save and a note.
private struct AnnotationTile: View {
    private let tileSize: CGFloat = 44
    /// The shared tile's ink over a highlight color, legible on every palette color in both themes.
    private let inkOnHighlight = Color(.sRGB, red: 26.0 / 255, green: 27.0 / 255, blue: 33.0 / 255, opacity: 0.72)

    let passage: AnnotatedPassage

    var body: some View {
        let background = ReadHighlight.background(passage.highlightColor)
        let icons = iconNames
        HStack(spacing: 1) {
            ForEach(icons, id: \.self) { icon in
                Image(systemName: icon)
                    .font(.system(size: icons.count == 1 ? 18 : 13))
                    .foregroundStyle(tint(isOnHighlight: background != nil))
            }
        }
        .frame(width: tileSize, height: tileSize)
        .background(background ?? Color(uiColor: .secondarySystemFill), in: RoundedRectangle(cornerRadius: 12))
        .accessibilityHidden(true)
    }

    private var iconNames: [String] {
        var names: [String] = []
        if passage.highlightColor != nil { names.append("highlighter") }
        if passage.isSaved { names.append("bookmark.fill") }
        if passage.note != nil { names.append("note.text") }
        return names
    }

    private func tint(isOnHighlight: Bool) -> Color {
        // Neutral off a highlight: the highlight colors are the only strong ones on this screen.
        isOnHighlight ? inkOnHighlight : .secondary
    }
}
