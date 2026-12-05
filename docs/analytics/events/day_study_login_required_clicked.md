# day_study_login_required_clicked

**Tier:** P2 | **Domain:** DayStudy

Captures the user interacting with the Day Study card while signed out, triggering the login-required warning. This click also triggers navigation to the login-warning dialog (which `screen_view` logs separately), so this event isolates click-through intent from the resulting screen-view.

## When it fires

A signed-out user taps the Day Study card/action on the Day screen, opening the login-warning dialog with reason `day_study`.

## Trigger source

`feature/day/src/commonMain/kotlin/com/quare/bibleplanner/feature/day/presentation/model/DayUiEvent.kt` — `DayUiEvent.OnDayStudyLoginRequired`

## Parameters

None.

## Notes

- Navigates to `LoginWarningNavRoute` with `reason = day_study`. Related: [screen_view](screen_view.md) (`login_warning` with `reason`) fires separately once the dialog becomes visible; [login_warning_shown](login_warning_shown.md), [login_warning_accepted](login_warning_accepted.md), and [login_warning_dismissed](login_warning_dismissed.md) cover the resulting funnel.
- Only the study card on the Day screen sends it. The iOS app's SwiftUI Day screen opened the day study route from a row instead of drawing that card until the SwiftUI card replaced that row, so iOS app versions from the SwiftUI Day screen until then never send it (the route's own login check covers them); later iOS versions send it from the SwiftUI card. The React web app's Day screen likewise opened the route from a row until it drew the card, so web versions from before the card never sent it; later web versions send it from the web card.
