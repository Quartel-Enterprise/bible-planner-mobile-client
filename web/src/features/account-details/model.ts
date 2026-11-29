import type { RelativeDate } from '@/features/release-notes/model'

/*
 * The shapes of the shared library's account details types that the sheet reads (JsAccountDetailsState and the rest of
 * AccountDetailsPresenter.kt and RenameDevicePresenter.kt), so the components take plain objects in tests and the real
 * classes in the app.
 */

export interface AccountInfo {
  /** "google", "apple" or "other". */
  readonly loginMethod: string
  /** The day of the last login, as the other UIs word it. */
  readonly lastSignInDay: RelativeDate | null | undefined
  /** The local date and time of the last login ("2026-01-31T14:05"). */
  readonly lastSignInDateTime: string | null | undefined
  /** The local ISO date the account was created ("2026-01-31"). */
  readonly createdDate: string | null | undefined
}

export interface RelativeTime {
  /** "just_now", "minutes_ago", "hours_ago" or "older". */
  readonly kind: string
  readonly count: number | null | undefined
  /** The day, for the "older" kind. */
  readonly date: RelativeDate | null | undefined
}

export interface Device {
  readonly id: string
  readonly name: string
  /** "phone", "tablet", "computer" or "unknown". */
  readonly formFactor: string
  readonly isCurrentDevice: boolean
  readonly locationLine: string | null | undefined
  readonly lastActive: RelativeTime
  readonly isSigningOut: boolean
}

export interface AccountDetailsState {
  /** Tells the loading account apart from a signed out one, both without accountInfo. */
  readonly isAccountInfoLoading: boolean
  readonly accountInfo: AccountInfo | null | undefined
  /** null while the devices load. */
  readonly devices: readonly Device[] | null | undefined
  readonly isDevicesExpanded: boolean
}

/** The events the sheet sends: AccountDetailsPresenter's handle methods, or a test's fake. */
export interface AccountDetailsEvents {
  handleToggleDevices(): void
  handleRenameDeviceClick(deviceId: string): void
  handleSignOutDeviceClick(deviceId: string): void
  handleLogoutClick(): void
  handleDismiss(): void
}

/** The events the rename dialog sends: RenameDevicePresenter's handle methods, or a test's fake. */
export interface RenameDeviceEvents {
  handleConfirm(newName: string): void
  handleDismiss(): void
}
