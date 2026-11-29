# account_details_dismissed

**Tier:** P2 | **Domain:** Account

Captures the user closing the account details sheet. With [connected_devices_toggled](connected_devices_toggled.md),
[rename_device_clicked](rename_device_clicked.md) and [logout_clicked](logout_clicked.md) it shows how often opening the
sheet ends without any action.

## When it fires

User closes the account details sheet (its close or Done button, a tap outside it, system back, a swipe down on the
iOS sheet, or Escape on the web). Once per sheet: a second close the same sheet reports is ignored. Not when the sheet
gives way to another route (signing out replaces it with the logout dialog).

Fires on every UI: the Compose sheet, Android's native sheet, the SwiftUI sheet and the React web app's dialog
(`AccountDetailsPresenter.handleDismiss`) all send `AccountDetailsUiEvent.OnClose`.

## Trigger source

`feature/account_details/src/commonMain/kotlin/com/quare/bibleplanner/feature/accountdetails/presentation/viewmodel/AccountDetailsViewModel.kt` — `AccountDetailsUiEvent.OnClose`

## Parameters

None.

## Notes

- Destination impression for the sheet itself is covered by [screen_view](screen_view.md) (`account_details`, `responsive`).
