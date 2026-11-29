# edit_profile_dismissed

**Tier:** P2 | **Domain:** Settings

Captures the user closing the edit profile sheet without picking the name or the photo. With
[edit_profile_name_clicked](edit_profile_name_clicked.md) and [edit_profile_photo_clicked](edit_profile_photo_clicked.md)
it shows how often opening the sheet ends without a change.

## When it fires

User closes the edit profile sheet (its close or Done button, a tap outside it, system back, a swipe down on the iOS
sheet, or Escape on the web). Once per sheet: a second close the same sheet reports is ignored. Not when the sheet gives
way to the name dialog or the photo sheet.

Fires on every UI: the Compose sheet, Android's native sheet, the SwiftUI sheet and the React web app's dialog
(`EditProfilePresenter.handleDismiss`) all send `EditProfileUiEvent.OnClose`.

## Trigger source

`feature/edit_profile/src/commonMain/kotlin/com/quare/bibleplanner/feature/editprofile/presentation/viewmodel/EditProfileViewModel.kt` — `EditProfileUiEvent.OnClose`

## Parameters

None.

## Notes

- Destination impression for the sheet itself is covered by [screen_view](screen_view.md) (`edit_profile`, `responsive`).
- Related: [edit_profile_clicked](edit_profile_clicked.md), which opens the sheet.
