# subscription_details_dismissed

**Tier:** P2 | **Domain:** Monetization

Captures the user closing the subscription details dialog, which a Pro user opens from the profile to check their plan.

## When it fires

User closes the subscription details dialog (its close button, a tap outside it, system back, or a swipe down on the
iOS sheet). Once per dialog: a second close the same dialog reports (its close button and its dismiss request) is
ignored.

## Trigger source

`feature/subscription_details/src/commonMain/kotlin/com/quare/bibleplanner/feature/subscriptiondetails/presentation/viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.Dismiss`

## Parameters

None.

## Notes

- Destination impression for the dialog itself is covered by [screen_view](screen_view.md) (`subscription_details`, `dialog`).
- The iOS sheet and the Android dialog closing themselves because there is no active subscription send
  `SubscriptionDetailsUiEvent.OnNothingToShow` instead, which is not tracked.
