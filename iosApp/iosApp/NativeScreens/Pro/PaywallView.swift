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
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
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
    /// Keeps the column readable on an iPad or in landscape, like the Compose landscape layout's panels.
    private let maxContentWidth: CGFloat = 640

    let state: (any PaywallUiState)?
    let strings: ProText
    let onEvent: (any PaywallUiEvent) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 28) {
                PaywallHero(strings: strings)
                if let success = state as? PaywallUiStateSuccess {
                    plansSection(success)
                    featuresSection(success)
                } else if state is PaywallUiStateError {
                    errorCard
                } else {
                    ProgressView()
                        .frame(maxWidth: .infinity)
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 16)
            .frame(maxWidth: maxContentWidth)
            .frame(maxWidth: .infinity)
        }
        .background(Color(.systemGroupedBackground))
        .safeAreaInset(edge: .bottom) {
            if let success = state as? PaywallUiStateSuccess {
                PaywallFooter(state: success, strings: strings, onEvent: onEvent)
                    .frame(maxWidth: maxContentWidth)
                    .frame(maxWidth: .infinity)
                    .background(.bar)
            }
        }
    }

    private func plansSection(_ success: PaywallUiStateSuccess) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(strings.text("choose_your_plan"))
                .font(.title3.bold())
                .accessibilityAddTraits(.isHeader)
            ForEach(success.subscriptionPlans, id: \.type) { plan in
                if let kind = PlanKind(plan.type) {
                    PaywallPlanCard(plan: plan, kind: kind, strings: strings) {
                        onEvent(PaywallUiEventOnPlanSelected(planType: plan.type))
                    }
                    .disabled(success.isPurchasing)
                }
            }
        }
    }

    private func featuresSection(_ success: PaywallUiStateSuccess) -> some View {
        let features = success.premiumFeatures.compactMap(PremiumFeatureKind.init)
        return VStack(alignment: .leading, spacing: 16) {
            Text(strings.text("what_you_unlock"))
                .font(.footnote.weight(.semibold))
                .foregroundStyle(.secondary)
                .textCase(.uppercase)
                .accessibilityAddTraits(.isHeader)
            ForEach(features, id: \.self) { feature in
                PremiumFeatureRow(
                    title: strings.featureTitle(feature),
                    subtext: strings.featureSubtext(feature)
                )
            }
        }
    }

    private var errorCard: some View {
        Text(strings.text("error_message"))
            .font(.callout)
            .foregroundStyle(.red)
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(.red, lineWidth: 1))
    }
}

/// The crown, "Become Pro" with Pro in the accent color, and the subtitle.
private struct PaywallHero: View {
    let strings: ProText

    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: "crown.fill")
                .font(.system(size: 30, weight: .semibold))
                .foregroundStyle(Color.accentColor)
                .frame(width: 64, height: 64)
                .background(Color.accentColor.opacity(0.15), in: RoundedRectangle(cornerRadius: 18))
                .accessibilityHidden(true)
            (Text(strings.text("title_become")) + Text(" ") + Text(strings.text("title_pro")).foregroundStyle(.tint))
                .font(.largeTitle.bold())
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
            Text(strings.text("subtitle"))
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
    }
}

private struct PremiumFeatureRow: View {
    let title: String
    let subtext: String

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 12) {
            Image(systemName: "checkmark.circle.fill")
                .font(.title3)
                .foregroundStyle(Color.accentColor)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.subheadline.weight(.semibold))
                Text(subtext)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
        .accessibilityElement(children: .combine)
    }
}

/// Subscribe with the selected plan's price, restore an earlier purchase, and where the payment happens.
private struct PaywallFooter: View {
    let state: PaywallUiStateSuccess
    let strings: ProText
    let onEvent: (any PaywallUiEvent) -> Void

    var body: some View {
        VStack(spacing: 10) {
            Button {
                onEvent(PaywallUiEventOnStartProJourneyClick.shared)
            } label: {
                Group {
                    if state.isPurchasing {
                        ProgressView()
                    } else {
                        Text(subscribeText)
                            .lineLimit(1)
                    }
                }
                .fontWeight(.semibold)
                .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .disabled(state.isPurchasing)
            Button {
                onEvent(PaywallUiEventOnRestorePurchases.shared)
            } label: {
                (Text(strings.text("already_subscribed")).foregroundStyle(.secondary)
                    + Text(" ")
                    + Text(strings.text("restore_purchase")).fontWeight(.semibold).foregroundStyle(.tint))
                    .font(.footnote)
                    .multilineTextAlignment(.center)
            }
            .buttonStyle(.plain)
            .disabled(state.isPurchasing)
            Label(strings.format("footer_payment_info", state.storeName), systemImage: "lock.fill")
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
        .padding(.horizontal, 20)
        .padding(.top, 12)
        .padding(.bottom, 8)
    }

    private var subscribeText: String {
        let subscribe = strings.text("subscribe")
        guard let selected = state.subscriptionPlans.first(where: { $0.isSelected }),
              let price = strings.priceText(selected)
        else { return subscribe }
        return "\(subscribe) · \(price)"
    }
}
