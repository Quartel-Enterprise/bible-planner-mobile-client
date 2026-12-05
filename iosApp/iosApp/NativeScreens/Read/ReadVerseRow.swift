import Shared
import SwiftUI

/// A verse: its section heading, if any, then its number and text. A tap selects it for the shared selection panel
/// (highlight, note, share, copy); a note over it shows at the trailing edge. While the narration reads it, it is
/// tinted and the word being read is marked.
struct ReadVerseRow: View {
    private static let verticalPadding: CGFloat = 6
    private static let noteMarkWidth: CGFloat = 40
    private static let listeningOpacity = 0.12

    let verse: VerseUiModel
    let style: ReadTextStyle
    let isNoteMarkShown: Bool
    let flashOpacity: Double
    let isListening: Bool
    /// The word being read, in the heading or the verse text; only on the verse being read.
    let spokenWord: ListeningWordSpanUiModel?
    let strings: ReadText
    let onTap: () -> Void
    let onNoteTap: (VerseNoteMarkUiModel) -> Void

    var body: some View {
        let noteMark = isNoteMarkShown ? verse.noteMark : nil
        VStack(alignment: .leading, spacing: 0) {
            if let heading = verse.heading {
                // Out of the verse's tap target, since it titles a section rather than one verse.
                Text(spokenText(heading, target: .heading, isTextUntrimmed: false))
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
            .accessibilityValue(accessibilityValue)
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
                    .fill(Color.accentColor.opacity(max(flashOpacity, isListening ? Self.listeningOpacity : 0)))
                    .animation(.easeInOut(duration: 0.3), value: isListening)
            )
        }
    }

    private var accessibilityValue: String {
        var values: [String] = []
        if verse.highlightColor != nil {
            values.append(strings.text("highlighted"))
        }
        if isListening {
            values.append(ListeningText(localization: strings.localization, bookNames: [:]).text("being_read"))
        }
        return values.joined(separator: ", ")
    }

    /// The text with the word being read marked, when the narration reads `target`.
    private func spokenText(
        _ text: String,
        target: ListeningWordTargetKind,
        isTextUntrimmed: Bool
    ) -> AttributedString {
        var attributed = AttributedString(text)
        if let spokenWord, spokenWord.targetKind == target {
            ListeningWordStyle.apply(spokenWord.range(in: text, isTextUntrimmed: isTextUntrimmed), to: &attributed)
        }
        return attributed
    }

    private var verseLine: some View {
        // Aligned by baseline: the tall line height puts the text's first baseline well below its top.
        HStack(alignment: .firstTextBaseline, spacing: 9) {
            Text(verse.number, format: .number)
                .font(ReadTextStyle.displayFont(size: style.fontSize * 0.68, weight: .semibold, faces: style.faces))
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
        // The narration counts the verse's offsets from its trimmed text.
        if let spokenWord, spokenWord.targetKind == .verse {
            ListeningWordStyle.apply(spokenWord.range(in: verse.text, isTextUntrimmed: true), to: &text)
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
                        .background(Color(uiColor: .systemBackground), in: Circle())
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
