/*
 * The crop screen's geometry and gestures, apart from the screen so it is tested on its own. Sizes and offsets are CSS
 * pixels, the units the ViewModel keeps the pan offsets and the circle in.
 */

/*
 * The circle's share of the area's width, and its largest diameter: CIRCLE_WIDTH_RATIO and maxCircleDiameter in the
 * Compose CropPhotoScreen.kt, private layout values there, so the web keeps its own. The cover scale, which the crop
 * itself depends on, comes from the shared getCircleCoverScale through CropPhotoPresenter.getCoverScale.
 */
const CIRCLE_WIDTH_RATIO = 0.9
const MAX_CIRCLE_DIAMETER = 360

/** The circle's diameter in an area of this size: 90% of its width, at most its height and 360 pixels. */
export function circleDiameter(areaWidth: number, areaHeight: number): number {
  return Math.max(0, Math.min(areaWidth * CIRCLE_WIDTH_RATIO, areaHeight, MAX_CIRCLE_DIAMETER))
}

export interface Point {
  readonly x: number
  readonly y: number
}

/** A gesture's step, as the ViewModel's OnTransform takes it: the centroid's move and the spread's ratio. */
export interface Transform {
  readonly panX: number
  readonly panY: number
  readonly zoomChange: number
}

function centroid(points: readonly Point[]): Point {
  const sum = points.reduce((total, point) => ({ x: total.x + point.x, y: total.y + point.y }), { x: 0, y: 0 })
  return { x: sum.x / points.length, y: sum.y / points.length }
}

function spread(points: readonly Point[], center: Point): number {
  return points.reduce((total, point) => total + Math.hypot(point.x - center.x, point.y - center.y), 0) / points.length
}

/*
 * The step between the pointers' positions before and after a move, like Compose's detectTransformGestures: one
 * pointer pans, and two or more also zoom by how much farther apart they got. null when there is nothing to report.
 */
export function transformBetween(before: readonly Point[], after: readonly Point[]): Transform | null {
  if (before.length === 0 || before.length !== after.length) return null
  const from = centroid(before)
  const to = centroid(after)
  const fromSpread = spread(before, from)
  const toSpread = spread(after, to)
  const zoomChange = before.length > 1 && fromSpread > 0 && toSpread > 0 ? toSpread / fromSpread : 1
  const panX = to.x - from.x
  const panY = to.y - from.y
  if (panX === 0 && panY === 0 && zoomChange === 1) return null
  return { panX, panY, zoomChange }
}

/** WheelEvent's deltaMode for lines, which a mouse wheel reports in some browsers. */
const DOM_DELTA_LINE = 1
const LINE_HEIGHT = 16
const WHEEL_ZOOM_RATE = 0.002
/** A trackpad pinch arrives as a wheel with ctrlKey and small deltas, so it zooms faster per pixel. */
const PINCH_ZOOM_RATE = 0.01

/** The zoom change one wheel step makes: scrolling up zooms in, down zooms out. */
export function wheelZoomChange(deltaY: number, deltaMode: number, isPinch: boolean): number {
  const pixels = deltaMode === DOM_DELTA_LINE ? deltaY * LINE_HEIGHT : deltaY
  return Math.exp(-pixels * (isPinch ? PINCH_ZOOM_RATE : WHEEL_ZOOM_RATE))
}

/** The values that place the photo, from the presenter's state. */
export interface PhotoPlacement {
  readonly zoom: number
  readonly offsetX: number
  readonly offsetY: number
  readonly rotationDegrees: number
  readonly horizontalScale: number
  readonly verticalScale: number
}

/*
 * The photo's CSS transform, as Compose's graphicsLayer applies it: centered on the area's middle, scaled by the zoom
 * (mirrored on a flipped axis), turned, then moved by the pan offsets.
 */
export function photoTransform(placement: PhotoPlacement): string {
  const { zoom, offsetX, offsetY, rotationDegrees, horizontalScale, verticalScale } = placement
  const translate = `translate(calc(-50% + ${String(offsetX)}px), calc(-50% + ${String(offsetY)}px))`
  const scale = `scale(${String(zoom * horizontalScale)}, ${String(zoom * verticalScale)})`
  return `${translate} rotate(${String(rotationDegrees)}deg) ${scale}`
}
