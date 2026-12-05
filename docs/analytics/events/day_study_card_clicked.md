# day_study_card_clicked

**Tier:** P1 | **Domain:** DayStudy

Captures every tap on the AI study entry card, split by the card's mode and by which surface rendered it. This is the entry point of the AI-study funnel and — via the `locked` mode — a paywall driver.

## When it fires

The user taps the AI study card, in any of its modes, on either of the two surfaces that render it.

## Trigger source

- `feature/day_study/.../presentation/viewmodel/DayStudyViewModel.kt` — `DayStudyUiEvent.OnCardClick` (`source=day_screen`)
- `feature/day_study/.../presentation/viewmodel/DayStudyRouteViewModel.kt` — `DayStudyRouteUiEvent.OnCardClick` (`source=day_study_detail`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `card_mode` | string | `generate` | `view` \| `generate` \| `locked` (snake_case of `DayStudyCardMode`) |
| `is_pro` | string | `"false"` | Whether the user has the Pro entitlement |
| `source` | string | `day_screen` | Which surface rendered the card: `day_screen` \| `day_study_detail` |

## Notes

- What follows depends on the mode: `locked` → paywall ([paywall_viewed](paywall_viewed.md) with `source=day_study` or `day_study_detail`, matching this event's `source`); `generate` → login check then generation, navigating to the day-study route either way; `view` → navigate to the day-study route, which opens the cached study or regenerates.
- If a generation is already in flight, the tap just navigates to the day-study route (early return before the mode branch) — still log the click with the current `card_mode`.
- `generate` taps by anonymous users route to the login warning (covered by [screen_view](screen_view.md) with `reason=day_study`) without starting a generation.
- `source` was added when the detail pane started logging this event; before that, the detail pane's taps were not logged at all, so rows with no `source` are all `day_screen`.
- Funnel: `day_study_card_clicked` → [day_study_generation_started](day_study_generation_started.md) → [day_study_generation_completed](day_study_generation_completed.md) / [day_study_generation_failed](day_study_generation_failed.md) → [day_study_opened](day_study_opened.md).
- The iOS app's SwiftUI Day screen opened the day study route from a row instead of drawing the study card until the SwiftUI card replaced that row, so iOS app versions from the SwiftUI Day screen until then never send `source=day_screen`; their taps on the route's card send `source=day_study_detail`. Later iOS versions send `source=day_screen` again from the SwiftUI card, through the same `DayStudyUiEvent.OnCardClick`.
- The React web app's Day screen opened the day study route from a row until it drew the study card, so web versions from before the card never sent `source=day_screen`; their taps on the route's card sent `source=day_study_detail`. Since the card, the web sends `source=day_screen` from it, through the same `DayStudyUiEvent.OnCardClick` (`DayPresenter.handleStudyCardClick`), and `source=day_study_detail` from the day study route's card, including the automatic click that opens a study generated earlier, as the Compose pane does.
- On the day study route, a click that arrives while the study is already opening (a retry, a rewarded unlock or an earlier click still in progress) is dropped before this event, since it would start the study twice. The card's button is disabled then, so only the automatic click that opens a generated study can hit this.
