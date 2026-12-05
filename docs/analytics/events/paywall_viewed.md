# paywall_viewed

**Tier:** P1 | **Domain:** Monetization

Captures every paywall impression together with the surface that drove the user there. This is the top of the purchase funnel: conversion rate per entry point (`profile_menu` vs `day_study` vs `notes_limit` vs `chat`) tells which feature gate actually sells Pro.

## When it fires

The paywall screen is shown, regardless of which flow navigated to it — once per `PaywallViewModel` instance.

On the web, "Try again" on the plans that failed to load draws the paywall with a new `PaywallViewModel` instead of
sending `PaywallUiEvent.OnRetryClick`, as Android and the SwiftUI screens do. The web binds `SilentAnalyticsService`,
so nothing is sent there today; once the web sends analytics, each retry would count as another impression.

## Trigger source

`feature/paywall/.../presentation/viewmodel/PaywallViewModel.kt` — the `init` block, reading `PaywallNavRoute.source`.

The `source` is a required constructor parameter of `PaywallNavRoute`, so a new way into the paywall cannot be added without declaring where it came from — it is a compile error, not a silent gap. Current callers:

| `source` | Caller |
|---|---|
| `profile_menu` | `feature/profile/.../ProfileViewModel.kt` — `ProfileOptionItemType.BECOME_PRO` |
| `day_study` | `feature/day/.../DayViewModel.kt` — the locked AI-study card on the Day screen |
| `day_study_detail` | `feature/day_study/.../DayStudyRouteViewModel.kt` — the same card on the day-study detail pane |
| `notes_limit` | `feature/add_notes_free_warning/.../AddNotesFreeWarningViewModel.kt` — the free-notes warning opened from a day note (`AddNotesFreeWarningType.DAY`) |
| `verse_notes_limit` | `feature/add_notes_free_warning/.../AddNotesFreeWarningViewModel.kt` — the same warning opened from a verse note (`AddNotesFreeWarningType.VERSE`) |
| `chat` | `feature/chat/.../ChatViewModel.kt` — the locked input bar after the free question quota runs out |
| `highlight_custom_color` | `feature/paywall_teaser/.../PaywallTeaserUiActionCollector.kt` — the paywall teaser sheet shown for `PaywallTeaserReason.HIGHLIGHT_CUSTOM_COLOR` |
| `chapter_study` | `feature/paywall_teaser/.../PaywallTeaserViewModel.kt` — the paywall teaser sheet shown for `PaywallTeaserReason.CHAPTER_STUDY_LIMIT`, when a free user has no chapter studies left |
| `share_image` | `feature/paywall_teaser/.../PaywallTeaserViewModel.kt` — the paywall teaser sheet shown for `PaywallTeaserReason.SHARE_IMAGE_STYLE`, when a free user taps a Pro option of the image composer (custom colour, photo background, remove mark) |

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Entry point: `PaywallEntrySource` in `core/model/.../route/`, lowercased |

## Notes

- Fires on the paywall being **shown**, not on the gate being clicked. Each gate logs its own click separately ([notes_limit_subscribe_clicked](notes_limit_subscribe_clicked.md), [ai_chat_subscribe_clicked](ai_chat_subscribe_clicked.md), [day_study_card_clicked](day_study_card_clicked.md) with `card_mode=locked`, [profile_option_clicked](profile_option_clicked.md), [paywall_teaser_subscribe_clicked](paywall_teaser_subscribe_clicked.md)), so click-through and impression stay separable — a gap between the two means navigation was cancelled or deduplicated.
- Redundant with [screen_view](screen_view.md) (`screen_name=paywall`), which carries the same `source` via the route mapper. It is kept as a distinct event for funnel continuity with the data collected before the source became a route parameter.
- `day_study` and `day_study_detail` are the same locked card rendered by two different ViewModels. They are kept apart so the historical meaning of `day_study` (Day screen only) stays intact.
- The same `init` block also reports a RevenueCat custom paywall impression (`TrackCustomPaywallImpression`), which is not analytics — it feeds RevenueCat's exposure data for Experiments. See [setup_revenuecat.md](../../setup_revenuecat.md#6-custom-paywall-impressions).
- Funnel: `paywall_viewed` → [paywall_plan_selected](paywall_plan_selected.md) → [purchase_started](purchase_started.md) → [purchase_completed](purchase_completed.md) / [purchase_failed](purchase_failed.md), all segmentable by `source`.
