/*
 * The shapes of the shared library's profile types that the tab reads (JsProfileState and the rest of
 * ProfilePresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface ProfileAccount {
  /** "loading", "logged_out", "error" or "logged_in". */
  readonly status: string
  readonly displayName: string | null | undefined
  readonly email: string | null | undefined
  /** The remote photo, null without one (the initials show). */
  readonly photoUrl: string | null | undefined
}

export interface OtherVersionCount {
  readonly versionAbbreviation: string
  readonly count: number
}

export interface AnnotationsSummary {
  readonly highlightCount: number
  readonly savedCount: number
  readonly noteCount: number
  readonly otherVersions: readonly OtherVersionCount[]
}

/** A preference is null while it loads; the Bible version and the start date have their own loading flag. */
export interface ProfileState {
  readonly account: ProfileAccount
  /** "loading", "free", "pro", or "none" where the platform has no billing. */
  readonly subscription: string
  readonly isProCardVisible: boolean
  readonly shouldShowDonateOption: boolean
  readonly isInstagramLinkVisible: boolean
  /** "light", "dark" or "system". */
  readonly theme: string | null | undefined
  /** "dynamic_colors", "standard_contrast", "medium_contrast" or "high_contrast". */
  readonly colorScheme: string | null | undefined
  /** A locale tag: "en", "pt-BR" or "es". */
  readonly language: string | null | undefined
  readonly isBibleVersionLoading: boolean
  readonly bibleVersionName: string | null | undefined
  /** From 0 to 1 while the version downloads, null otherwise. */
  readonly bibleDownloadProgress: number | null | undefined
  readonly isPlanStartDateLoading: boolean
  /** An ISO date. */
  readonly planStartDate: string | null | undefined
  /** "disabled", "dialog" or "banner". */
  readonly studySuggestion: string | null | undefined
  readonly annotations: AnnotationsSummary | null | undefined
  /** An ISO date: today, as the ViewModel saw it. */
  readonly currentDate: string
  readonly appVersion: string
  readonly isUpdateRowVisible: boolean
  readonly isCheckingForUpdate: boolean
  readonly isPrivacyOptionsVisible: boolean
}

/** The rows the ViewModel opens, by their ProfileOptionItemType name. */
export type ProfileItemType =
  | 'BECOME_PRO'
  | 'THEME'
  | 'APP_LANGUAGE'
  | 'STUDY_SUGGESTION'
  | 'INSTAGRAM'
  | 'PRIVACY_POLICY'
  | 'PRIVACY_OPTIONS'
  | 'TERMS'
  | 'DONATE'
  | 'DELETE_PROGRESS'
  | 'DELETE_ACCOUNT'
  | 'EDIT_PLAN_START_DAY'
  | 'RELEASE_NOTES'
  | 'BIBLE_VERSION'
  | 'CONTACT_SUPPORT'
  | 'RATE_APP'
  | 'CHECK_FOR_UPDATE'
  | 'ANNOTATIONS'

/** The events the tab sends: ProfilePresenter's handle methods, or a test's fake. */
export interface ProfileEvents {
  handleItemClick(type: ProfileItemType): void
  handleProCardClick(): void
  handleAccountCardClick(): void
  handleEditProfileClick(): void
  handleAvatarClick(): void
  handleLoginClick(): void
  handleLogoutClick(): void
}
