import { vi } from 'vitest'

import type { CropPhotoEvents, CropPhotoState } from './model'

export function aCropState(overrides: Partial<CropPhotoState> = {}): CropPhotoState {
  return {
    status: 'loaded',
    imageBytes: new Int8Array([1, 2, 3]),
    imageWidth: 400,
    imageHeight: 200,
    zoom: 1,
    minZoom: 1,
    maxZoom: 3,
    offsetX: 0,
    offsetY: 0,
    rotationDegrees: 0,
    horizontalScale: 1,
    verticalScale: 1,
    ...overrides,
  }
}

export function fakeCropEvents() {
  return {
    getCoverScale: vi.fn((width: number, height: number, diameter: number) => diameter / Math.min(width, height)),
    handleViewportMeasured: vi.fn<(areaWidth: number, areaHeight: number, circleDiameter: number) => void>(),
    handleTransform: vi.fn<(panX: number, panY: number, zoomChange: number) => void>(),
    handleZoomChange: vi.fn<(zoom: number) => void>(),
    handleFlipHorizontalClick: vi.fn<() => void>(),
    handleFlipVerticalClick: vi.fn<() => void>(),
    handleRotateClick: vi.fn<() => void>(),
    handleCancelClick: vi.fn<() => void>(),
    handleConfirmClick: vi.fn<() => void>(),
    handlePhotoDecodeFailed: vi.fn<() => void>(),
  } satisfies CropPhotoEvents
}
