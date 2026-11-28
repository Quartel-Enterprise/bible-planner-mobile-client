import Shared
import SwiftUI

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum DayMessageKind: String {
    case failedToToggleChapter = "FAILED_TO_TOGGLE_CHAPTER"
    case nothingToDelete = "NOTHING_TO_DELETE"

    init(_ message: DayMessage) {
        self = DayMessageKind(rawValue: message.name) ?? .failedToToggleChapter
    }
}

enum DayPickerKind: String {
    case date = "DATE"
    case time = "TIME"

    init?(_ picker: PickerType?) {
        guard let picker else { return nil }
        self.init(rawValue: picker.name)
    }
}

/// Maps the day's state to text in the in-app language.
struct DayText: Equatable {
    let localization: NativeLocalization
    /// Book names by `BookId` name, loaded from the shared Compose resources through `NativeBookNames`.
    let bookNames: [String: String]

    func text(_ key: String) -> String {
        localization.text(key, table: "Day")
    }

    /// Formats a string or a `.stringsdict` plural; integers go in as `Int` for the `%ld` specifiers.
    func format(_ key: String, _ arguments: CVarArg...) -> String {
        String(format: text(key), locale: localization.locale, arguments: arguments)
    }

    func alertText(_ alert: DayAlert) -> String {
        switch alert {
        case .message(.failedToToggleChapter): text("failed_to_toggle_chapter")
        case .message(.nothingToDelete): text("nothing_to_delete")
        case let .text(message): message
        }
    }

    /// A chapter row's title, such as "Genesis 3", or the book's name for a whole book.
    func rowTitle(_ row: DayPassageRow) -> String {
        let bookName = bookNames[row.passage.bookId.name] ?? ""
        guard let chapter = row.chapter else { return bookName }
        return "\(bookName) \(chapter.number)"
    }

    func versesText(_ row: DayPassageRow) -> String? {
        guard let startVerse = row.chapter?.startVerse, let endVerse = row.chapter?.endVerse else { return nil }
        return format("verses_range", Int(startVerse.intValue), Int(endVerse.intValue))
    }

    func plannedDateText(_ day: DayModel) -> String? {
        day.plannedReadDate.flatMap { PlanDate(kotlinIsoDate: $0.description) }?.date
            .formatted(.dateTime.day().month(.abbreviated).year().locale(localization.locale))
    }

    func readDateText(_ readDate: DatePresentationModel?) -> String {
        guard let readDate else { return text("no_date_set") }
        var components = DateComponents()
        components.year = Int(readDate.year)
        // Kotlin's Month crosses as an enum class; its ordinal counts January from zero.
        components.month = Int(readDate.month.ordinal) + 1
        components.day = Int(readDate.day)
        components.hour = Int(readDate.hour) ?? 0
        components.minute = Int(readDate.minute) ?? 0
        guard let date = DayPickerDates.localCalendar.date(from: components) else { return text("no_date_set") }
        return date.formatted(
            .dateTime.day().month(.abbreviated).year().hour().minute().locale(localization.locale)
        )
    }
}
