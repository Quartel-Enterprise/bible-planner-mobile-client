/*
 * The shapes of the shared library's edit profile types that the dialogs read (JsEditNameState, JsProfilePhotoState and
 * the rest of EditProfilePresenter.kt, EditNamePresenter.kt and ProfilePhotoPresenter.kt), so the components take
 * plain objects in tests and the real classes in the app.
 */

export interface EditNameState {
  readonly isLoading: boolean
  /** null while loading and for a profile without a name. */
  readonly currentName: string | null | undefined
}

export interface ProfilePhotoState {
  readonly isLoading: boolean
  readonly displayName: string | null | undefined
  /** The remote photo, null without one (the initials show). */
  readonly photoUrl: string | null | undefined
  /** Whether the account's provider has a photo the profile doesn't use now. */
  readonly canUseProviderPhoto: boolean
  /** Whether a photo shows, which can be removed. */
  readonly canRemovePhoto: boolean
}

/** The events the edit profile sheet sends: EditProfilePresenter's handle methods, or a test's fake. */
export interface EditProfileEvents {
  handleChangeNameClick(): void
  handleChangeImageClick(): void
  handleDismiss(): void
}

/** The events the name dialog sends: EditNamePresenter's handle methods, or a test's fake. */
export interface EditNameEvents {
  handleSave(name: string): void
  /** Cancel, Escape or a click outside: the ViewModel tracks it and closes the dialog. */
  handleCancel(): void
}

/** The events the photo sheet and the expanded photo send: ProfilePhotoPresenter's handle methods, or a test's fake. */
export interface ProfilePhotoEvents {
  handleUseProviderPhotoClick(): void
  handleRemovePhotoClick(): void
  /** Tracks the gallery pick; the web opens its file chooser from the same click. */
  handlePickFromGalleryClick(): void
  /** The file the chooser picked, which the ViewModel checks before it opens the crop. */
  handleImagePicked(file: File | null): void
  handleDismiss(): void
}
