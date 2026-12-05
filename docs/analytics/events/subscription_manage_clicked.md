# subscription_manage_clicked

**Tier:** P1 | **Domain:** Monetization

Captures a Pro user asking to manage their subscription from the subscription details, the only path the app offers toward changing or cancelling the plan. A rise here ahead of a drop in renewals points at churn before the store reports it.

## When it fires

The user taps "Manage subscription" in the subscription details and the ViewModel opens the store's own subscriptions page (Google Play or the App Store); the dialog stays open. A second tap within a second is ignored and not tracked.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnManageSubscriptionClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `store` | string | `play_store` | Where the subscription was bought: `play_store` \| `app_store` (from `PurchaseStore`). |

## Notes

- The row only shows where the subscription can be managed from the device in hand (a Google Play subscription on Android, an App Store one on iOS, iPadOS and macOS); bought elsewhere, the dialog names the store instead. A subscription bought on the web or of an unknown store has no page to open, so nothing is tracked.
- The native Android dialog, the SwiftUI sheet and the web dialog track it, though the web binds `SilentAnalyticsService`, so nothing is sent from there yet. The web shows the row for a Google Play subscription too, whose page opens in any browser, and names the App Store for one bought there.
