import Foundation
import Shared

/// Maps the paywall's state, and the Pro sheets around it, to text in the in-app language.
struct ProText: Equatable, LocalizedStringTable {
    static let table = "Pro"

    let localization: NativeLocalization

    // MARK: Paywall

    func featureTitle(_ feature: PremiumFeatureKind) -> String {
        text("feature_\(feature.key)")
    }

    func featureSubtext(_ feature: PremiumFeatureKind) -> String {
        if case let .unlimitedNotes(maxFreeNotes) = feature {
            return format("feature_unlimited_notes_subtext", maxFreeNotes)
        }
        return text("feature_\(feature.key)_subtext")
    }

    func planTitle(_ plan: PlanKind) -> String {
        switch plan {
        case .monthly: text("plan_monthly")
        case .annual: text("plan_annual")
        }
    }

    func planDescription(_ plan: PlanKind) -> String {
        switch plan {
        case .monthly: text("plan_monthly_description")
        case .annual: text("plan_annual_description")
        }
    }

    func planPeriod(_ plan: PlanKind) -> String {
        switch plan {
        case .monthly: text("per_month")
        case .annual: text("per_year")
        }
    }

    /// The plan's period as the unit of a price, such as "month" in "$4.99/month".
    func planUnit(_ plan: PlanKind) -> String {
        switch plan {
        case .monthly: text("month")
        case .annual: text("year")
        }
    }

    /// The selected plan's price for the subscribe button, such as "$4.99/month".
    func priceText(_ plan: SubscriptionPlanPresentationModel) -> String? {
        guard let kind = PlanKind(plan.type) else { return nil }
        return "\(plan.priceDescription)/\(planUnit(kind))"
    }

    /// The terms under the subscribe button: that the selected plan renews by itself and for how much, then where the
    /// payment happens. Without a plan this app knows, only the payment line.
    func termsText(plan: SubscriptionPlanPresentationModel?, storeName: String) -> String {
        let payment = format("footer_payment_info", storeName)
        guard let plan, let kind = PlanKind(plan.type) else { return payment }
        let renewal = switch kind {
        case .monthly: format("auto_renew_monthly", plan.priceDescription)
        case .annual: format("auto_renew_annual", plan.priceDescription)
        }
        return "\(renewal) \(payment)"
    }

    func errorText(_ alert: PaywallErrorAlert) -> String {
        switch alert.kind {
        case .purchaseCancelled: text("error_purchase_cancelled")
        case .network: text("error_network")
        case .paymentPending: text("error_payment_pending")
        case .restorePurchaseFailed: format("error_restore_purchase", alert.storeName)
        case .browserCheckoutNotConfirmed: text("error_browser_checkout_not_confirmed")
        case .unknown: text("error_unknown")
        }
    }

    // MARK: Paywall teaser

    func teaserTitle(_ reason: TeaserReasonKind?) -> String {
        switch reason {
        case nil: text("title_become") + " " + text("title_pro")
        case .highlightCustomColor: text("teaser_highlight_custom_color_title")
        case .chapterStudyLimit: text("teaser_chapter_study_limit_title")
        case .chapterListeningLimit, .chapterListeningFreeLimit: text("teaser_chapter_listening_limit_title")
        case .chapterListeningProOnly: text("teaser_chapter_listening_pro_only_title")
        case .shareImageStyle: text("teaser_share_image_style_title")
        }
    }

    func teaserBody(_ reason: TeaserReasonKind?) -> String {
        switch reason {
        case nil: text("subtitle")
        case .highlightCustomColor: text("teaser_highlight_custom_color_body")
        case .chapterStudyLimit: text("teaser_chapter_study_limit_body")
        case .chapterListeningLimit: text("teaser_chapter_listening_limit_body")
        case .chapterListeningFreeLimit: text("teaser_chapter_listening_limit_body_free")
        case .chapterListeningProOnly: text("teaser_chapter_listening_pro_only_body")
        case .shareImageStyle: text("teaser_share_image_style_body")
        }
    }

    func teaserDismiss(_ reason: TeaserReasonKind?) -> String {
        switch reason {
        case nil: text("not_now")
        case .highlightCustomColor: text("teaser_highlight_custom_color_dismiss")
        case .shareImageStyle: text("teaser_share_image_style_dismiss")
        case .chapterStudyLimit, .chapterListeningLimit, .chapterListeningFreeLimit, .chapterListeningProOnly:
            text("not_now")
        }
    }

    // MARK: Study unlock

    func studyUnlockTitle(_ surface: StudyUnlockSurface) -> String {
        isListening(surface) ? text("study_unlock_listening_title") : text("study_unlock_title")
    }

    func studyUnlockBody(_ surface: StudyUnlockSurface) -> String {
        isListening(surface) ? text("study_unlock_listening_body") : text("study_unlock_body")
    }

    func videoCaption(_ state: StudyUnlockUiState) -> String {
        switch StudyUnlockVideoKind(state.videoState) {
        case .loading: text("study_unlock_video_loading")
        case .unavailable:
            state.canUnlockWithoutVideo
                ? text("study_unlock_video_unavailable_free")
                : text("study_unlock_video_unavailable")
        case .ready, .playing: format("study_unlock_remaining_today", Int(state.rewardedRemainingToday))
        case nil: ""
        }
    }

    // MARK: Free notes limit

    func addNotesMessage(_ route: AddNotesFreeWarningNavRoute) -> String {
        let key = route.type.name == "VERSE" ? "add_notes_verse_message" : "add_notes_day_message"
        return format(key, Int(route.maxFreeNotesAmount))
    }

    // MARK: Subscription details

    func proPlanText(_ plan: ProPlanKind) -> String {
        switch plan {
        case .monthly: text("subscription_plan_pro_monthly")
        case .annual: text("subscription_plan_pro_annual")
        case .unknown: text("subscription_plan_pro")
        }
    }

    func storeText(_ store: PurchaseStoreKind) -> String {
        switch store {
        case .appStore: text("subscription_store_app_store")
        case .playStore: text("subscription_store_google_play")
        case .web: text("subscription_store_web")
        }
    }

    /// Where a subscription bought outside the App Store is changed or cancelled.
    func manageElsewhereText(_ store: PurchaseStoreKind) -> String {
        switch store {
        case .web: text("subscription_manage_elsewhere_web")
        case .appStore, .playStore: format("subscription_manage_elsewhere_store", storeText(store))
        }
    }

    /// A Kotlin `LocalDateTime` read through its ISO-8601 `toString()`, such as "2025-03-01T14:05:09.123".
    func dateTimeText(kotlinIsoDateTime: String) -> String {
        let parts = kotlinIsoDateTime.split(separator: "T")
        let day = parts.first.map { $0.split(separator: "-").compactMap { Int($0) } } ?? []
        let time = parts.count > 1 ? parts[1].split(separator: ":").compactMap { Double($0) } : []
        guard day.count == 3 else { return kotlinIsoDateTime }
        var components = DateComponents()
        components.year = day[0]
        components.month = day[1]
        components.day = day[2]
        components.hour = time.first.map { Int($0) } ?? 0
        components.minute = time.count > 1 ? Int(time[1]) : 0
        // Kotlin's dates are Gregorian, while `Calendar.current` can be Buddhist or Japanese.
        guard let date = DayPickerDates.localCalendar.date(from: components) else { return kotlinIsoDateTime }
        return date.formatted(.dateTime.day().month(.abbreviated).year().hour().minute().locale(locale))
    }

    private func isListening(_ surface: StudyUnlockSurface) -> Bool {
        surface.name == "CHAPTER_LISTENING"
    }
}
