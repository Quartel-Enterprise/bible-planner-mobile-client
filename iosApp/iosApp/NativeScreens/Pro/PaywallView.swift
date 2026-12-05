import Shared
import SwiftUI

/// The paywall: the plans to choose from, what Pro unlocks, and the subscribe and restore actions.
struct PaywallView: View {
    let model: PaywallScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ProText(localization: localization)
        PaywallContent(state: model.state, strings: strings, onEvent: model.send)
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .leadingBar) {
                    Button {
                        model.send(PaywallUiEventOnBackClick.shared)
                    } label: {
                        Image(systemName: "chevron.backward")
                    }
                    .accessibilityLabel(strings.text("back"))
                }
            }
            .alert(model.error.map(strings.errorText) ?? "", isPresented: Bindable(model).isErrorShown) {
                Button(strings.text("ok"), role: .cancel) {}
            }
            .environment(\.locale, localization.locale)
    }
}

private struct PaywallContent: View {
    /// Keeps the column readable on an iPad or a Mac window.
    private let maxContentWidth: CGFloat = 640
    /// From this width a short screen (an iPhone on its side, an open iPhone Duo) has room for two columns.
    private let twoColumnMinWidth: CGFloat = 600

    let state: (any PaywallUiState)?
    let strings: ProText
    let onEvent: (any PaywallUiEvent) -> Void

    #if os(iOS)
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #endif
    /// Whether the screen is wide enough for two columns, not its width, so a resize that doesn't cross the threshold
    /// doesn't redraw the screen.
    @State private var isWideEnoughForTwoColumns = false

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    /// At an accessibility text size the restore line, the terms and the legal links scroll with the page, under what
    /// Pro unlocks: floating with the button, they would take most of a small screen and couldn't scroll.
    private var floatsButtonOnly: Bool {
        dynamicTypeSize.isAccessibilitySize
    }

    /// The Mac has no size classes: its window keeps one column.
    private var usesTwoColumns: Bool {
        #if os(iOS)
        verticalSizeClass == .compact && isWideEnoughForTwoColumns
        #else
        false
        #endif
    }

    var body: some View {
        Group {
            if usesTwoColumns {
                twoColumns
            } else {
                oneColumn
            }
        }
        .background(Color(uiColor: .systemGroupedBackground))
        .onGeometryChange(for: Bool.self) { $0.size.width >= twoColumnMinWidth } action: {
            isWideEnoughForTwoColumns = $0
        }
    }

    /// The plans over what Pro unlocks, with the purchase floating at the bottom over a fade of the page.
    private var oneColumn: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                PaywallHero(strings: strings, isCompact: false)
                plans(sideBySide: PaywallMetrics.plansSideBySide)
                if let success = state as? PaywallUiStateSuccess {
                    features(success)
                    if floatsButtonOnly {
                        PaywallPurchase(state: success, part: .details, strings: strings, onEvent: onEvent)
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .padding(.bottom, 16)
            .frame(maxWidth: maxContentWidth)
            .frame(maxWidth: .infinity)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            if let success = state as? PaywallUiStateSuccess {
                PaywallPurchase(
                    state: success,
                    part: floatsButtonOnly ? .button : .all,
                    strings: strings,
                    onEvent: onEvent
                )
                    .padding(.horizontal, 16)
                    .padding(.top, 20)
                    .padding(.bottom, 8)
                    .frame(maxWidth: maxContentWidth)
                    .frame(maxWidth: .infinity)
                    .bottomFadeBackground(Color(uiColor: .systemGroupedBackground), opaqueFrom: 0.25)
            }
        }
    }

    /// What Pro unlocks beside the plans and the purchase, on a screen too short to stack them.
    private var twoColumns: some View {
        HStack(alignment: .top, spacing: 0) {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    PaywallHero(strings: strings, isCompact: true)
                    if let success = state as? PaywallUiStateSuccess {
                        features(success)
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
            }
            .frame(maxWidth: .infinity)
            ScrollView {
                VStack(alignment: .leading, spacing: 10) {
                    plans(sideBySide: true)
                    if let success = state as? PaywallUiStateSuccess {
                        PaywallPurchase(state: success, part: .all, strings: strings, onEvent: onEvent)
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
            }
            .scrollBounceBehavior(.basedOnSize)
            .frame(maxWidth: .infinity)
        }
    }

    @ViewBuilder
    private func plans(sideBySide: Bool) -> some View {
        if let success = state as? PaywallUiStateSuccess {
            VStack(alignment: .leading, spacing: 10) {
                Text(strings.text("choose_your_plan"))
                    .font(.title3.bold())
                    .accessibilityAddTraits(.isHeader)
                let layout = sideBySide ? AnyLayout(HStackLayout(spacing: 10)) : AnyLayout(VStackLayout(spacing: 10))
                layout {
                    ForEach(success.subscriptionPlans, id: \.type) { plan in
                        if let kind = PlanKind(plan.type) {
                            PaywallPlanCard(plan: plan, kind: kind, isStacked: sideBySide, strings: strings) {
                                onEvent(PaywallUiEventOnPlanSelected(planType: plan.type))
                            }
                        }
                    }
                }
                // Side by side, both cards take the taller one's height.
                .fixedSize(horizontal: false, vertical: true)
                .disabled(success.isPurchasing)
                .opacity(success.isPurchasing ? 0.5 : 1)
            }
        } else if state is PaywallUiStateError {
            errorCard
        } else {
            plansSkeleton
        }
    }

    private func features(_ success: PaywallUiStateSuccess) -> some View {
        let features = success.premiumFeatures.compactMap(PremiumFeatureKind.init)
        return VStack(alignment: .leading, spacing: 12) {
            Text(strings.text("what_you_unlock"))
                .font(.footnote.bold())
                .foregroundStyle(.secondary)
                .textCase(.uppercase)
                .kerning(0.6)
                .accessibilityAddTraits(.isHeader)
            ForEach(features, id: \.self) { feature in
                PremiumFeatureRow(
                    title: strings.featureTitle(feature),
                    subtext: strings.featureSubtext(feature)
                )
            }
        }
    }

    /// The plans' shape while the store answers.
    private var plansSkeleton: some View {
        VStack(spacing: 10) {
            SkeletonBlock(height: 72, cornerRadius: PaywallMetrics.cardCornerRadius)
            SkeletonBlock(height: 72, cornerRadius: PaywallMetrics.cardCornerRadius)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(strings.text("loading_plans"))
    }

    /// The plans didn't load: red only on the hairline and the symbol, and a way to ask the store again.
    private var errorCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label {
                Text(strings.text("error_message"))
                    .font(.subheadline)
            } icon: {
                Image(systemName: "exclamationmark.circle")
                    .foregroundStyle(.red)
            }
            Button {
                onEvent(PaywallUiEventOnRetryClick.shared)
            } label: {
                Text(strings.text("retry"))
                    .fontWeight(.semibold)
                    .padding(.horizontal, 8)
            }
            .buttonStyle(.bordered)
            .buttonBorderShape(.capsule)
            .controlSize(.large)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .overlay(RoundedRectangle(cornerRadius: PaywallMetrics.cardCornerRadius).strokeBorder(.red, lineWidth: 1))
    }
}

enum PaywallMetrics {
    /// The plan cards and the error card round like the system's grouped sections.
    static var cardCornerRadius: CGFloat {
        GroupedCard.cornerRadius
    }

    /// A Mac window lays the two plans side by side, where an iPhone or an iPad stacks them.
    static var plansSideBySide: Bool {
        #if os(macOS)
        true
        #else
        false
        #endif
    }
}

/// The crown on a neutral tile beside "Become Pro" and the subtitle. Nothing here is gold or filled with the accent.
private struct PaywallHero: View {
    let strings: ProText
    let isCompact: Bool

    var body: some View {
        HStack(spacing: 12) {
            AccentIconTile(systemImage: "crown", size: isCompact ? .compact : .regular)
            VStack(alignment: .leading, spacing: 2) {
                Text(strings.text("title_become") + " " + strings.text("title_pro"))
                    .font(isCompact ? .title2.bold() : .largeTitle.bold())
                    .accessibilityAddTraits(.isHeader)
                Text(strings.text("subtitle"))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct PremiumFeatureRow: View {
    let title: String
    let subtext: String

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 12) {
            Image(systemName: "checkmark")
                .font(.body.weight(.semibold))
                .foregroundStyle(Color.accentColor)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.callout.weight(.semibold))
                Text(subtext)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
        .accessibilityElement(children: .combine)
    }
}

/// Subscribe with the selected plan's price, restore an earlier purchase, and the terms: that the plan renews by
/// itself and for how much, where the payment happens, and the Terms of Use and the Privacy Policy.
private struct PaywallPurchase: View {
    /// What of the purchase a place shows: the subscribe button, what goes under it, or both.
    enum Part {
        case all
        case button
        case details
    }

    let state: PaywallUiStateSuccess
    let part: Part
    let strings: ProText
    let onEvent: (any PaywallUiEvent) -> Void

    #if os(macOS)
    /// Whether the last action was Subscribe, which waits on the browser checkout, rather than Restore, which only asks
    /// the server: both set `isPurchasing`, and only the checkout has a browser tab to finish in.
    @State private var isCheckingOut = false
    #endif

    private var selectedPlan: SubscriptionPlanPresentationModel? {
        state.subscriptionPlans.first(where: { $0.isSelected })
    }

    var body: some View {
        VStack(spacing: 10) {
            if part != .details {
                subscribeButton
            }
            if part != .button {
                restoreButton
                terms
            }
        }
        .frame(maxWidth: .infinity)
    }

    @ViewBuilder
    private var subscribeButton: some View {
            Button {
                #if os(macOS)
                isCheckingOut = true
                #endif
                onEvent(PaywallUiEventOnStartProJourneyClick.shared)
            } label: {
                Group {
                    if state.isPurchasing {
                        ProgressView()
                    } else {
                        Text(subscribeText)
                            .lineLimit(1)
                            .minimumScaleFactor(0.8)
                    }
                }
                .fontWeight(.semibold)
                .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .buttonBorderShape(.capsule)
            .controlSize(.large)
            .disabled(state.isPurchasing)
            .shadow(color: .black.opacity(0.12), radius: 8, y: 2)
            #if os(macOS)
            if state.isPurchasing && isCheckingOut {
                // The checkout is a browser tab: say where to finish it, since this window only waits.
                Label(strings.text("browser_checkout_waiting"), systemImage: "safari")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            #endif
    }

    private var restoreButton: some View {
            Button {
                #if os(macOS)
                isCheckingOut = false
                #endif
                onEvent(PaywallUiEventOnRestorePurchases.shared)
            } label: {
                (Text(strings.text("already_subscribed")).foregroundStyle(.secondary)
                    + Text(" ")
                    + Text(strings.text("restore_purchase")).fontWeight(.semibold).foregroundStyle(.tint))
                    .font(.subheadline)
                    .multilineTextAlignment(.center)
            }
            .buttonStyle(.plain)
            .disabled(state.isPurchasing)
            .opacity(state.isPurchasing ? 0.45 : 1)
    }

    private var terms: some View {
        VStack(spacing: 4) {
            Text(strings.termsText(plan: selectedPlan, storeName: state.storeName))
                .multilineTextAlignment(.center)
            HStack(spacing: 6) {
                legalLink("terms_of_use", link: .termsOfService)
                Text(verbatim: "·")
                    .accessibilityHidden(true)
                legalLink("privacy_policy", link: .privacyPolicy)
            }
        }
        .font(.footnote)
        .foregroundStyle(.secondary)
    }

    /// Through the ViewModel, which tracks the tap and hands back the page to open.
    private func legalLink(_ key: String, link: PaywallLegalLink) -> some View {
        Button {
            onEvent(PaywallUiEventOnLegalLinkClick(link: link))
        } label: {
            Text(strings.text(key))
                .underline()
                .foregroundStyle(Color.secondary)
        }
        .buttonStyle(.plain)
        .accessibilityRemoveTraits(.isButton)
        .accessibilityAddTraits(.isLink)
    }

    private var subscribeText: String {
        let subscribe = strings.text("subscribe")
        guard let selectedPlan, let price = strings.priceText(selectedPlan) else { return subscribe }
        return "\(subscribe) · \(price)"
    }
}
