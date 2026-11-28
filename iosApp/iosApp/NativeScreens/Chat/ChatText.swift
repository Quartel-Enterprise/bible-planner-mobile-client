import Foundation
import Shared

/// Kotlin enums reach Swift as classes, so this mirrors `ChatInputMode` by `name` for an exhaustive switch.
enum ChatInputModeKind: String {
    case enabled = "ENABLED"
    case cooldown = "COOLDOWN"
    case locked = "LOCKED"

    init(_ mode: ChatInputMode) {
        self = ChatInputModeKind(rawValue: mode.name) ?? .enabled
    }
}

/// What the chat shows for a failed send: the offline card with a retry, the rate limit card with its countdown, or
/// nothing for the free limit, which locks the composer instead.
enum ChatFailureKind: Equatable {
    case offline
    case rateLimited

    init?(_ failure: any ChatSendFailureModel) {
        switch failure {
        case is ChatSendFailureModelLimitReached: return nil
        case is ChatSendFailureModelRateLimited: self = .rateLimited
        default: self = .offline
        }
    }
}

/// Maps the chat's state to text in the in-app language.
struct ChatText: Equatable, LocalizedStringTable {
    static let table = "Chat"

    let localization: NativeLocalization

    var dates: RelativeDateText {
        RelativeDateText(localization: localization)
    }

    func welcome(contextLabel: String?) -> String {
        guard let contextLabel else { return text("welcome_generic") }
        return format("welcome_with_context", contextLabel)
    }

    func contextPill(contextLabel: String?) -> String {
        guard let contextLabel else { return text("context_empty") }
        return format("context_loaded", contextLabel)
    }

    func inputPlaceholder(contextLabel: String?) -> String {
        guard let contextLabel else { return text("input_placeholder_generic") }
        return format("input_placeholder_with_context", contextLabel)
    }

    func suggestionBarTitle(count: Int) -> String {
        count == 1 ? text("suggestion_bar_single") : format("suggestion_bar_many", count)
    }

    func freeQuestionsLeft(_ quota: ChatQuotaUiModel) -> String {
        format("free_questions_left", Int(quota.remainingFree))
    }

    func failureTitle(_ kind: ChatFailureKind) -> String {
        text(kind == .rateLimited ? "rate_limit_title" : "offline_title")
    }

    func failureMessage(_ kind: ChatFailureKind) -> String {
        text(kind == .rateLimited ? "rate_limit_message" : "offline_message")
    }

    /// A history section's title; a month of an earlier year names its year, which would otherwise read the same as
    /// that month of this year.
    func bucketTitle(_ bucket: any ChatConversationBucket) -> String {
        switch bucket {
        case is ChatConversationBucketToday: return dates.text("today")
        case is ChatConversationBucketYesterday: return dates.text("yesterday")
        case let month as ChatConversationBucketInMonth:
            let name = dates.monthName(ordinal: Int(month.month.ordinal))
            let currentYear = Calendar(identifier: .gregorian).component(.year, from: Date())
            guard Int(month.year) != currentYear else { return name }
            return format("bucket_month_year", name, Int(month.year))
        default: return text("bucket_last_seven_days")
        }
    }

    /// A stable identity for a history section.
    static func bucketKey(_ bucket: any ChatConversationBucket) -> String {
        switch bucket {
        case is ChatConversationBucketToday: "today"
        case is ChatConversationBucketYesterday: "yesterday"
        case let month as ChatConversationBucketInMonth: "month-\(month.month.ordinal)-\(month.year)"
        default: "last-seven-days"
        }
    }
}
