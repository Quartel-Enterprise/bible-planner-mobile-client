/*
 * The shapes of the shared library's crop types that the screen reads (JsCropPhotoState and CropPhotoPresenter in
 * CropPhotoPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface CropPhotoState {
  /** "loading", "loaded" or "failed". */
  readonly status: string
  /** The object URL of the photo the browser decoded, while it is loaded. */
  readonly imageUrl: string | null | undefined
  /** The photo's upright size. */
  readonly imageWidth: number
  readonly imageHeight: number
  readonly zoom: number
  readonly minZoom: number
  readonly maxZoom: number
  /** The pan offsets, in CSS pixels. */
  readonly offsetX: number
  readonly offsetY: number
  /** A multiple of 90, clockwise. */
  readonly rotationDegrees: number
  /** -1 when the axis is flipped, 1 otherwise. */
  readonly horizontalScale: number
  readonly verticalScale: number
}

/** What the crop screen sends: CropPhotoPresenter's methods, or a test's fake. */
export interface CropPhotoEvents {
  /** The scale that makes the photo's shorter side fill the circle at the lowest zoom. */
  getCoverScale(imageWidth: number, imageHeight: number, circleDiameter: number): number
  handleViewportMeasured(areaWidth: number, areaHeight: number, circleDiameter: number): void
  handleTransform(panX: number, panY: number, zoomChange: number): void
  handleZoomChange(zoom: number): void
  handleFlipHorizontalClick(): void
  handleFlipVerticalClick(): void
  handleRotateClick(): void
  handleCancelClick(): void
  handleConfirmClick(): void
  handlePhotoDecodeFailed(): void
}
