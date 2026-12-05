import Shared
import SwiftUI

/// Maps listening's state, in the reader and in the player sheet, to text in the in-app language.
struct ListeningText: Equatable, LocalizedStringTable {
    static let table = "Listening"

    let localization: NativeLocalization
    /// Book names by `BookId` name, loaded from the shared Compose resources through `NativeBookNames`.
    let bookNames: [String: String]

    /// A chapter's reference, such as "Genesis 3".
    func chapterTitle(_ chapter: ChapterLocationModel) -> String {
        ReadText(localization: localization, bookNames: bookNames)
            .chapterTitle(bookId: chapter.bookId, chapterNumber: chapter.chapterNumber)
    }

    /// Where the chapter stands in the reading of today ("Today's reading · 1 of 2 chapters"), or nil outside it.
    func dayCaption(_ player: ListeningPlayerUiModel) -> String? {
        guard let day = player.dayProgress else { return nil }
        return format("day_caption", Int(day.currentIndex) + 1, day.chapters.count)
    }

    /// A verse's reference, such as "Genesis 3:5", or the chapter's before a verse plays.
    func verseReference(_ chapter: ChapterLocationModel, verseNumber: KotlinInt?) -> String {
        guard let verseNumber else { return chapterTitle(chapter) }
        return format(
            "verse_reference",
            bookNames[chapter.bookId.name] ?? "",
            Int(chapter.chapterNumber),
            Int(verseNumber.int32Value)
        )
    }

    func speed(_ speed: Float) -> String {
        format("speed_option", Double(speed).formatted(.number.precision(.fractionLength(0...2)).locale(locale)))
    }

    func sleepTimerOption(_ option: ListeningSleepTimerOption) -> String {
        switch ListeningSleepTimerKind(option) {
        case .off: text("sleep_timer_off")
        case .fifteenMinutes: format("sleep_timer_minutes", 15)
        case .thirtyMinutes: format("sleep_timer_minutes", 30)
        case .endOfChapter: text("sleep_timer_end")
        }
    }
}

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum ListeningStatusKind: String {
    case preparing = "PREPARING"
    case playing = "PLAYING"
    case paused = "PAUSED"
    case interrupted = "INTERRUPTED"
    case needsConnection = "NEEDS_CONNECTION"
    case needsSignIn = "NEEDS_SIGN_IN"
    case versionUnavailable = "VERSION_UNAVAILABLE"
    case audioUnavailable = "AUDIO_UNAVAILABLE"
    case narrationPaused = "NARRATION_PAUSED"
    case nextLocked = "NEXT_LOCKED"
    case finished = "FINISHED"

    init(_ status: ListeningStatusModel) {
        self = ListeningStatusKind(rawValue: status.name) ?? .paused
    }

    /// Why the chapter can't play, with the way out when there is one; nil while it can play.
    var unavailableCopy: ListeningUnavailableCopy? {
        switch self {
        case .needsConnection:
            ListeningUnavailableCopy(symbol: "wifi.slash", key: "no_connection", actionKey: "retry")
        case .needsSignIn:
            ListeningUnavailableCopy(symbol: "person.crop.circle", key: "sign_in", actionKey: "sign_in_action")
        case .versionUnavailable:
            // Another version is the only way out, so there is no action.
            ListeningUnavailableCopy(symbol: "speaker.slash", key: "version_unavailable", actionKey: nil)
        case .audioUnavailable:
            ListeningUnavailableCopy(symbol: "exclamationmark.circle", key: "audio_unavailable", actionKey: "retry")
        case .narrationPaused:
            // Retrying can't help until the monthly generation budget resets.
            ListeningUnavailableCopy(symbol: "clock", key: "narration_paused", actionKey: nil)
        case .preparing, .playing, .paused, .interrupted, .nextLocked, .finished:
            nil
        }
    }
}

/// The text keys of an unavailable chapter: `<key>_title` takes the version abbreviation, `<key>_body` explains.
struct ListeningUnavailableCopy {
    let symbol: String
    let key: String
    let actionKey: String?

    func title(_ strings: ListeningText, versionAbbreviation: String) -> String {
        strings.format("\(key)_title", versionAbbreviation)
    }

    func body(_ strings: ListeningText) -> String {
        strings.text("\(key)_body")
    }
}

enum ListeningSleepTimerKind: String, CaseIterable {
    case off = "OFF"
    case fifteenMinutes = "FIFTEEN_MINUTES"
    case thirtyMinutes = "THIRTY_MINUTES"
    case endOfChapter = "END_OF_CHAPTER"

    init(_ option: ListeningSleepTimerOption) {
        self = ListeningSleepTimerKind(rawValue: option.name) ?? .off
    }

    var option: ListeningSleepTimerOption {
        switch self {
        case .off: .off
        case .fifteenMinutes: .fifteenMinutes
        case .thirtyMinutes: .thirtyMinutes
        case .endOfChapter: .endOfChapter
        }
    }
}

enum ListeningWordTargetKind: String {
    case chapterBook = "CHAPTER_BOOK"
    case chapterNumber = "CHAPTER_NUMBER"
    case heading = "HEADING"
    case verse = "VERSE"
}

extension ListeningWordSpanUiModel {
    var targetKind: ListeningWordTargetKind? {
        ListeningWordTargetKind(rawValue: target.name)
    }

    /// The word's range in `text`, in UTF-16 units as Kotlin counts them. The player counts verse offsets from the
    /// trimmed text, so `isTextUntrimmed` shifts them past the leading whitespace the reader keeps. A range that no
    /// longer fits the text (another copy of it) is dropped.
    func range(in text: String, isTextUntrimmed: Bool) -> NSRange? {
        let shift = isTextUntrimmed ? text.utf16.count - text.drop(while: \.isWhitespace).utf16.count : 0
        let start = Int(start) + shift
        let end = Int(endExclusive) + shift
        guard start >= 0, start < end, end <= text.utf16.count else { return nil }
        return NSRange(location: start, length: end - start)
    }
}

enum ListeningWordStyle {
    /// Marks the word being read like the shared reader: the accent behind it, the text in white.
    static func apply(_ range: NSRange?, to text: inout AttributedString) {
        guard let range, let wordRange = Range(range, in: text) else { return }
        text[wordRange].backgroundColor = Color.accentColor
        text[wordRange].foregroundColor = Color.white
    }
}
