import Shared
import SwiftUI

/// The active subscription: its plan, when it was bought, when it renews or ends, and the store it came from.
struct SubscriptionDetailsView: View {
    let model: NativeScreenModel<
        SubscriptionDetailsViewModel,
        any SubscriptionDetailsUiState,
        any SubscriptionDetailsUiEvent
    >
    let onClose: () -> Void
    /// Read once: the sheet covers the screen, so the app language screen can't open while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ProText(localization: localization)
        NavigationStack {
            Group {
                if let loaded = model.state as? SubscriptionDetailsUiStateLoaded {
                    details(loaded, strings: strings)
                } else {
                    // The Error state closes the sheet from ProScreens; only loading reaches here.
                    ProgressView()
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .navigationTitle(strings.text("subscription_title"))
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("close"), action: onClose)
                }
            }
        }
        .environment(\.locale, localization.locale)
    }

    private func details(_ loaded: SubscriptionDetailsUiStateLoaded, strings: ProText) -> some View {
        List {
            Section {
                Label {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(strings.text("subscription_active"))
                            .font(.headline)
                        Text(strings.proPlanText(ProPlanKind(loaded.planType)))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                } icon: {
                    Image(systemName: "checkmark.seal")
                        .foregroundStyle(Color.accentColor)
                }
            }
            Section(strings.text("subscription_purchase_title")) {
                if let purchaseDate = loaded.purchaseDate {
                    detailRow(
                        title: strings.text("subscription_purchase_date"),
                        value: strings.dateTimeText(kotlinIsoDateTime: purchaseDate.description),
                        systemImage: "calendar"
                    )
                }
                if let expirationDate = loaded.expirationDate {
                    detailRow(
                        title: strings.text(loaded.willRenew ? "subscription_renews" : "subscription_expires"),
                        value: strings.dateTimeText(kotlinIsoDateTime: expirationDate.description),
                        systemImage: loaded.willRenew ? "arrow.triangle.2.circlepath" : "calendar.badge.clock"
                    )
                }
                if let store = PurchaseStoreKind(loaded.store) {
                    detailRow(
                        title: strings.text("subscription_origin"),
                        value: strings.storeText(store),
                        systemImage: "bag"
                    )
                }
            }
            if let store = PurchaseStoreKind(loaded.store) {
                manageSection(store, strings: strings)
            }
        }
        .groupedList()
    }

    /// Where to change or cancel the subscription: Apple's own subscriptions page for one bought on the App Store,
    /// and for any other store the name of the place it was bought at, which is the only one that can change it.
    @ViewBuilder
    private func manageSection(_ store: PurchaseStoreKind, strings: ProText) -> some View {
        if store == .appStore, let url = SubscriptionDetailsView.appStoreSubscriptionsUrl {
            Section {
                Button {
                    PlatformActions.open(url)
                } label: {
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(strings.text("subscription_manage"))
                                .foregroundStyle(Color.accentColor)
                            Text(strings.text("subscription_manage_app_store_hint"))
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                        Spacer(minLength: 8)
                        Image(systemName: "arrow.up.forward")
                            .font(.footnote.weight(.semibold))
                            .foregroundStyle(.secondary)
                            .accessibilityHidden(true)
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        } else if store != .appStore {
            Section {
            } footer: {
                Text(strings.manageElsewhereText(store))
            }
        }
    }

    /// Apple's page of the account's subscriptions, which the system opens in the App Store or in Settings.
    private static let appStoreSubscriptionsUrl = URL(string: "https://apps.apple.com/account/subscriptions")

    private func detailRow(title: String, value: String, systemImage: String) -> some View {
        LabeledContent {
            Text(value)
        } label: {
            Label {
                Text(title)
            } icon: {
                Image(systemName: systemImage)
                    .foregroundStyle(.secondary)
            }
        }
    }
}
