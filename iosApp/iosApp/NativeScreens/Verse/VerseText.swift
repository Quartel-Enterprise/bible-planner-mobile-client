import Foundation
import Shared

/// Maps the verse selection panel, its delete color alert and the share sheet to text in the in-app language.
struct VerseText: Equatable, LocalizedStringTable {
    static let table = "Verse"

    let localization: NativeLocalization
    /// Book names by `BookId` name, loaded from the shared Compose resources through `NativeBookNames`.
    var bookNames: [String: String] = [:]

    /// The selection's reference, such as "Genesis 3:1-2, 5".
    func reference(_ state: VerseSelectionUiState) -> String {
        let bookName = bookNames[state.chapter.bookId.name] ?? ""
        return format("verse_reference", bookName, Int(state.chapter.chapterNumber), state.verseNumbersLabel)
    }

    func presetName(_ preset: PresetHighlightColor) -> String {
        text("color_\(preset.key)")
    }

    func deletionMessage(hasKeptHighlights: Bool) -> String {
        text(hasKeptHighlights ? "highlight_color_removed_kept" : "highlight_color_removed")
    }
}
