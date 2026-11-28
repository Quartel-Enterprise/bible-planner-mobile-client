import Foundation
import Shared

/// Maps the annotations screen's state to text in the in-app language.
struct AnnotationsText: Equatable, LocalizedStringTable {
    static let table = "Annotations"

    let localization: NativeLocalization
    /// Book names by `BookId` name, loaded from the shared Compose resources through `NativeBookNames`.
    let bookNames: [String: String]

    var dates: RelativeDateText {
        RelativeDateText(localization: localization)
    }

    // MARK: Passages

    /// A passage's reference, such as "Genesis 3:1-3, 5".
    func reference(_ passage: AnnotatedPassage) -> String {
        AnnotationsText.reference(
            bookName: bookNames[passage.chapter.bookId.name] ?? "",
            chapterNumber: passage.chapter.chapterNumber,
            verseNumbers: passage.verseNumbers
        )
    }

    /// The same reference as the shared `verseReferenceLabel`, for screens that name a passage by its parts.
    static func reference(bookName: String, chapterNumber: Int32, verseNumbers: [KotlinInt]) -> String {
        let chapter = "\(bookName) \(chapterNumber)"
        guard !verseNumbers.isEmpty else { return chapter }
        return "\(chapter):\(NativeVerseReferences.shared.getVerseNumbersLabel(verseNumbers: verseNumbers))"
    }

    // MARK: Filters

    func typeTitle(_ type: AnnotationTypeFilter) -> String {
        switch AnnotationTypeKind(type) {
        case .all: text("type_all")
        case .highlights: text("type_highlights")
        case .saved: text("type_saved")
        case .notes: text("type_notes")
        }
    }

    func bookTitle(_ bookId: BookId?) -> String {
        guard let bookId else { return text("filter_all_books") }
        return bookNames[bookId.name] ?? ""
    }

    /// The book menu's label: the selected book, or "Book" while every book shows.
    func bookMenuTitle(_ content: AnnotationsContentUiModel) -> String {
        guard let bookId = content.selectedBookId else { return text("filter_book") }
        return bookTitle(bookId)
    }

    /// A period as its menu option or its menu's label (`isMenuLabel`), where any date reads "Date".
    func periodTitle(_ period: AnnotationPeriod, content: AnnotationsContentUiModel, isMenuLabel: Bool) -> String {
        let kind = AnnotationPeriodKind(period)
        if kind == .custom, let range = content.customRange {
            return rangeText(range, todayIsoDate: content.today.description)
        }
        if kind == .any, isMenuLabel {
            return text("filter_date")
        }
        switch kind {
        case .any: return text("period_any")
        case .today: return text("period_today")
        case .last7Days: return text("period_last_7_days")
        case .last30Days: return text("period_last_30_days")
        case .custom: return text("period_custom")
        }
    }

    /// A period option with its count, except the custom range before one is picked.
    func periodOption(_ filter: PeriodFilterUiModel, content: AnnotationsContentUiModel) -> String {
        let title = periodTitle(filter.period, content: content, isMenuLabel: false)
        if AnnotationPeriodKind(filter.period) == .custom, content.customRange == nil {
            return title
        }
        return counted(title, filter.count)
    }

    func counted(_ title: String, _ count: Int32) -> String {
        "\(title) (\(count))"
    }

    func colorFilterLabel(_ color: any HighlightColor) -> String {
        format("color_filter", colorName(color))
    }

    private func colorName(_ color: any HighlightColor) -> String {
        guard let preset = color as? HighlightColorPreset,
              let kind = PresetHighlightKind(rawValue: preset.preset.name)
        else { return text("color_custom") }
        switch kind {
        case .teal: return text("color_teal")
        case .green: return text("color_green")
        case .yellow: return text("color_yellow")
        case .pink: return text("color_pink")
        case .orange: return text("color_orange")
        case .purple: return text("color_purple")
        }
    }

    /// Such as "3 Mar" or, from another year, "3 Mar 2025"; one day alone when the range starts and ends on it.
    private func rangeText(_ range: AnnotationDateRange, todayIsoDate: String) -> String {
        let todayYear = PlanDate(kotlinIsoDate: todayIsoDate)?.yearText(locale: locale)
        let start = shortDate(range.start.description, todayYear: todayYear)
        guard range.start.description != range.end.description else { return start }
        return "\(start) – \(shortDate(range.end.description, todayYear: todayYear))"
    }

    private func shortDate(_ isoDate: String, todayYear: String?) -> String {
        guard let date = PlanDate(kotlinIsoDate: isoDate) else { return isoDate }
        return date.yearText(locale: locale) == todayYear ? date.shortText(locale: locale) : date.mediumText(locale: locale)
    }

    // MARK: Groups and counts

    func groupTitle(_ label: any AnnotationGroupLabel) -> String {
        if label is AnnotationGroupLabelToday {
            return dates.text("today")
        }
        if label is AnnotationGroupLabelYesterday {
            return dates.text("yesterday")
        }
        guard let month = label as? AnnotationGroupLabelMonthOfYear else { return "" }
        let monthName = monthName(ordinal: Int(month.month.ordinal))
        guard let year = month.year else { return monthName }
        return "\(monthName) \(year.intValue)"
    }

    /// The month's standalone name, capitalized like the shared label ("Março" rather than "março").
    private func monthName(ordinal: Int) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.locale = locale
        let names = calendar.standaloneMonthSymbols
        guard names.indices.contains(ordinal) else { return "" }
        let name = names[ordinal]
        return name.prefix(1).uppercased(with: locale) + name.dropFirst()
    }

    func itemCount(_ count: Int32) -> String {
        format("item_count", Int(count))
    }

    func otherVersionCount(_ otherVersion: OtherVersionAnnotationsUiModel) -> String {
        format("other_version_count", Int(otherVersion.count), otherVersion.versionAbbreviation)
    }
}
