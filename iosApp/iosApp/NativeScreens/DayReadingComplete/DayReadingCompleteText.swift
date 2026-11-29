import Foundation
import Shared

/// Maps the day reading complete state to text and SF Symbols in the in-app language.
struct DayReadingCompleteText: Equatable, LocalizedStringTable {
    static let table = "DayReadingComplete"

    let localization: NativeLocalization

    /// The planned day, such as "March 3", or nil for today's reading, which every text calls today.
    func dayLabel(_ state: DayReadingCompleteUiStateLoaded) -> String? {
        guard DayTimingKind(state.timing) != .onTime,
              let isoDate = state.plannedReadDate?.description,
              let date = PlanDate(kotlinIsoDate: isoDate)?.date
        else { return nil }
        return date.formatted(.dateTime.day().month(.wide).locale(locale))
    }

    func kicker(dayLabel: String?) -> String {
        guard let dayLabel else { return text("kicker_today") }
        return format("kicker_other_day", dayLabel.uppercased(with: locale))
    }

    func title(_ state: DayReadingCompleteUiStateLoaded, readingLabel: String, dayLabel: String?) -> String {
        guard let dayLabel else { return format("title_on_time", readingLabel) }
        return DayTimingKind(state.timing) == .overdue
            ? format("title_overdue", dayLabel)
            : format("title_early", dayLabel)
    }

    func body(_ state: DayReadingCompleteUiStateLoaded, dayLabel: String?) -> String {
        let count = Int(state.chapterCount)
        guard let dayLabel else { return format("body_on_time", count) }
        return DayTimingKind(state.timing) == .overdue
            ? format("body_overdue", count, dayLabel)
            : format("body_early", count, dayLabel)
    }

    func cardTitle(dayLabel: String?) -> String {
        guard let dayLabel else { return text("card_title_today") }
        return format("card_title_other_day", dayLabel)
    }

    func cardSubtitle(readingLabel: String, chapterCount: Int32) -> String {
        format("card_subtitle", readingLabel, Int(chapterCount))
    }

    func ctaTitle(_ cta: any StudyCtaState, isToday: Bool) -> String {
        if let exhausted = cta as? StudyCtaStateFreeExhausted {
            return exhausted.isRewardedUnlockOffered ? text("cta_unlock") : text("cta_subscribe")
        }
        if cta is StudyCtaStateFreeWithQuota {
            return isToday ? text("cta_generate_today") : text("cta_generate_other_day")
        }
        return isToday ? text("cta_view_today") : text("cta_view_other_day")
    }

    func ctaSymbol(_ cta: any StudyCtaState) -> String {
        guard let exhausted = cta as? StudyCtaStateFreeExhausted else { return "sparkles" }
        return exhausted.isRewardedUnlockOffered ? "lock.open" : "crown"
    }

    /// The free analyses left, or that they are used up; nil for Pro.
    func hint(_ cta: any StudyCtaState) -> String? {
        if let quota = cta as? StudyCtaStateFreeWithQuota {
            return format("quota_hint", Int(quota.remaining), Int(quota.limit))
        }
        if let exhausted = cta as? StudyCtaStateFreeExhausted {
            return format("quota_exhausted", Int(exhausted.limit))
        }
        return nil
    }
}
