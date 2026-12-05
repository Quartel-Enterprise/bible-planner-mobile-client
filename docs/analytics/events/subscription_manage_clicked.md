# subscription_manage_clicked

**Tier:** P1 | **Domain:** Monetization

Captures a Pro user asking to manage their subscription from the subscription details, the only path the app offers toward changing or cancelling the plan. A rise here ahead of a drop in renewals points at churn before the store reports it.

## When it fires

The user taps "Manage subscription" in the subscription details. The UI then opens the store's own subscriptions page; the dialog stays open.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnManageSubscriptionClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `store` | string | `play_store` | Where the subscription was bought: `play_store` \| `app_store` \| `web` (from `PurchaseStore`). Absent when the store is unknown. |

## Notes

- The row only shows where the subscription can be managed from the device in hand (a Google Play subscription on Android); bought elsewhere, the dialog names the store instead and nothing is tracked.
- Only the native Android dialog sends it so far.
