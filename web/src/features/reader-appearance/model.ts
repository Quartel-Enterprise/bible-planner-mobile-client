/*
 * The shape of the shared library's JsReaderAppearance that the sheet reads, so the components take plain objects in
 * tests and the real class in the app.
 */
export interface ReaderAppearance {
  /** In sp, which the web draws as CSS pixels. */
  readonly fontSize: number
  readonly minFontSize: number
  readonly maxFontSize: number
  readonly fontSizeStep: number
  /** The ReaderFont name ("LORA"). */
  readonly font: string
  /** Every ReaderFont name, in the order to show them. */
  readonly fonts: readonly string[]
  readonly isFontMenuExpanded: boolean
  readonly isNoteIconEnabled: boolean
  readonly isVerticalReadingEnabled: boolean
}

/** The events the sheet sends: ReaderAppearancePresenter's handle methods, or a test's fake. */
export interface ReaderAppearanceEvents {
  handleFontSizeChange(fontSize: number): void
  handleFontSizeChangeFinished(fontSize: number): void
  handleFontClick(font: string): void
  handleFontMenuToggle(isExpanded: boolean): void
  handleNoteIconChange(isEnabled: boolean): void
  handleVerticalReadingChange(isEnabled: boolean): void
  handleDismiss(): void
}
