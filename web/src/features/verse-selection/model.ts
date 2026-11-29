/*
 * The shapes of the shared library's verse selection types that the panel reads (JsVerseSelectionState and the rest of
 * VerseSelectionPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

/** A preset color, in the palette's order: key is its HighlightColor key ("teal"). */
export interface HighlightPreset {
  readonly key: string
  /** True for a free user on a preset that needs Pro. */
  readonly isLocked: boolean
}

/** A custom color: key is its HighlightColor key ("c:200:60"), hue from 0 to 360 and lightness from 0 to 100. */
export interface CustomHighlightColor {
  readonly key: string
  readonly hue: number | null | undefined
  readonly lightness: number | null | undefined
}

/** The color the custom color picker mixes before it is applied. */
export interface CustomColorPickerState {
  readonly hue: number
  readonly lightness: number
}

export interface VerseSelectionState {
  /** The BookId name ("GEN"). */
  readonly bookId: string
  readonly chapterNumber: number
  /** The selected verses as the other UIs write them ("1-3, 5"). */
  readonly verseNumbers: string
  readonly presets: readonly HighlightPreset[]
  readonly customColors: readonly CustomHighlightColor[]
  /** The color every selected verse has, null when they differ or have none. */
  readonly activeColorKey: string | null | undefined
  readonly isSelectionSaved: boolean
  readonly hasNote: boolean
  /** null while the picker is closed. */
  readonly customColorPicker: CustomColorPickerState | null | undefined
  readonly isProUser: boolean
}

/** The events the panel sends: VerseSelectionPresenter's handle methods, or a test's fake. */
export interface VerseSelectionEvents {
  handleClose(): void
  handleColorClick(colorKey: string): void
  handleLockedColorClick(): void
  handleCustomColorRemoveClick(colorKey: string): void
  handleCustomColorPickerOpen(): void
  handleCustomColorChange(hue: number, lightness: number): void
  handleCustomColorApply(): void
  handleCustomColorCancel(): void
  handleToggleSavedClick(): void
  handleNoteClick(): void
  handleShareClick(): void
  handleCopyClick(): void
}

export type { BookNames } from '@/lib/format'
