# paywall_retry_clicked

**Tier:** P2 | **Domain:** Monetization

Counts how often people ask for the plans again after the paywall failed to load them. Together with [paywall_viewed](paywall_viewed.md) it shows how many paywall visits hit the error state and were not abandoned there.

## When it fires

The user taps "Try again" on the paywall's error card, shown when the subscription plans could not be loaded.

## Trigger source

`feature/paywall/.../viewmodel/PaywallViewModel.kt` — `PaywallUiEvent.OnRetryClick`

## Parameters

None.

## Notes

- Fires when the tap starts a new load, whether or not it brings the plans. A tap the ViewModel ignores (the plans are already loading or shown) is not tracked.
- The native Android paywall and the web paywall track it, though the web binds `SilentAnalyticsService`, so nothing is sent from there yet. The iOS paywall has its own "Try again", which builds a new ViewModel instead, so each of its retries counts as another [paywall_viewed](paywall_viewed.md) rather than this event.
