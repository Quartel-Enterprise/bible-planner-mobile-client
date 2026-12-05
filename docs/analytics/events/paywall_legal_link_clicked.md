# paywall_legal_link_clicked

**Tier:** P2 | **Domain:** Monetization

Counts how often people open the Terms of Service or the Privacy Policy from the paywall, the links the stores ask a subscription screen to carry.

## When it fires

The user taps "Terms of Service" or "Privacy Policy" under the paywall's Subscribe button.

## Trigger source

`feature/paywall/.../viewmodel/PaywallViewModel.kt` — `PaywallUiEvent.OnLegalLinkClick(link)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `option` | string | `terms_of_service` | The link tapped: `terms_of_service` \| `privacy_policy` (from `PaywallLegalLink`) |

## Notes

- Fires only when the page is opened: a second tap within a second of the first, on either link, opens nothing and is not tracked.
- The same pages open from the Profile tab, tracked there as [profile_option_clicked](profile_option_clicked.md).
- The native Android paywall and the web paywall track it, though the web binds `SilentAnalyticsService`, so nothing is sent from there yet. The iOS paywall draws the same links but opens them directly, untracked. On the web the links keep their address, so one the browser opens itself (from its menu, with a middle click or a modifier key) is not tracked.
