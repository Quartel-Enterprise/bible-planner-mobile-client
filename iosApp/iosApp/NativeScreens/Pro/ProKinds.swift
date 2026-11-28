import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 * A name Kotlin adds later is left out until it gets its own text here.
 */

enum PremiumFeatureKind: Hashable {
    case aiDayStudy
    case aiChapterStudy
    case aiChat
    case chapterListening
    case adFree
    case highlightColors
    case shareImageStyle
    case unlimitedNotes(maxFreeNotes: Int)

    init?(_ feature: any PremiumFeature) {
        if let notes = feature as? UnlimitedNotesPremiumFeature {
            self = .unlimitedNotes(maxFreeNotes: Int(notes.maxFreeNotes))
            return
        }
        switch (feature as? FixedPremiumFeature)?.name {
        case "AI_DAY_STUDY": self = .aiDayStudy
        case "AI_CHAPTER_STUDY": self = .aiChapterStudy
        case "AI_CHAT": self = .aiChat
        case "CHAPTER_LISTENING": self = .chapterListening
        case "AD_FREE": self = .adFree
        case "HIGHLIGHT_COLORS": self = .highlightColors
        case "SHARE_IMAGE_STYLE": self = .shareImageStyle
        default: return nil
        }
    }

    /// The feature's part of its string keys, `feature_<key>` and `feature_<key>_subtext`.
    var key: String {
        switch self {
        case .aiDayStudy: "ai_day_study"
        case .aiChapterStudy: "ai_chapter_study"
        case .aiChat: "ai_chat"
        case .chapterListening: "chapter_listening"
        case .adFree: "ad_free"
        case .highlightColors: "highlight_colors"
        case .shareImageStyle: "share_image_style"
        case .unlimitedNotes: "unlimited_notes"
        }
    }
}

enum PlanKind: String {
    case monthly = "Monthly"
    case annual = "Annual"

    init?(_ type: SubscriptionPlanType) {
        self.init(rawValue: type.name)
    }
}

enum PaywallErrorKind: String {
    case purchaseCancelled = "PURCHASE_CANCELLED"
    case network = "NETWORK"
    case paymentPending = "PAYMENT_PENDING"
    case restorePurchaseFailed = "RESTORE_PURCHASE_FAILED"
    case browserCheckoutNotConfirmed = "BROWSER_CHECKOUT_NOT_CONFIRMED"
    case unknown = "UNKNOWN"

    init(_ error: PaywallError) {
        self = PaywallErrorKind(rawValue: error.name) ?? .unknown
    }
}

enum TeaserReasonKind: String {
    case highlightCustomColor = "HIGHLIGHT_CUSTOM_COLOR"
    case chapterStudyLimit = "CHAPTER_STUDY_LIMIT"
    case chapterListeningLimit = "CHAPTER_LISTENING_LIMIT"
    case chapterListeningFreeLimit = "CHAPTER_LISTENING_FREE_LIMIT"
    case chapterListeningProOnly = "CHAPTER_LISTENING_PRO_ONLY"
    case shareImageStyle = "SHARE_IMAGE_STYLE"

    /// nil for a reason added in Kotlin and not mirrored here yet, which gets the paywall's general pitch.
    init?(_ reason: PaywallTeaserReason) {
        self.init(rawValue: reason.name)
    }
}

enum StudyUnlockVideoKind: String {
    case loading = "LOADING"
    case ready = "READY"
    case playing = "PLAYING"
    case unavailable = "UNAVAILABLE"

    /// nil for a state added in Kotlin and not mirrored here yet, which shows no caption and no way to watch.
    init?(_ state: StudyUnlockVideoState) {
        self.init(rawValue: state.name)
    }
}

enum ProPlanKind: String {
    case monthly = "MONTHLY"
    case annual = "ANNUAL"
    case unknown = "UNKNOWN"

    init(_ type: ProPlanType) {
        self = ProPlanKind(rawValue: type.name) ?? .unknown
    }
}

enum PurchaseStoreKind: String {
    case appStore = "APP_STORE"
    case playStore = "PLAY_STORE"
    case web = "WEB"

    init?(_ store: PurchaseStore?) {
        guard let store else { return nil }
        self.init(rawValue: store.name)
    }
}

/// A failed purchase or restore, shown as an alert in place of the shared screen's snackbar.
struct PaywallErrorAlert: Equatable {
    let kind: PaywallErrorKind
    let storeName: String
}
