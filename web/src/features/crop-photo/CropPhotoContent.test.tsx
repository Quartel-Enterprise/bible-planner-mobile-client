import { fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { CropPhotoContent } from './CropPhotoContent'
import { aCropState, fakeCropEvents } from './testData'

const AREA_WIDTH = 400
const AREA_HEIGHT = 500

beforeEach(() => {
  // Why: jsdom has no pointer capture, which the area takes so a drag keeps reporting outside it.
  Object.defineProperty(HTMLElement.prototype, 'setPointerCapture', { value: vi.fn(), configurable: true })
  vi.spyOn(HTMLElement.prototype, 'clientWidth', 'get').mockReturnValue(AREA_WIDTH)
  vi.spyOn(HTMLElement.prototype, 'clientHeight', 'get').mockReturnValue(AREA_HEIGHT)
  vi.spyOn(URL, 'createObjectURL').mockReturnValue('blob:photo')
  vi.spyOn(URL, 'revokeObjectURL').mockImplementation(() => undefined)
})

afterEach(() => {
  vi.restoreAllMocks()
})

function area() {
  return screen.getByRole('group', { name: 'Drag and zoom to frame' })
}

function photo() {
  const image = document.querySelector('img')
  if (!image) throw new Error('No photo')
  return image
}

describe('CropPhotoContent', () => {
  it('measures the area and draws the photo covering the circle, placed as the state says', () => {
    const events = fakeCropEvents()
    render(
      <CropPhotoContent
        state={aCropState({ zoom: 1.5, offsetX: 8, rotationDegrees: 90, verticalScale: -1 })}
        events={events}
      />,
    )

    expect(events.handleViewportMeasured).toHaveBeenCalledExactlyOnceWith(AREA_WIDTH, AREA_HEIGHT, 360)
    expect(photo().getAttribute('src')).toBe('blob:photo')
    expect(photo().style.width).toBe('720px')
    expect(photo().style.height).toBe('360px')
    expect(photo().style.transform).toBe('translate(calc(-50% + 8px), calc(-50% + 0px)) rotate(90deg) scale(1.5, -1.5)')
  })

  it('draws no photo while it loads, and nothing moves it', () => {
    const events = fakeCropEvents()
    render(<CropPhotoContent state={aCropState({ status: 'loading', imageBytes: null })} events={events} />)

    fireEvent.pointerDown(area(), { pointerId: 1, clientX: 100, clientY: 100 })
    fireEvent.pointerMove(area(), { pointerId: 1, clientX: 130, clientY: 90 })
    fireEvent.keyDown(area(), { key: 'ArrowLeft' })
    fireEvent.wheel(area(), { deltaY: -100 })

    expect(photo().hidden).toBe(true)
    expect(photo().getAttribute('src')).toBeNull()
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Done' }).disabled).toBe(true)
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Rotate' }).disabled).toBe(true)
    expect(events.handleTransform).not.toHaveBeenCalled()
  })

  it('pans with a dragged pointer and the arrow keys, and zooms with the wheel', () => {
    const events = fakeCropEvents()
    render(<CropPhotoContent state={aCropState()} events={events} />)

    fireEvent.pointerDown(area(), { pointerId: 1, clientX: 100, clientY: 100 })
    fireEvent.pointerMove(area(), { pointerId: 1, clientX: 130, clientY: 90 })
    fireEvent.pointerUp(area(), { pointerId: 1, clientX: 130, clientY: 90 })
    fireEvent.pointerMove(area(), { pointerId: 1, clientX: 200, clientY: 200 })
    fireEvent.keyDown(area(), { key: 'ArrowLeft' })
    fireEvent.wheel(area(), { deltaY: -100 })

    expect(events.handleTransform).toHaveBeenNthCalledWith(1, 30, -10, 1)
    expect(events.handleTransform).toHaveBeenNthCalledWith(2, -10, 0, 1)
    expect(events.handleTransform).toHaveBeenCalledTimes(3)
    expect(events.handleTransform.mock.calls[2]?.[2]).toBeGreaterThan(1)
  })

  it('zooms with two pointers moving apart', () => {
    const events = fakeCropEvents()
    render(<CropPhotoContent state={aCropState()} events={events} />)

    fireEvent.pointerDown(area(), { pointerId: 1, clientX: 100, clientY: 100 })
    fireEvent.pointerDown(area(), { pointerId: 2, clientX: 200, clientY: 100 })
    fireEvent.pointerMove(area(), { pointerId: 2, clientX: 300, clientY: 100 })

    expect(events.handleTransform).toHaveBeenCalledOnce()
    expect(events.handleTransform.mock.calls[0]?.[0]).toBe(50)
    expect(events.handleTransform.mock.calls[0]?.[2]).toBeCloseTo(2)
  })

  it('sends the slider’s zoom, the orientation chips, cancel and confirm', () => {
    const events = fakeCropEvents()
    render(<CropPhotoContent state={aCropState()} events={events} />)

    const slider = screen.getByRole<HTMLInputElement>('slider', { name: 'Drag and zoom to frame' })
    expect(slider.min).toBe('1')
    expect(slider.max).toBe('3')
    fireEvent.change(slider, { target: { value: '2.5' } })
    fireEvent.click(screen.getByRole('button', { name: 'Horizontal' }))
    fireEvent.click(screen.getByRole('button', { name: 'Vertical' }))
    fireEvent.click(screen.getByRole('button', { name: 'Rotate' }))
    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))

    expect(events.handleZoomChange).toHaveBeenCalledExactlyOnceWith(2.5)
    expect(events.handleFlipHorizontalClick).toHaveBeenCalledOnce()
    expect(events.handleFlipVerticalClick).toHaveBeenCalledOnce()
    expect(events.handleRotateClick).toHaveBeenCalledOnce()
    expect(events.handleConfirmClick).toHaveBeenCalledOnce()
    expect(events.handleCancelClick).toHaveBeenCalledTimes(2)
  })

  it('reports a photo the browser can’t draw, once', () => {
    const events = fakeCropEvents()
    render(<CropPhotoContent state={aCropState()} events={events} />)

    fireEvent.error(photo())
    fireEvent.error(photo())

    expect(events.handlePhotoDecodeFailed).toHaveBeenCalledOnce()
  })
})
