# profile_name_edit_cancelled

**Tier:** P2 | **Domain:** Settings

Captures the user closing the name dialog without saving. With [profile_name_updated](profile_name_updated.md) it shows
how often opening the name dialog ends in a change.

## When it fires

User taps "Cancel" in the name dialog, or dismisses it (a tap outside it, or system back).

## Trigger source

`feature/edit_profile/src/commonMain/kotlin/com/quare/bibleplanner/feature/editprofile/presentation/viewmodel/EditNameViewModel.kt` — `EditNameUiEvent.OnCancel`

## Parameters

None.

## Notes

- Related: [edit_profile_name_clicked](edit_profile_name_clicked.md), [profile_name_updated](profile_name_updated.md).
