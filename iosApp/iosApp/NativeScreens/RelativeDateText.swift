import Foundation
import Shared

/// Dates and times relative to now, as the shared `RelativeTime` and `DateRepresentation` describe them, in the
/// in-app language; the same labels as the Android design system's `date` package.
struct RelativeDateText: Equatable, LocalizedStringTable {
    static let table = "Dates"

    let localization: NativeLocalization

    /// Such as "Active now", "5 min ago" or "Yesterday".
    func relativeTime(_ time: any RelativeTime) -> String {
        switch time {
        case let minutes as RelativeTimeMinutesAgo: format("minutes_ago", Int(minutes.minutes))
        case let hours as RelativeTimeHoursAgo: format("hours_ago", Int(hours.hours))
        case let older as RelativeTimeOlderThanADay: dateRepresentation(older.representation)
        default: text("active_now")
        }
    }

    /// Such as "Today", "3 days ago" or, past the last month, the medium date.
    func dateRepresentation(_ representation: any DateRepresentation) -> String {
        switch representation {
        case is DateRepresentationToday: text("today")
        case is DateRepresentationYesterday: text("yesterday")
        case is DateRepresentationTomorrow: text("tomorrow")
        case let days as DateRepresentationDaysAgo: format("days_ago", Int(days.days))
        case is DateRepresentationLastWeek: text("last_week")
        case let weeks as DateRepresentationWeeksAgo: format("weeks_ago", Int(weeks.weeks))
        case is DateRepresentationLastMonth: text("last_month")
        case let months as DateRepresentationMonthsAgo: format("months_ago", Int(months.months))
        case let custom as DateRepresentationCustom:
            PlanDate(kotlinIsoDate: custom.date.description)?.mediumText(locale: locale) ?? custom.date.description
        default: ""
        }
    }

    /// The day relative to today and the time on the system's 12 or 24-hour clock, such as "Yesterday, 14:05".
    func relativeDateTime(_ date: Date, representation: any DateRepresentation) -> String {
        "\(dateRepresentation(representation)), \(time(date))"
    }

    /// The month's standalone name for a Kotlin `Month`'s ordinal, capitalized like the shared labels ("Março" rather
    /// than "março").
    func monthName(ordinal: Int) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.locale = locale
        let names = calendar.standaloneMonthSymbols
        guard names.indices.contains(ordinal) else { return "" }
        let name = names[ordinal]
        return name.prefix(1).uppercased(with: locale) + name.dropFirst()
    }

    /// The in-app language decides the words, but the user's clock setting decides between 12 and 24 hours, which a
    /// locale built from a language tag alone would ignore.
    private func time(_ date: Date) -> String {
        let systemTimeFormat = DateFormatter.dateFormat(fromTemplate: "j", options: 0, locale: .autoupdatingCurrent) ?? ""
        var components = Locale.Components(locale: locale)
        // A 12-hour clock writes its hour as "h" or "K"; the day period may be "a", "b" or "B", or missing.
        let isTwelveHour = systemTimeFormat.contains("h") || systemTimeFormat.contains("K")
        components.hourCycle = isTwelveHour ? .oneToTwelve : .zeroToTwentyThree
        return date.formatted(.dateTime.hour().minute().locale(Locale(components: components)))
    }
}

extension Date {
    /// A Kotlin `Instant`, which Swift reads only as milliseconds since 1970.
    init(kotlinEpochMillis: Int64) {
        self.init(timeIntervalSince1970: TimeInterval(kotlinEpochMillis) / 1000)
    }
}
