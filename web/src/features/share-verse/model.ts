/*
 * The shapes of the shared library's share types that the share routes read (JsShareVerseState and the rest of
 * ShareVersePresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

/** A preset card background, its colors as CSS colors ("#RRGGBBAA"). */
export interface ShareCardBackgroundOption {
  /** The ShareCardBackground name ("VIOLET"). */
  readonly name: string
  readonly startColor: string
  readonly endColor: string
  readonly textColor: string
  readonly subtitleColor: string
}

export interface ShareVerseState {
  readonly quote: string
  readonly reference: string
  readonly versionAbbreviation: string
  /** The message a text share sends (and an image share's caption), empty until the passage loads. */
  readonly shareText: string
  /** The name the card's PNG is shared and saved under ("bible_planner_john_3_16.png"). */
  readonly imageFileName: string
  /** A preset's name ("VIOLET"), "custom" or "photo". */
  readonly background: string
  /** Every preset, in the order to show them. */
  readonly backgrounds: readonly ShareCardBackgroundOption[]
  /** In degrees, 0 to 360. */
  readonly customHue: number
  /** In percent, between minCustomLightness and maxCustomLightness. */
  readonly customLightness: number
  /** A fraction, 0 to 1. */
  readonly customSaturation: number
  readonly minCustomLightness: number
  readonly maxCustomLightness: number
  readonly isColorPickerOpen: boolean
  /** The ShareCardFont name ("LORA"). */
  readonly font: string
  /** Every ShareCardFont name, in the order to show them. */
  readonly fonts: readonly string[]
  readonly isWatermarkShown: boolean
  readonly streakDays: number
  readonly isStreakShown: boolean
  readonly isProUser: boolean
  readonly isReady: boolean
}

/**
 * A one-off action of the ViewModel: kind is "share_text" (text), "share_image" (text and imageBytes, a PNG),
 * "save_image" (imageBytes and fileName), "launch_photo_picker" or "photo_load_failed". The web shares from the click,
 * so it only acts on "save_image" and "photo_load_failed".
 */
export interface ShareVerseAction {
  readonly kind: string
  readonly text: string | null | undefined
  readonly imageBytes: Int8Array | null | undefined
  readonly fileName: string | null | undefined
}

/** The events the share sheet sends: ShareVersePresenter's handle methods, or a test's fake. */
export interface ShareVerseEvents {
  handleShareAsTextClick(): void
  handleShareAsImageClick(): void
  handleDismiss(): void
}

/** The events the image composer sends: ShareVersePresenter's handle methods, or a test's fake. */
export interface ShareVerseImageEvents {
  handleBackgroundClick(background: string): void
  handleFontClick(font: string): void
  handleCustomColorClick(): void
  handleCustomColorChange(hue: number, lightness: number): void
  handleStreakToggleClick(): void
  handleWatermarkToggleClick(): void
  handleShareImageReady(imageBytes: Int8Array): void
  handleDownloadImageReady(imageBytes: Int8Array): void
  handleDismiss(): void
}
