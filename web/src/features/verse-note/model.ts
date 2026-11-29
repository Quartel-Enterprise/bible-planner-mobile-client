/*
 * The shapes of the shared library's verse note types that the editor reads (JsVerseNoteState in
 * VerseNotePresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface VerseNoteState {
  /** The BookId name ("GEN"). */
  readonly bookId: string
  readonly chapterNumber: number
  /** The note's verses as the other UIs write them ("1-3, 5"). */
  readonly verseNumbers: string
  /** The passage's text, empty until it loads. */
  readonly quote: string
  /** The note, empty until a stored one loads, then what the user typed. */
  readonly text: string
  readonly isSaveEnabled: boolean
  readonly isExisting: boolean
  readonly isDeleteConfirmationVisible: boolean
}

/** The events the editor sends: VerseNotePresenter's handle methods, or a test's fake. */
export interface VerseNoteEvents {
  handleTextChange(text: string): void
  handleSaveClick(): void
  handleDeleteClick(): void
  handleDeleteConfirm(): void
  handleDeleteCancel(): void
  handleDismiss(): void
}

export type { BookNames } from '@/lib/format'
