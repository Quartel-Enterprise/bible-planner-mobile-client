# Analytics

This folder is the source of truth for every analytics event the app tracks (or plans to track). The goal is maximum traceability of user behavior: every screen the user sees and every meaningful action they take should produce an event, so funnels (reading progress, monetization, auth) and feature usage can be analyzed in Firebase Analytics / GA4.

Each event has its own file under [events/](events/) describing what it captures, when it fires, where in the code it triggers, and its parameters. This README defines the shared conventions those files rely on.

## Architecture

Events flow through the `AnalyticsService` abstraction in `core/provider/analytics`:

- **Android**: `AndroidAnalyticsService` delegates to the Firebase Analytics SDK.
- **iOS**: `IosAnalyticsService.swift` delegates to the Firebase iOS SDK (linked via SPM), injected through Koin.
- **Native macOS app**: the same `IosAnalyticsService.swift`, compiled into the `macosApp` target with the `FirebaseAnalyticsCore` product, as iOS links it. Events go to the Mac's own Firebase app (`com.quare.bibleplanner.macos`), with what Firebase's Apple SDK attaches on its own (app instance id, device and OS, app version), plus a `platform = macos` user property that `MacApp` sets once Firebase is configured, so Mac users can be told apart from iOS's in reports. `MacApp` configures Firebase only when the bundle has its gitignored `GoogleService-Info.plist`; without one, Kotlin binds `SilentAnalyticsService` and nothing is sent.
- **Web and the JVM**: `SilentAnalyticsService`, which sends nothing. The JVM target only runs tests and tools; `agent-cli` binds a recording service to print the events an action logs.

`AnalyticsService` exposes `setUserProperty` and `logEvent(name, params)`. ViewModels never touch `AnalyticsService` directly — they go through the `TrackEvent` use case (`core/provider/analytics/.../domain/usecase/TrackEvent.kt`). This folder is the source of truth for *what* to track; the sections below describe *how* tracking is enforced in code.

### Compile-time enforcement: every `UiEvent` declares its analytics decision

A user action can only ship without analytics if someone consciously decides so — the compiler enforces it. Every `XxxUiEvent` (the user-intent type each ViewModel receives via `onEvent`) implements the `UiEvent` marker (`core/presentation/.../UiEvent.kt`), which has one abstract member:

```kotlin
interface UiEvent {
    val analytics: EventAnalytics
}
```

Because the member is abstract, **adding a new `UiEvent` case that doesn't declare `analytics` is a compile error** — the same guarantee `NavRouteToDestinationMapper` gives for `screen_view`. The top-level split (`EventAnalytics`, in `core/provider/analytics/.../domain/model/`) answers whether the event is tracked at all:

- `Track` — the event is tracked. Splits on *how*:
  - `Track.Automatic(name, params)` — the event and its params are fully known from the event itself. The base ViewModel emits it automatically; do **not** also call `trackEvent` manually.
  - `Track.Manual(names)` — the event *is* tracked, but inside the `when` branch, because its params only exist after a domain call (e.g. `is_read` is the result of a toggle) or depend on `UiState`, or because the event is only sent on some paths of the branch (the player embedded beside the reader never sends `chapter_listening_player_closed`). Keep the `trackEvent(...)` call(s) in the branch; `names` lists every event name the branch may emit for that case.
- `NotTracked` — genuinely not a trackable action: UI plumbing only (scroll, menu open/close, animation callbacks, retry; see "Explicitly not tracked" below). No business action should ever be classified this way — if a case neither navigates nor calls `trackEvent`, that's a gap, not a `NotTracked`.

**Every click gets its own event, even when it also triggers navigation.** A click and the
resulting `screen_view` are different funnel signals — click-through rate vs. screen-view
rate are not the same number, and collapsing them loses the distinction. There is no "covered by
navigation" opt-out: a click that opens a screen/dialog/sheet gets its own `Track` event in
addition to whatever `screen_view` also logs. This applies uniformly, including bottom-tab/
nav-rail clicks (`bottom_tab_clicked`).

ViewModels that receive user intents extend `TrackedViewModel<XxxUiEvent>` (`core/presentation/.../TrackedViewModel.kt`), passing `TrackEvent` to the base and implementing `handleEvent` instead of `onEvent`. The base reads `event.analytics`, auto-emits any `Track.Automatic`, then delegates to `handleEvent`.

### Automated enforcement: `Track.Manual` names must actually be wired

Declaring a decision doesn't prove it's true, so `AnalyticsCatalogTest` (`core/provider/analytics/src/jvmTest/.../AnalyticsCatalogTest.kt`) statically checks the whole repo on every run of that module's `jvmTest`:

- every name listed in a `Track.Manual(names)` must appear in an actual `trackEvent(...)` call somewhere else in the same Gradle module (proof the wiring exists, not just the declaration);
- every name declared via `Track.Automatic` or `Track.Manual` anywhere must have a matching `docs/analytics/events/<name>.md` catalog entry;
- the catalog and the [event index](#event-index) below must match exactly, in both directions — an event file with no index row is as much a failure as an index row pointing at a file that doesn't exist. Only rows under `## Event index` count, so prose links elsewhere in this README don't accidentally satisfy the check.

Because this test reads files outside its own module's normal Gradle inputs, `core/provider/analytics/build.gradle.kts` explicitly declares `feature/`, `docs/analytics/events/` and this README as task inputs for `jvmTest` — without that, Gradle's up-to-date check wouldn't notice changes to other modules and the guarantee would silently stop firing.

## Naming conventions

- Event and parameter names are `snake_case`, `<object>_<action>` with the action in past tense (`chapter_read_toggled`, `purchase_completed`).
- GA4 limits: event names ≤ 40 chars, ≤ 25 parameters per event, parameter values ≤ 100 chars.
- Toggles are **one** event with an `is_*` true/false parameter (`is_read`, `is_favorite`), never two separate on/off events.
- GA4 has no boolean parameter type, so `TrackEventUseCase` sends every Kotlin `Boolean` as the string `"true"` or `"false"`, and the catalog lists those parameters as strings. Filter on the string in explorations and in the BigQuery export (`is_read = "true"`).
- Confirmation dialogs use the `*_confirmed` / `*_cancelled` suffix pair.
- Enum-valued parameters use `snake_case` values (`day_screen`, `user_cancelled`).

## Standard parameter dictionary

Parameters shared across many events are defined once here; event files reference them by name.

| Parameter | Type | Values / example | Description |
|---|---|---|---|
| `screen_name` | string | `read` | Stable destination identifier (see mapping below) |
| `screen_class` | string | `screen` \| `dialog` \| `bottom_sheet` \| `responsive` | What kind of destination is being shown (see mapping below) |
| `plan_type` | string | `chronological` \| `books` | Active reading plan |
| `week_number` | int | `12` | 1-based week within the plan |
| `day_number` | int | `3` | 1-based day within the week |
| `book_id` | string | `genesis` | Bible book identifier |
| `chapter_number` | int | `5` | 1-based chapter within the book |
| `source` | string | event-specific enum | Which surface triggered the event |
| `reason` | string | event-specific enum | Why the event happened (errors, gates) |
| `method` | string | `google` \| `apple` | Auth provider |
| `is_pro` | string | `"true"` | Whether the user has the Pro entitlement |
| `is_rewarded` | string | `"false"` | Whether an AI study generation was unlocked with a rewarded video |
| `surface` | string | `chapter_study` \| `day_study` \| `day_reading_complete` \| `chapter_listening` | Which locked surface offered a rewarded unlock |

## Auto-collected events

Firebase automatically logs `first_open`, `app_open`, `session_start`, `user_engagement`, `os_update` and `app_update` on Android, iOS and the Mac — do not log these manually.

### Purchase revenue

`in_app_purchase` is the exception: it is **not** automatically collected everywhere, and **the app never logs it itself**. GA4 does not de-duplicate a manually logged purchase against an automatically collected one, so exactly one producer per platform may report revenue.

| Platform | Producer | Covers renewals |
|---|---|---|
| Android | Google Play, automatically, via the [Google Play link](https://support.google.com/firebase/answer/6392038) (already enabled on this project) | yes |
| iOS | The RevenueCat → Firebase (GA4) integration, server-side, registered for the **iOS app only** | yes |
| Mac | Nobody — known gap | — |

Why iOS needs the server-side path: the Firebase SDK only auto-collects StoreKit 1 transactions and the RevenueCat SDK purchases through StoreKit 2, so nothing arrives on its own. A client-side event was considered and rejected — it can only ever see the first transaction of a subscription, never a renewal, and can never reverse a refund.

That integration is registered for the iOS app alone on purpose: registering Android too would double-count against the Play link, which is already working and needs no client cooperation.

It delivers through the GA4 Measurement Protocol and depends on the `$firebaseAppInstanceId` subscriber attribute, which the app pushes to RevenueCat whenever the billing identity changes (`SyncBillingUserIdUseCase` in `core/provider/billing`). **If that attribute is missing or stale, iOS revenue silently stops arriving** — it is the single point of failure of this design. Two consequences of the Measurement Protocol delivery: these events cannot be used with Firebase A/B Testing, and they will not show up in DebugView.

The Mac stays uncovered: it buys through the RevenueCat web checkout, and RevenueCat's integration excludes Web Billing/Stripe.

Neither path reverses a refund, so GA4 revenue runs high by whatever was refunded. Revenue truth lives in RevenueCat; GA4 revenue is for attribution and cohorts.

## screen_view strategy

Firebase's automatic screen tracking is useless in a Compose Multiplatform single-activity app — it reports `MainActivity` as the `screen_class` and never sets `screen_name` at all — so it is **disabled** on Android, iOS and the Mac (`google_analytics_automatic_screen_reporting_enabled=false` in the Android manifest, `FirebaseAutomaticScreenReportingEnabled=false` in the iOS and Mac `Info.plist`). `screen_view` is emitted manually instead, centrally, by observing the Navigation 3 back stacks:

- the **root** back stack in `core/navigation/.../RootAppNavDisplay.kt`, and
- the **per-tab** back stacks in `feature/main/.../navhost/BottomNavTabState.kt` (each bottom tab owns its own stack).

Whenever the top entry of the visible stack changes, log `screen_view` with the `screen_name` and `screen_class` mapped from the NavKey below. Route arguments become event parameters. Tab clicks are covered by this mechanism, so there is no separate tab-selection event.

The event and both parameters use GA4's reserved names on purpose: they are the only ones that populate the `unifiedScreenName` / `unifiedScreenClass` dimensions, which the built-in "Screens" report, path exploration and funnel exploration are built on. Any other naming leaves those dimensions `(not set)`. The `destination_*` vocabulary is kept in the code (`Destination`, `DestinationType`, `NavRouteToDestinationMapper`, `TrackDestination`); only the wire names follow GA4.

Every route (`core/model/.../route/*.kt`) implements the sealed `NavRoute : NavKey` interface. `NavRouteToDestinationMapper.map(route: NavRoute)` switches on it exhaustively — no `else` branch — so adding a new route that forgets to update the mapper is a compile error, not a silent gap. `TrackDestinationUseCase` receives the raw `NavKey` from the back stack (the Navigation 3 API is invariant on `NavKey`) and casts it to `NavRoute` at that single boundary before calling the mapper.

`screen_class` is:

- `screen` for a full NavDisplay entry.
- `dialog` for a route that renders as an `AlertDialog`/`Dialog`/`DatePickerDialog`.
- `bottom_sheet` for a route that renders as a `ModalBottomSheet`.
- `responsive` for a route that renders as a dialog on wide layouts and a bottom sheet on narrow ones, via the shared `ResponsiveDialogSheet` component (`ui/component/.../ResponsiveDialogSheet.kt`) — the actual shape depends on window width at render time, which the NavKey mapping can't see, so these get their own value instead of being forced into `dialog` or `bottom_sheet`.

### NavKey → screen_name / screen_class mapping

| NavKey (`core/model/.../route/`) | `screen_name` | `screen_class` | Route args → params |
|---|---|---|---|
| `MainNavRoute` | *(not logged — shell container; tabs log instead)* | — | — |
| `MainNavRouteDestination.Plans` | `plans` | `screen` | — |
| `MainNavRouteDestination.Books` | `books` | `screen` | — |
| `MainNavRouteDestination.Profile` | `profile` | `screen` | — |
| `AccountDetailsNavRoute` | `account_details` | `responsive` | — |
| `AnnotationsNavRoute` | `annotations` | `screen` | — |
| `AddNotesFreeWarningNavRoute` | `add_notes_free_warning` | `dialog` | `max_free_notes`, `type` (`day` \| `verse`) |
| `AppLanguageNavRoute` | `app_language` | `responsive` | — |
| `BibleVersionSelectorRoute` | `bible_version_selector` | `responsive` | — |
| `BookDetailsNavRoute` | `book_details` | `screen` | `book_id` |
| `CongratsNavRoute` | `congrats` | `bottom_sheet` | — |
| `ContactSupportNavRoute` | `contact_support` | `responsive` | — |
| `CropPhotoNavRoute` | `crop_profile_photo` | `screen` | — |
| `DayNavRoute` | `day` | `screen` | `plan_type`, `week_number`, `day_number` |
| `DayStudyNavRoute` | `day_study` | `screen` | `plan_type`, `week_number`, `day_number` |
| `DayReadingCompleteNavRoute` | `day_reading_complete` | `responsive` | `plan_type`, `week_number`, `day_number` |
| `ChapterStudyNavRoute` | `chapter_study` | `screen` | `book_id`, `chapter_number` |
| `ChatNavRoute` | `ai_chat` | `screen` | `source`, plus `plan_type`, `week_number`, `day_number` when opened from a reading, or `book_id`, `chapter_number` when opened from a chapter study |
| `DeleteAllProgressNavRoute` | `delete_all_progress` | `dialog` | — |
| `DeleteNotesRoute` | `delete_notes` | `dialog` | `plan_type`, `week_number`, `day_number` |
| `DeleteVersionNavRoute` | `delete_version` | `dialog` | `version_id` |
| `DonationNavRoute` | `donation` | `bottom_sheet` | — |
| `EditNameNavRoute` | `edit_profile_name` | `dialog` | — |
| `EditPhotoSourceNavRoute` | `edit_profile_photo_source` | `responsive` | — |
| `EditPlanStartDateNavRoute` | `edit_plan_start_date` | `dialog` | — |
| `EditProfileNavRoute` | `edit_profile` | `responsive` | — |
| `ExpandedPhotoNavRoute` | `profile_photo_expanded` | `dialog` | — |
| `InAppUpdateNavRoute` | `in_app_update` | `responsive` | — |
| `LoginNavRoute` | `login` | `bottom_sheet` | — |
| `LoginSyncNudgeNavRoute` | `login_sync_nudge` | `dialog` | — |
| `LoginWarningNavRoute` | `login_warning` | `dialog` | `reason` |
| `LogoutNavRoute` | `logout` | `dialog` | — |
| `MaterialYouBottomSheetNavRoute` | `material_you` | `dialog` | — |
| `NotificationPermissionNavRoute` | `notification_permission` | `dialog` | — |
| `PaywallNavRoute` | `paywall` | `screen` | `source` |
| `PendingBibleUpdatesNavRoute` | `pending_bible_updates` | `dialog` | — |
| `PixQrNavRoute` | `pix_qr` | `dialog` | — |
| `ReadNavRoute` | `read` | `screen` | `book_id`, `chapter_number` |
| `ReaderAppearanceNavRoute` | `reader_appearance` | `responsive` | — |
| `ChapterListeningPlayerNavRoute` | `chapter_listening_player` | `responsive` | — |
| `DeleteHighlightColorNavRoute` | `delete_highlight_color` | `dialog` | — |
| `VerseNoteNavRoute` | `verse_note` | `responsive` | — |
| `VerseSelectionNavRoute` | `verse_selection` | `responsive` | — |
| `ShareVerseNavRoute` | `share_verse` | `responsive` | — |
| `ShareVerseImageNavRoute` | `share_verse_image` | `responsive` | — |
| `ReleaseNotesNavRoute` | `release_notes` | `screen` | — |
| `RenameDeviceNavRoute` | `rename_device` | `dialog` | — |
| `StudySuggestionNavRoute` | `study_suggestion` | `responsive` | — |
| `StudyUnlockNavRoute` | `study_unlock` | `responsive` | `surface` (`chapter_study` \| `day_study` \| `day_reading_complete`) |
| `SubscriptionDetailsNavRoute` | `subscription_details` | `dialog` | — |
| `ThemeNavRoute` | `theme_selection` | `responsive` | — |

`InAppUpdateNavRoute` carries `version_name` and `source` args, but — like `LoginNavRoute` — they are not mapped onto `screen_view`; the richer funnel parameters live on the dedicated [update_prompt_shown](events/update_prompt_shown.md) event instead. The route is only reached on iOS: Android hands straight over to the Google Play in-app update flow, so it produces `update_prompt_shown` without a matching `screen_view`.

`MaterialYouBottomSheetNavRoute` is named after an earlier bottom-sheet implementation but currently renders as a centered `Dialog` (`feature/material_you/.../MaterialYouDialog.kt`) — classified by actual rendering, not by route name.

The authoritative NavKey registry is `core/model/.../route/Nav3SavedStateConfiguration.kt`; keep this table in sync when routes are added. Since `NavRouteToDestinationMapper` is an exhaustive `when` over the sealed `NavRoute`, forgetting to add a new route there fails the build immediately rather than silently missing a `screen_view`.

## User properties

| Property | Status | Source |
|---|---|---|
| `is_tester` | existing | auth user id vs Remote Config `tester_user_ids` allowlist |
| `is_pro` | proposed | `ObserveIsProUser` (RevenueCat entitlement) |
| `app_language` | proposed | `GetAppLanguageFlow` |
| `app_theme` | proposed | `GetThemeOptionFlow` |
| `selected_plan_type` | proposed | active reading plan preference |

Setting `user_id` to the Supabase user id would allow cross-referencing with RevenueCat, but is an **open question pending an LGPD/consent review** — not decided here.

## Tiers

- **P1** — business funnels: reading progress, monetization, auth, settings that shape retention. Implement first.
- **P2** — UI micro-interactions: filters, sorting, expand/collapse, shortcuts. Implement in a later phase.

## Event index

### Destination tracking

| Event | Tier | Domain |
|---|---|---|
| [screen_view](events/screen_view.md) | P1 | Navigation |

### Reading

| Event | Tier | Domain |
|---|---|---|
| [chapter_read_toggled](events/chapter_read_toggled.md) | P1 | Reading |
| [day_read_toggled](events/day_read_toggled.md) | P1 | Reading |
| [book_read_toggled](events/book_read_toggled.md) | P1 | Reading |
| [book_unmark_all_confirmation_shown](events/book_unmark_all_confirmation_shown.md) | P2 | Reading |
| [book_unmark_all_confirmation_dismissed](events/book_unmark_all_confirmation_dismissed.md) | P2 | Reading |
| [book_completed](events/book_completed.md) | P1 | Reading |
| [week_completed](events/week_completed.md) | P1 | Reading |
| [plan_completed](events/plan_completed.md) | P1 | Reading |
| [bible_progress_milestone](events/bible_progress_milestone.md) | P2 | Reading |
| [reading_streak_milestone](events/reading_streak_milestone.md) | P2 | Reading |
| [in_app_review_requested](events/in_app_review_requested.md) | P2 | Reading |
| [book_favorite_toggled](events/book_favorite_toggled.md) | P1 | Reading |
| [plan_selected](events/plan_selected.md) | P1 | Reading |
| [plan_start_date_changed](events/plan_start_date_changed.md) | P1 | Reading |
| [read_date_edited](events/read_date_edited.md) | P2 | Reading |
| [progress_reset_confirmed](events/progress_reset_confirmed.md) | P1 | Reading |
| [progress_reset_cancelled](events/progress_reset_cancelled.md) | P2 | Reading |
| [reading_suggestion_clicked](events/reading_suggestion_clicked.md) | P2 | Reading |
| [day_card_clicked](events/day_card_clicked.md) | P2 | Reading |
| [read_back_clicked](events/read_back_clicked.md) | P2 | Reading |
| [book_clicked](events/book_clicked.md) | P2 | Reading |
| [book_details_back_clicked](events/book_details_back_clicked.md) | P2 | Reading |
| [chapter_clicked](events/chapter_clicked.md) | P2 | Reading |
| [day_back_clicked](events/day_back_clicked.md) | P2 | Reading |
| [read_retry_clicked](events/read_retry_clicked.md) | P2 | Reading |
| [day_edit_date_clicked](events/day_edit_date_clicked.md) | P2 | Reading |
| [day_time_picker_shown](events/day_time_picker_shown.md) | P2 | Reading |
| [day_date_picker_dismissed](events/day_date_picker_dismissed.md) | P2 | Reading |
| [day_date_selected](events/day_date_selected.md) | P2 | Reading |

### Verse annotations

| Event | Tier | Domain |
|---|---|---|
| [verse_selection_toggled](events/verse_selection_toggled.md) | P2 | Verse annotations |
| [verse_selection_cleared](events/verse_selection_cleared.md) | P2 | Verse annotations |
| [verse_highlight_applied](events/verse_highlight_applied.md) | P1 | Verse annotations |
| [verse_highlight_removed](events/verse_highlight_removed.md) | P1 | Verse annotations |
| [highlight_color_picker_opened](events/highlight_color_picker_opened.md) | P2 | Verse annotations |
| [highlight_color_picker_dismissed](events/highlight_color_picker_dismissed.md) | P2 | Verse annotations |
| [highlight_custom_color_locked_clicked](events/highlight_custom_color_locked_clicked.md) | P2 | Verse annotations |
| [highlight_custom_color_created](events/highlight_custom_color_created.md) | P1 | Verse annotations |
| [highlight_custom_color_delete_opened](events/highlight_custom_color_delete_opened.md) | P2 | Verse annotations |
| [highlight_custom_color_deleted](events/highlight_custom_color_deleted.md) | P1 | Verse annotations |
| [highlight_custom_color_delete_cancelled](events/highlight_custom_color_delete_cancelled.md) | P2 | Verse annotations |
| [verse_saved_toggled](events/verse_saved_toggled.md) | P1 | Verse annotations |
| [verse_note_opened](events/verse_note_opened.md) | P1 | Verse annotations |
| [verse_notes_limit_reached](events/verse_notes_limit_reached.md) | P1 | Verse annotations |
| [verse_note_saved](events/verse_note_saved.md) | P1 | Verse annotations |
| [verse_note_dismissed](events/verse_note_dismissed.md) | P2 | Verse annotations |
| [verse_note_delete_opened](events/verse_note_delete_opened.md) | P2 | Verse annotations |
| [verse_note_deleted](events/verse_note_deleted.md) | P1 | Verse annotations |
| [verse_note_delete_cancelled](events/verse_note_delete_cancelled.md) | P2 | Verse annotations |
| [verse_note_icon_clicked](events/verse_note_icon_clicked.md) | P1 | Verse annotations |
| [verses_copied](events/verses_copied.md) | P1 | Verse annotations |
| [verse_share_opened](events/verse_share_opened.md) | P1 | Verse annotations |
| [verse_shared](events/verse_shared.md) | P1 | Verse annotations |
| [verse_share_image_opened](events/verse_share_image_opened.md) | P2 | Verse annotations |
| [verse_share_style_changed](events/verse_share_style_changed.md) | P2 | Verse annotations |
| [verse_share_dismissed](events/verse_share_dismissed.md) | P2 | Verse annotations |
| [verse_share_image_downloaded](events/verse_share_image_downloaded.md) | P1 | Verse annotations |
| [verse_share_streak_toggled](events/verse_share_streak_toggled.md) | P2 | Verse annotations |
| [verse_share_watermark_toggled](events/verse_share_watermark_toggled.md) | P2 | Verse annotations |
| [verse_share_color_picker_toggled](events/verse_share_color_picker_toggled.md) | P2 | Verse annotations |
| [verse_share_photo_picker_opened](events/verse_share_photo_picker_opened.md) | P2 | Verse annotations |
| [verse_share_pro_option_locked_clicked](events/verse_share_pro_option_locked_clicked.md) | P2 | Verse annotations |
| [annotations_back_clicked](events/annotations_back_clicked.md) | P2 | Verse annotations |
| [annotations_search_opened](events/annotations_search_opened.md) | P2 | Verse annotations |
| [annotations_search_cleared](events/annotations_search_cleared.md) | P2 | Verse annotations |
| [annotations_search_closed](events/annotations_search_closed.md) | P2 | Verse annotations |
| [annotations_type_filter_changed](events/annotations_type_filter_changed.md) | P2 | Verse annotations |
| [annotations_color_filter_toggled](events/annotations_color_filter_toggled.md) | P2 | Verse annotations |
| [annotations_book_filter_opened](events/annotations_book_filter_opened.md) | P2 | Verse annotations |
| [annotations_book_filter_changed](events/annotations_book_filter_changed.md) | P2 | Verse annotations |
| [annotations_period_filter_opened](events/annotations_period_filter_opened.md) | P2 | Verse annotations |
| [annotations_period_filter_changed](events/annotations_period_filter_changed.md) | P2 | Verse annotations |
| [annotations_filter_menu_dismissed](events/annotations_filter_menu_dismissed.md) | P2 | Verse annotations |
| [annotations_custom_range_opened](events/annotations_custom_range_opened.md) | P2 | Verse annotations |
| [annotations_custom_range_dismissed](events/annotations_custom_range_dismissed.md) | P2 | Verse annotations |
| [annotations_filters_cleared](events/annotations_filters_cleared.md) | P2 | Verse annotations |
| [annotations_other_version_used](events/annotations_other_version_used.md) | P1 | Verse annotations |
| [annotation_chapter_opened](events/annotation_chapter_opened.md) | P1 | Verse annotations |
| [annotation_menu_opened](events/annotation_menu_opened.md) | P2 | Verse annotations |
| [annotation_menu_dismissed](events/annotation_menu_dismissed.md) | P2 | Verse annotations |
| [annotation_note_opened](events/annotation_note_opened.md) | P1 | Verse annotations |
| [annotation_share_opened](events/annotation_share_opened.md) | P1 | Verse annotations |
| [annotation_removal_opened](events/annotation_removal_opened.md) | P2 | Verse annotations |
| [annotation_removal_confirmed](events/annotation_removal_confirmed.md) | P1 | Verse annotations |
| [annotation_removal_cancelled](events/annotation_removal_cancelled.md) | P2 | Verse annotations |

### Reader

| Event | Tier | Domain |
|---|---|---|
| [reader_appearance_opened](events/reader_appearance_opened.md) | P2 | Reader |
| [reader_appearance_dismissed](events/reader_appearance_dismissed.md) | P2 | Reader |
| [reader_font_size_changed](events/reader_font_size_changed.md) | P2 | Reader |
| [reader_font_changed](events/reader_font_changed.md) | P2 | Reader |
| [reader_font_menu_toggled](events/reader_font_menu_toggled.md) | P2 | Reader |
| [reader_focus_aid_changed](events/reader_focus_aid_changed.md) | P2 | Reader |
| [reader_ruler_height_changed](events/reader_ruler_height_changed.md) | P2 | Reader |
| [reader_vertical_reading_toggled](events/reader_vertical_reading_toggled.md) | P2 | Reader |
| [reader_note_icon_toggled](events/reader_note_icon_toggled.md) | P2 | Reader |
| [reader_side_panel_selected](events/reader_side_panel_selected.md) | P2 | Reader |
| [reader_more_options_opened](events/reader_more_options_opened.md) | P2 | Reader |
| [reader_more_option_selected](events/reader_more_option_selected.md) | P2 | Reader |

### Listening

| Event | Tier | Domain |
|---|---|---|
| [chapter_listening_started](events/chapter_listening_started.md) | P1 | Listening |
| [chapter_listening_completed](events/chapter_listening_completed.md) | P1 | Listening |
| [chapter_listening_audio_unavailable](events/chapter_listening_audio_unavailable.md) | P2 | Listening |
| [chapter_listening_interrupted](events/chapter_listening_interrupted.md) | P2 | Listening |
| [chapter_listening_sleep_timer_ended](events/chapter_listening_sleep_timer_ended.md) | P2 | Listening |
| [chapter_listening_locked](events/chapter_listening_locked.md) | P1 | Listening |
| [chapter_listening_free_unlocked](events/chapter_listening_free_unlocked.md) | P1 | Listening |
| [chapter_listening_entry_clicked](events/chapter_listening_entry_clicked.md) | P1 | Listening |
| [chapter_listening_player_opened](events/chapter_listening_player_opened.md) | P2 | Listening |
| [chapter_listening_player_closed](events/chapter_listening_player_closed.md) | P2 | Listening |
| [chapter_listening_control_clicked](events/chapter_listening_control_clicked.md) | P2 | Listening |
| [chapter_listening_stopped](events/chapter_listening_stopped.md) | P2 | Listening |
| [chapter_listening_sign_in_clicked](events/chapter_listening_sign_in_clicked.md) | P2 | Listening |
| [chapter_listening_speed_changed](events/chapter_listening_speed_changed.md) | P2 | Listening |
| [chapter_listening_sleep_timer_set](events/chapter_listening_sleep_timer_set.md) | P2 | Listening |
| [chapter_listening_auto_next_toggled](events/chapter_listening_auto_next_toggled.md) | P2 | Listening |
| [chapter_listening_word_highlight_toggled](events/chapter_listening_word_highlight_toggled.md) | P2 | Listening |
| [chapter_listening_unlock_clicked](events/chapter_listening_unlock_clicked.md) | P1 | Listening |
| [chapter_listening_finish_offer_dismissed](events/chapter_listening_finish_offer_dismissed.md) | P2 | Listening |
| [chapter_listening_back_to_verse_clicked](events/chapter_listening_back_to_verse_clicked.md) | P2 | Listening |

### Notes

| Event | Tier | Domain |
|---|---|---|
| [note_saved](events/note_saved.md) | P1 | Notes |
| [note_deleted](events/note_deleted.md) | P1 | Notes |
| [note_delete_cancelled](events/note_delete_cancelled.md) | P2 | Notes |
| [notes_limit_reached](events/notes_limit_reached.md) | P1 | Notes |
| [add_notes_free_warning_dismissed](events/add_notes_free_warning_dismissed.md) | P2 | Notes |
| [notes_limit_subscribe_clicked](events/notes_limit_subscribe_clicked.md) | P1 | Notes |
| [notes_clear_clicked](events/notes_clear_clicked.md) | P2 | Notes |

### Day Study (AI)

| Event | Tier | Domain |
|---|---|---|
| [day_study_card_clicked](events/day_study_card_clicked.md) | P1 | DayStudy |
| [day_study_generation_started](events/day_study_generation_started.md) | P1 | DayStudy |
| [day_study_generation_completed](events/day_study_generation_completed.md) | P1 | DayStudy |
| [day_study_generation_failed](events/day_study_generation_failed.md) | P1 | DayStudy |
| [day_study_opened](events/day_study_opened.md) | P2 | DayStudy |
| [day_study_login_required_clicked](events/day_study_login_required_clicked.md) | P2 | DayStudy |
| [day_study_retry_clicked](events/day_study_retry_clicked.md) | P2 | DayStudy |
| [day_study_load](events/day_study_load.md) | P1 | DayStudy |
| [day_study_generation_time](events/day_study_generation_time.md) | P1 | DayStudy |
| [day_study_bg_card_opened](events/day_study_bg_card_opened.md) | P2 | DayStudy |
| [day_study_bg_card_dismissed](events/day_study_bg_card_dismissed.md) | P2 | DayStudy |

### Chapter Study (AI)

| Event | Tier | Domain |
|---|---|---|
| [chapter_study_entry_clicked](events/chapter_study_entry_clicked.md) | P1 | ChapterStudy |
| [chapter_study_generation_started](events/chapter_study_generation_started.md) | P1 | ChapterStudy |
| [chapter_study_generation_completed](events/chapter_study_generation_completed.md) | P1 | ChapterStudy |
| [chapter_study_generation_failed](events/chapter_study_generation_failed.md) | P1 | ChapterStudy |
| [chapter_study_opened](events/chapter_study_opened.md) | P2 | ChapterStudy |
| [chapter_study_retry_clicked](events/chapter_study_retry_clicked.md) | P2 | ChapterStudy |
| [chapter_study_outline_clicked](events/chapter_study_outline_clicked.md) | P2 | ChapterStudy |
| [chapter_study_key_verse_share_clicked](events/chapter_study_key_verse_share_clicked.md) | P2 | ChapterStudy |
| [chapter_study_cross_reference_clicked](events/chapter_study_cross_reference_clicked.md) | P2 | ChapterStudy |

### Day Reading Complete

| Event | Tier | Domain |
|---|---|---|
| [day_reading_complete_shown](events/day_reading_complete_shown.md) | P1 | DayReadingComplete |
| [day_reading_complete_cta_clicked](events/day_reading_complete_cta_clicked.md) | P1 | DayReadingComplete |
| [day_reading_complete_dismissed](events/day_reading_complete_dismissed.md) | P2 | DayReadingComplete |
| [day_reading_complete_banner_shown](events/day_reading_complete_banner_shown.md) | P1 | DayReadingComplete |
| [day_reading_complete_banner_cta_clicked](events/day_reading_complete_banner_cta_clicked.md) | P1 | DayReadingComplete |
| [day_reading_complete_banner_dismissed](events/day_reading_complete_banner_dismissed.md) | P2 | DayReadingComplete |

### AI Chat

| Event | Tier | Domain |
|---|---|---|
| [ai_chat_message_sent](events/ai_chat_message_sent.md) | P0 | AiChat |
| [ai_chat_entry_clicked](events/ai_chat_entry_clicked.md) | P1 | AiChat |
| [ai_chat_answer_failed](events/ai_chat_answer_failed.md) | P1 | AiChat |
| [ai_chat_subscribe_clicked](events/ai_chat_subscribe_clicked.md) | P1 | AiChat |
| [ai_chat_suggestion_clicked](events/ai_chat_suggestion_clicked.md) | P2 | AiChat |
| [ai_chat_retry_clicked](events/ai_chat_retry_clicked.md) | P2 | AiChat |
| [ai_chat_history_opened](events/ai_chat_history_opened.md) | P2 | AiChat |
| [ai_chat_new_conversation_clicked](events/ai_chat_new_conversation_clicked.md) | P2 | AiChat |
| [ai_chat_conversation_selected](events/ai_chat_conversation_selected.md) | P2 | AiChat |
| [ai_chat_conversation_deleted](events/ai_chat_conversation_deleted.md) | P2 | AiChat |
| [ai_chat_conversation_renamed](events/ai_chat_conversation_renamed.md) | P3 | AiChat |

### Bible versions

| Event | Tier | Domain |
|---|---|---|
| [bible_version_selected](events/bible_version_selected.md) | P1 | BibleVersions |
| [bible_version_download_started](events/bible_version_download_started.md) | P1 | BibleVersions |
| [bible_version_download_completed](events/bible_version_download_completed.md) | P1 | BibleVersions |
| [bible_version_download_failed](events/bible_version_download_failed.md) | P1 | BibleVersions |
| [bible_version_download_paused](events/bible_version_download_paused.md) | P2 | BibleVersions |
| [bible_version_deleted](events/bible_version_deleted.md) | P2 | BibleVersions |
| [bible_version_delete_cancelled](events/bible_version_delete_cancelled.md) | P2 | BibleVersions |
| [bible_version_manage_clicked](events/bible_version_manage_clicked.md) | P2 | BibleVersions |
| [bible_version_delete_clicked](events/bible_version_delete_clicked.md) | P2 | BibleVersions |
| [bible_version_manager_dismissed](events/bible_version_manager_dismissed.md) | P2 | BibleVersions |
| [bible_version_download_retry_clicked](events/bible_version_download_retry_clicked.md) | P2 | BibleVersions |
| [bible_version_update_clicked](events/bible_version_update_clicked.md) | P1 | BibleVersions |
| [bible_update_prompt_update_clicked](events/bible_update_prompt_update_clicked.md) | P1 | BibleVersions |
| [bible_update_prompt_dismissed](events/bible_update_prompt_dismissed.md) | P2 | BibleVersions |
| [bible_update_prompt_version_toggled](events/bible_update_prompt_version_toggled.md) | P2 | BibleVersions |

### Monetization

| Event | Tier | Domain |
|---|---|---|
| [paywall_viewed](events/paywall_viewed.md) | P1 | Monetization |
| [paywall_teaser_subscribe_clicked](events/paywall_teaser_subscribe_clicked.md) | P1 | Monetization |
| [paywall_teaser_dismissed](events/paywall_teaser_dismissed.md) | P2 | Monetization |
| [unlock_sheet_viewed](events/unlock_sheet_viewed.md) | P1 | Monetization |
| [unlock_subscribe_clicked](events/unlock_subscribe_clicked.md) | P1 | Monetization |
| [unlock_without_video_clicked](events/unlock_without_video_clicked.md) | P1 | Monetization |
| [rewarded_ad_started](events/rewarded_ad_started.md) | P1 | Monetization |
| [rewarded_ad_earned](events/rewarded_ad_earned.md) | P1 | Monetization |
| [rewarded_ad_dismissed](events/rewarded_ad_dismissed.md) | P2 | Monetization |
| [rewarded_ad_failed](events/rewarded_ad_failed.md) | P1 | Monetization |
| [paywall_plan_selected](events/paywall_plan_selected.md) | P1 | Monetization |
| [purchase_started](events/purchase_started.md) | P1 | Monetization |
| [purchase_completed](events/purchase_completed.md) | P1 | Monetization |
| [purchase_failed](events/purchase_failed.md) | P1 | Monetization |
| [restore_completed](events/restore_completed.md) | P1 | Monetization |
| [restore_failed](events/restore_failed.md) | P1 | Monetization |
| [paywall_dismissed](events/paywall_dismissed.md) | P2 | Monetization |
| [paywall_retry_clicked](events/paywall_retry_clicked.md) | P2 | Monetization |
| [paywall_legal_link_clicked](events/paywall_legal_link_clicked.md) | P2 | Monetization |
| [donation_method_copied](events/donation_method_copied.md) | P1 | Monetization |
| [github_sponsors_opened](events/github_sponsors_opened.md) | P1 | Monetization |
| [donation_section_toggled](events/donation_section_toggled.md) | P2 | Monetization |
| [pix_qr_shared](events/pix_qr_shared.md) | P1 | Monetization |
| [congrats_dismissed](events/congrats_dismissed.md) | P2 | Monetization |
| [congrats_explore_clicked](events/congrats_explore_clicked.md) | P2 | Monetization |
| [donation_dismissed](events/donation_dismissed.md) | P2 | Monetization |
| [pix_qr_opened](events/pix_qr_opened.md) | P2 | Monetization |
| [pix_qr_dismissed](events/pix_qr_dismissed.md) | P2 | Monetization |
| [subscription_details_dismissed](events/subscription_details_dismissed.md) | P2 | Monetization |
| [subscription_manage_clicked](events/subscription_manage_clicked.md) | P1 | Monetization |

### Auth & sync

| Event | Tier | Domain |
|---|---|---|
| [login](events/login.md) | P1 | Auth |
| [sign_up](events/sign_up.md) | P1 | Auth |
| [login_started](events/login_started.md) | P1 | Auth |
| [login_failed](events/login_failed.md) | P1 | Auth |
| [login_cancelled](events/login_cancelled.md) | P2 | Auth |
| [google_account_add_confirmed](events/google_account_add_confirmed.md) | P2 | Auth |
| [google_account_add_declined](events/google_account_add_declined.md) | P2 | Auth |
| [login_sheet_dismissed](events/login_sheet_dismissed.md) | P2 | Auth |
| [logout_confirmed](events/logout_confirmed.md) | P1 | Auth |
| [logout_cancelled](events/logout_cancelled.md) | P2 | Auth |
| [logout_failed](events/logout_failed.md) | P1 | Auth |
| [account_delete_confirmed](events/account_delete_confirmed.md) | P1 | Auth |
| [account_delete_cancelled](events/account_delete_cancelled.md) | P2 | Auth |
| [account_delete_failed](events/account_delete_failed.md) | P1 | Auth |
| [login_nudge_shown](events/login_nudge_shown.md) | P1 | Auth |
| [login_nudge_accepted](events/login_nudge_accepted.md) | P1 | Auth |
| [login_nudge_snoozed](events/login_nudge_snoozed.md) | P2 | Auth |
| [login_nudge_disabled](events/login_nudge_disabled.md) | P1 | Auth |
| [login_nudge_dont_show_again_toggled](events/login_nudge_dont_show_again_toggled.md) | P2 | Auth |
| [login_warning_shown](events/login_warning_shown.md) | P1 | Auth |
| [login_warning_accepted](events/login_warning_accepted.md) | P1 | Auth |
| [login_warning_dismissed](events/login_warning_dismissed.md) | P2 | Auth |
| [sync_completed](events/sync_completed.md) | P2 | Auth |
| [sync_failed](events/sync_failed.md) | P2 | Auth |
| [session_lost](events/session_lost.md) | P1 | Auth |
| [current_device_revoked](events/current_device_revoked.md) | P1 | Auth |
| [rename_device_clicked](events/rename_device_clicked.md) | P2 | Auth |
| [device_signed_out](events/device_signed_out.md) | P1 | Auth |
| [connected_devices_toggled](events/connected_devices_toggled.md) | P2 | Account |
| [account_details_dismissed](events/account_details_dismissed.md) | P2 | Account |
| [device_renamed](events/device_renamed.md) | P2 | Account |
| [device_rename_cancelled](events/device_rename_cancelled.md) | P3 | Account |

### Settings & shell

| Event | Tier | Domain |
|---|---|---|
| [profile_option_clicked](events/profile_option_clicked.md) | P1 | Settings |
| [edit_profile_clicked](events/edit_profile_clicked.md) | P2 | Settings |
| [profile_avatar_clicked](events/profile_avatar_clicked.md) | P2 | Settings |
| [edit_profile_name_clicked](events/edit_profile_name_clicked.md) | P2 | Settings |
| [edit_profile_photo_clicked](events/edit_profile_photo_clicked.md) | P2 | Settings |
| [edit_profile_dismissed](events/edit_profile_dismissed.md) | P2 | Settings |
| [profile_name_updated](events/profile_name_updated.md) | P1 | Settings |
| [profile_name_edit_cancelled](events/profile_name_edit_cancelled.md) | P2 | Settings |
| [profile_photo_source_selected](events/profile_photo_source_selected.md) | P1 | Settings |
| [profile_photo_removed](events/profile_photo_removed.md) | P2 | Settings |
| [profile_photo_updated](events/profile_photo_updated.md) | P1 | Settings |
| [profile_photo_crop_cancelled](events/profile_photo_crop_cancelled.md) | P2 | Settings |
| [profile_photo_crop_transformed](events/profile_photo_crop_transformed.md) | P2 | Settings |
| [theme_changed](events/theme_changed.md) | P1 | Settings |
| [contrast_changed](events/contrast_changed.md) | P2 | Settings |
| [dynamic_colors_toggled](events/dynamic_colors_toggled.md) | P2 | Settings |
| [setting_sync_toggled](events/setting_sync_toggled.md) | P2 | Settings |
| [language_changed](events/language_changed.md) | P1 | Settings |
| [notification_permission_result](events/notification_permission_result.md) | P1 | Settings |
| [notification_permission_prompted](events/notification_permission_prompted.md) | P2 | Settings |
| [notification_permission_declined](events/notification_permission_declined.md) | P2 | Settings |
| [notification_opened](events/notification_opened.md) | P2 | Settings |
| [release_notes_tab_selected](events/release_notes_tab_selected.md) | P2 | Settings |
| [github_release_opened](events/github_release_opened.md) | P2 | Settings |
| [contact_support_email_opened](events/contact_support_email_opened.md) | P1 | Settings |
| [contact_support_email_copied](events/contact_support_email_copied.md) | P2 | Settings |
| [contact_support_dismissed](events/contact_support_dismissed.md) | P2 | Settings |
| [release_notes_back_clicked](events/release_notes_back_clicked.md) | P2 | Settings |
| [theme_selection_dismissed](events/theme_selection_dismissed.md) | P2 | Settings |
| [material_you_info_clicked](events/material_you_info_clicked.md) | P2 | Settings |
| [material_you_info_dismissed](events/material_you_info_dismissed.md) | P2 | Settings |
| [material_you_got_it_clicked](events/material_you_got_it_clicked.md) | P2 | Settings |
| [sync_toggle_blocked_clicked](events/sync_toggle_blocked_clicked.md) | P2 | Settings |
| [app_language_dismissed](events/app_language_dismissed.md) | P2 | Settings |
| [edit_plan_start_date_dismissed](events/edit_plan_start_date_dismissed.md) | P2 | Settings |
| [study_suggestion_toggled](events/study_suggestion_toggled.md) | P1 | Settings |
| [study_suggestion_mode_changed](events/study_suggestion_mode_changed.md) | P2 | Settings |
| [study_suggestion_mode_blocked_clicked](events/study_suggestion_mode_blocked_clicked.md) | P2 | Settings |
| [study_suggestion_dismissed](events/study_suggestion_dismissed.md) | P2 | Settings |
| [pro_card_clicked](events/pro_card_clicked.md) | P2 | Settings |
| [account_card_clicked](events/account_card_clicked.md) | P2 | Settings |
| [login_row_clicked](events/login_row_clicked.md) | P2 | Settings |
| [logout_clicked](events/logout_clicked.md) | P2 | Settings |
| [bottom_tab_clicked](events/bottom_tab_clicked.md) | P2 | Settings |

### App updates

| Event | Tier | Domain |
|---|---|---|
| [update_prompt_shown](events/update_prompt_shown.md) | P1 | Updates |
| [update_accepted](events/update_accepted.md) | P1 | Updates |
| [update_dismissed](events/update_dismissed.md) | P2 | Updates |
| [update_download_failed](events/update_download_failed.md) | P2 | Updates |
| [update_install_started](events/update_install_started.md) | P2 | Updates |

### Books browsing UI

| Event | Tier | Domain |
|---|---|---|
| [books_search_used](events/books_search_used.md) | P2 | Books |
| [books_filter_toggled](events/books_filter_toggled.md) | P2 | Books |
| [books_sort_changed](events/books_sort_changed.md) | P2 | Books |
| [books_layout_changed](events/books_layout_changed.md) | P2 | Books |
| [books_filter_menu_opened](events/books_filter_menu_opened.md) | P2 | Books |
| [books_filter_menu_dismissed](events/books_filter_menu_dismissed.md) | P2 | Books |
| [books_sort_menu_opened](events/books_sort_menu_opened.md) | P2 | Books |
| [books_sort_menu_dismissed](events/books_sort_menu_dismissed.md) | P2 | Books |
| [books_testament_menu_opened](events/books_testament_menu_opened.md) | P2 | Books |
| [books_testament_menu_dismissed](events/books_testament_menu_dismissed.md) | P2 | Books |
| [books_search_cleared](events/books_search_cleared.md) | P2 | Books |
| [testament_switched](events/testament_switched.md) | P2 | Books |
| [synopsis_toggled](events/synopsis_toggled.md) | P2 | Books |
| [plan_week_toggled](events/plan_week_toggled.md) | P2 | Books |
| [plan_group_toggled](events/plan_group_toggled.md) | P2 | Books |
| [plan_shortcut_used](events/plan_shortcut_used.md) | P2 | Books |
| [plan_resume_reading_clicked](events/plan_resume_reading_clicked.md) | P2 | Books |
| [plan_overflow_option_clicked](events/plan_overflow_option_clicked.md) | P2 | Books |
| [plan_edit_clicked](events/plan_edit_clicked.md) | P2 | Books |
| [plan_overflow_clicked](events/plan_overflow_clicked.md) | P2 | Books |
| [plan_overflow_dismissed](events/plan_overflow_dismissed.md) | P2 | Books |
| [plan_order_menu_clicked](events/plan_order_menu_clicked.md) | P2 | Books |
| [plan_order_menu_dismissed](events/plan_order_menu_dismissed.md) | P2 | Books |

## Explicitly not tracked

These interactions were reviewed and deliberately left out — not user actions at all, so there is
no click to attribute (see "Every click gets its own event" above for what *is* tracked, including
menu open/close, retries, and picker steps, which all have dedicated events despite also being
low-signal-sounding names):

- Scroll bookkeeping (`OnScrollStateChange`, `OnActiveRowVisibilityChange`, etc.) — continuous
  signals fired during a gesture, not a discrete action.
- Animation/scroll-completion callbacks (`OnScrollToWeekCompleted`, `OnScrollToTopCompleted`,
  `OnFlashCompleted`) — fired when a programmatic animation finishes, not user-initiated.
- Decode failure reports from the UI (`ShareVerseUiEvent.OnPhotoDecodeFailed`,
  `CropPhotoUiEvent.OnPhotoDecodeFailed`) — the screen telling its ViewModel that a picked photo's pixels didn't
  decode, so it can fall back; not a user action.
- A UI reporting that it has nothing to draw (`SubscriptionDetailsUiEvent.OnNothingToShow`, sent by the iOS
  sheet and the Android dialog when there is no active subscription so they close) — not a user action.
- A screen reporting its layout (`ReadListeningUiEvent.OnSidePanelAvailabilityChange`, sent when a panel starts or
  stops sitting beside the reader, so listening turns that panel instead of opening the player sheet) — not a user
  action.
- VM lifecycle hooks not triggered by the user (`DayStudyUiEvent.OnStart`) and incoming
  messages/snackbar bridges (`DayUiEvent.OnDayStudyMessage`).
- Navigation bridges that relay a child ViewModel's action rather than a tap
  (`DayUiEvent.OnDayStudySubscribeClick`) — the tap itself is already logged by the child that
  raised the action, as [day_study_card_clicked](events/day_study_card_clicked.md) with
  `card_mode=locked`.

## Adding a new event

Prefer running the `add-analytics-event` skill, which walks these steps:

1. Decide whether the action needs an event at all. Every click gets its own event — even one that only opens a screen/dialog/sheet, since `screen_view` measures screen-view rate, not click-through rate. Only genuine UI plumbing (see "Explicitly not tracked" above) is exempt, classified as `NotTracked`. A business action — including navigation — should never end up `NotTracked`.
2. Add the event name as a `const val` in `AnalyticsEventNames.kt` and any new parameter keys in `AnalyticsParams.kt`.
3. Classify the `UiEvent` case: `Track.Automatic(name, params)` for static params (auto-emitted), or `Track.Manual(names)` (keep the `trackEvent(...)` call in the branch) for params only known post-domain / from `UiState`.
4. Create `events/<event_name>.md` following the template used by the existing files (Tier/Domain header, When it fires, Trigger source, Parameters, Notes).
5. Add the event to the index table above, in its domain section.
6. Run `:core:provider:analytics:jvmTest` — `AnalyticsCatalogTest` fails if a `Track.Manual` name isn't actually wired to a `trackEvent` call, if any declared name is missing its catalog entry, or if step 5 was skipped and the catalog no longer matches the index.
