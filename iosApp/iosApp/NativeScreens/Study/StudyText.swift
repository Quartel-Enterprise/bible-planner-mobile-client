import Foundation
import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum DayStudyCardModeKind: String {
    case generate = "GENERATE"
    case view = "VIEW"
    case locked = "LOCKED"

    init?(_ mode: DayStudyCardMode?) {
        guard let mode else { return nil }
        self.init(rawValue: mode.name)
    }
}

/// The day study's tabs, drawn as a segmented control.
enum DayStudyTabKind: CaseIterable, Hashable {
    case summary
    case context
    case questions
}

/// Maps the chapter and day studies' state to text in the in-app language.
struct StudyText: Equatable, LocalizedStringTable {
    static let table = "Study"

    let localization: NativeLocalization
    /// Book names by `BookId` name, loaded from the shared Compose resources through `NativeBookNames`.
    let bookNames: [String: String]

    // MARK: References

    /// A chapter, such as "Genesis 3"; without the book until the book names load.
    func chapterReference(bookId: BookId, chapterNumber: Int32) -> String {
        AnnotationsText.reference(
            bookName: bookNames[bookId.name] ?? "",
            chapterNumber: chapterNumber,
            verseNumbers: []
        )
    }

    /// A verse range, such as "Genesis 3:15" or "John 1:1-3".
    func verseReference(bookId: BookId, chapterNumber: Int32, startVerse: Int32, endVerse: Int32) -> String {
        AnnotationsText.reference(
            bookName: bookNames[bookId.name] ?? "",
            chapterNumber: chapterNumber,
            verseNumbers: StudyText.verseNumbers(startVerse: startVerse, endVerse: endVerse)
        )
    }

    /// The verses of a range as Kotlin sees them; empty for a range that ends before it starts, as a Kotlin range is.
    private static func verseNumbers(startVerse: Int32, endVerse: Int32) -> [KotlinInt] {
        guard startVerse <= endVerse else { return [] }
        return (startVerse...endVerse).map { KotlinInt(int: $0) }
    }

    // MARK: Chapter study

    func chapterHeroSubtitle(_ hero: ChapterStudyHeroUiModel) -> String {
        if hero.isLocked {
            return format("exhausted_subtitle", Int(hero.quota?.freeLimit ?? 0))
        }
        return text(hero.isPro ? "chapter_generate_hint_pro" : "generate_hint")
    }

    func chapterHeroButton(_ hero: ChapterStudyHeroUiModel) -> String {
        if !hero.isLocked { return text("generate") }
        return text(hero.isRewardedUnlockOffered ? "unlock" : "subscribe")
    }

    /// The badge beside the hero's title: "PRO" for a Pro reader or a used-up quota, or the free studies left.
    func chapterHeroBadge(_ hero: ChapterStudyHeroUiModel) -> StudyBadgeText? {
        if hero.isPro || hero.isLocked {
            return proBadge
        }
        guard let quota = hero.quota, !quota.isUnlocked, quota.remainingFree > 0 else { return nil }
        return freeBadge(remaining: Int(quota.remainingFree))
    }

    func chapterPhases(chapterReference: String) -> [String] {
        [
            format("chapter_phase_reading", chapterReference),
            text("chapter_phase_summary"),
            text("chapter_phase_context"),
            text("chapter_phase_questions"),
        ]
    }

    /// The key verse's caption: its reference, followed by the study's note when it has one.
    func keyVerseCaption(reference: String, note: String) -> String {
        if note.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { return reference }
        return format("chapter_key_verse_caption", reference, note)
    }

    // MARK: Day study

    func daySubtitle(_ card: DayStudyCardUiModel) -> String {
        switch DayStudyCardModeKind(card.mode) {
        case nil, .generate:
            return text(card.isPro ? "day_generate_hint_pro" : "generate_hint")
        case .view:
            return text("day_view_hint")
        case .locked:
            return format("exhausted_subtitle", Int(StudyText.dayQuota(card)?.freeLimit ?? 0))
        }
    }

    func dayButton(_ card: DayStudyCardUiModel) -> String {
        switch DayStudyCardModeKind(card.mode) {
        case nil, .generate: return text("generate")
        case .view: return text("day_view")
        case .locked: return text(card.isRewardedUnlockOffered ? "unlock" : "subscribe")
        }
    }

    /// The badge beside the hero's title, like the shared card's: generated, "PRO", or the free studies left.
    func dayBadge(_ card: DayStudyCardUiModel) -> StudyBadgeText? {
        guard let mode = DayStudyCardModeKind(card.mode) else { return nil }
        if mode == .view {
            return generatedBadge
        }
        if card.isPro || mode == .locked {
            return proBadge
        }
        let remainingFree = Int(StudyText.dayQuota(card)?.remainingFree ?? 0)
        guard remainingFree > 0 else { return nil }
        return freeBadge(remaining: remainingFree)
    }

    /// The badge of a chapter's study entry in the reader, in the day study card's words.
    func chapterBadge(_ badge: any ChapterStudyBadgeModel) -> StudyBadgeText? {
        if badge is ChapterStudyBadgeModelGenerated {
            return generatedBadge
        }
        if badge is ChapterStudyBadgeModelPro {
            return proBadge
        }
        if let free = badge as? ChapterStudyBadgeModelFree {
            return freeBadge(remaining: Int(free.remaining))
        }
        // A sealed interface reaches Swift as a protocol, so a case added in Kotlin compiles here unhandled.
        assertionFailure("Unhandled chapter study badge: \(badge)")
        return nil
    }

    private var generatedBadge: StudyBadgeText {
        StudyBadgeText(text: text("day_generated"), isAccent: true)
    }

    private var proBadge: StudyBadgeText {
        StudyBadgeText(text: text("pro_badge"), isAccent: true)
    }

    private func freeBadge(remaining: Int) -> StudyBadgeText {
        StudyBadgeText(text: format("quota_free", remaining), isAccent: false)
    }

    /// Whether the badge waits for the free studies left: a study to generate for a reader without Pro, while the
    /// quota loads, as the shared card shows a placeholder badge then.
    func isDayBadgeLoading(_ card: DayStudyCardUiModel) -> Bool {
        DayStudyCardModeKind(card.mode) == .generate && !card.isPro &&
            NativeLoadable.shared.isLoading(loadable: card.quota)
    }

    var dayPhases: [String] {
        [
            text("day_phase_reading"),
            text("day_phase_chapters"),
            text("day_phase_context"),
            text("day_phase_questions"),
        ]
    }

    func tabTitle(_ tab: DayStudyTabKind) -> String {
        switch tab {
        case .summary: text("day_tab_summary")
        case .context: text("day_tab_context")
        case .questions: text("day_tab_questions")
        }
    }

    /// The phase a day study is in, such as "Summarizing each chapter"; the last one past the end.
    func dayPhase(index: Int) -> String {
        let phases = dayPhases
        return phases[min(max(index, 0), phases.count - 1)]
    }

    func waitForGenerations(count: Int32) -> String {
        format("day_wait_for_generations", Int(count))
    }

    // MARK: Background generation

    /// The header over several studies generating in the background: how many, and how many are ready.
    func backgroundHeader(total: Int, done: Int) -> String {
        if done >= total { return format("bg_header_done", total) }
        if done > 0 { return format("bg_header_mixed", total, done) }
        return format("bg_header_generating", total)
    }

    /// A job's title: the day's passages among several, or what happens to them for one.
    func backgroundTitle(label: String, isMulti: Bool, isDone: Bool) -> String {
        if isMulti { return label }
        return format(isDone ? "bg_done_title" : "bg_generating_title", label)
    }

    func backgroundSubtitle(phaseIndex: Int, isMulti: Bool, isDone: Bool) -> String {
        guard isDone else { return dayPhase(index: phaseIndex) }
        return text(isMulti ? "bg_multi_done_subtitle" : "bg_done_subtitle")
    }

    /// The card's quota, which the shared model keeps in a `Loadable` the framework doesn't export.
    static func dayQuota(_ card: DayStudyCardUiModel) -> DayStudyCardQuotaUiModel? {
        NativeLoadable.shared.valueOrNull(loadable: card.quota) as? DayStudyCardQuotaUiModel
    }
}

/// A badge's text and whether it takes the accent color.
struct StudyBadgeText: Equatable {
    let text: String
    let isAccent: Bool
}
