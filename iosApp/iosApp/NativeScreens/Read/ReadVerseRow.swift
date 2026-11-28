import Shared
import SwiftUI

/// A verse: its section heading, if any, then its number and text. A tap selects it for the shared selection panel
/// (highlight, note, share, copy); a note over it shows at the trailing edge.
struct ReadVerseRow: View {
    private static let verticalPadding: CGFloat = 6
    private static let noteMarkWidth: CGFloat = 40

    let verse: VerseUiModel
    let style: ReadTextStyle
    let isNoteMarkShown: Bool
    let flashOpacity: Double
    let strings: ReadText
    let onTap: () -> Void
    let onNoteTap: (VerseNoteMarkUiModel) -> Void

    var body: some View {
        let noteMark = isNoteMarkShown ? verse.noteMark : nil
        VStack(alignment: .leading, spacing: 0) {
            if let heading = verse.heading {
                // Out of the verse's tap target, since it titles a section rather than one verse.
                Text(heading)
                    .font(style.font(scale: 0.94).weight(.semibold).italic())
                    .lineSpacing(style.lineSpacing)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.top, 18)
                    .padding(.bottom, 2)
                    .textSelection(.enabled)
                    .accessibilityAddTraits(.isHeader)
            }
            Button(action: onTap) {
                verseLine
                    .padding(.vertical, Self.verticalPadding)
                    .padding(.trailing, noteMark == nil ? 0 : Self.noteMarkWidth)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.format("verse_label", Int(verse.number), verse.text))
            .accessibilityValue(verse.highlightColor == nil ? "" : strings.text("highlighted"))
            .accessibilityHint(strings.text(verse.isSelected ? "deselect_verse_hint" : "select_verse_hint"))
            .accessibilityAddTraits(verse.isSelected ? .isSelected : [])
            .overlay(alignment: .topTrailing) {
                if let noteMark {
                    ReadNoteMark(
                        position: noteMark.position,
                        iconTop: Self.verticalPadding + (style.lineHeight - ReadNoteMark.iconSize) / 2,
                        strings: strings,
                        onTap: { onNoteTap(noteMark) }
                    )
                    .frame(width: Self.noteMarkWidth)
                    .frame(maxHeight: .infinity)
                }
            }
            .background(
                RoundedRectangle(cornerRadius: 8)
                    .fill(Color.accentColor.opacity(flashOpacity))
            )
        }
    }

    private var verseLine: some View {
        // Aligned by baseline: the tall line height puts the text's first baseline well below its top.
        HStack(alignment: .firstTextBaseline, spacing: 9) {
            Text(verse.number, format: .number)
                .font(.system(size: style.fontSize * 0.68, weight: .semibold, design: .serif))
                .foregroundStyle(.secondary)
                .frame(minWidth: style.fontSize * 1.2, alignment: .trailing)
            Text(verseText)
                .font(style.font())
                .underline(verse.isSelected, pattern: .dot)
                .lineSpacing(style.lineSpacing)
                .foregroundStyle(.primary)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    /// A highlight hugs the words on every line, like a marker, instead of filling the whole row.
    private var verseText: AttributedString {
        var text = AttributedString(verse.text)
        if let background = ReadHighlight.background(verse.highlightColor) {
            text.backgroundColor = background
        }
        return text
    }
}

/// The note icon on the verse a note starts at, and the bar that joins the verses one note covers.
struct ReadNoteMark: View {
    static let iconSize: CGFloat = 18
    private static let barWidth: CGFloat = 2
    private static let lastBarEndInset: CGFloat = 6

    let position: VerseNoteMarkPosition
    let iconTop: CGFloat
    let strings: ReadText
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            ZStack(alignment: .top) {
                if position.isLinkedAbove || position.isLinkedBelow {
                    Rectangle()
                        .fill(Color.accentColor.opacity(0.45))
                        .frame(width: Self.barWidth)
                        .padding(.top, position.hasIcon ? iconTop + Self.iconSize / 2 : 0)
                        .padding(.bottom, position.isLinkedBelow ? 0 : Self.lastBarEndInset)
                }
                if position.hasIcon {
                    Image(systemName: "note.text")
                        .font(.system(size: Self.iconSize * 0.8))
                        .foregroundStyle(Color.accentColor.opacity(0.85))
                        .frame(width: Self.iconSize + 6, height: Self.iconSize + 6)
                        .background(Color(.systemBackground), in: Circle())
                        .padding(.top, iconTop - 3)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        // Only the verse a note starts at announces it; the bar below repeats the same action.
        .accessibilityHidden(!position.hasIcon)
        .accessibilityLabel(strings.text("open_note"))
    }
}
