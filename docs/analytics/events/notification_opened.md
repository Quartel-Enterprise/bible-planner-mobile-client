# notification_opened

**Tier:** P2 | **Domain:** Settings

Captures the user tapping a local notification and being routed back into the app. Measures whether notifications actually re-engage users, justifying (or not) adding more notification types.

## When it fires

User taps a notification and the app routes the tap to a destination — today always the Bible-version manager after a version download completes or fails.

## Trigger source

Platform tap-routing glue, not a ViewModel:

- Android: `shared/src/androidMain/kotlin/com/quare/bibleplanner/MainActivity.kt` — `handleNotificationIntent` (checks the `EXTRA_NAVIGATE_TO_BIBLE_VERSIONS` extra, sends `BibleVersionSelectorRoute` on the `Navigator`)
- iOS and macOS: `iosApp/iosApp/NotificationDelegate.swift` (shared by the iOS and macOS apps) — `didReceive` → `NotificationTapRouter.routeToBibleVersions()` (`shared/src/appleMain/kotlin/com/quare/bibleplanner/notification/NotificationTapRouter.kt`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `type` | string | `version_download_complete` | Notification type: `version_download_complete`, or `version_download_error` for a failed download's notification on iOS and macOS (Android logs every tap as `version_download_complete`) |

## Notes

- On Android the type comes from a boolean intent extra, so every tap is `version_download_complete`. On iOS and macOS `NotificationTapRouter` reads it from the tapped notification's identifier (`<versionId>_error` is `version_download_error`); a Live Activity tap, which has none, is `version_download_complete`.
- Handles both cold start (`onCreate`) and warm resume (`onNewIntent`) on Android.
- Related: [notification_permission_result](notification_permission_result.md), [bible_version_download_completed](bible_version_download_completed.md).
