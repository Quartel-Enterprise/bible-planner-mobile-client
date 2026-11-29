import { describe, expect, it } from 'vitest'

import { circleDiameter, photoTransform, transformBetween, wheelZoomChange } from './cropGeometry'

describe('circleDiameter', () => {
  it('takes 90% of the width, at most the height and 360 pixels', () => {
    expect(circleDiameter(300, 800)).toBe(270)
    expect(circleDiameter(600, 200)).toBe(200)
    expect(circleDiameter(1200, 900)).toBe(360)
    expect(circleDiameter(0, 0)).toBe(0)
  })
})

describe('transformBetween', () => {
  it('pans by one pointer’s move without zooming', () => {
    expect(transformBetween([{ x: 10, y: 10 }], [{ x: 25, y: 4 }])).toEqual({ panX: 15, panY: -6, zoomChange: 1 })
  })

  it('zooms by how much farther apart two pointers got, and pans by their middle', () => {
    const transform = transformBetween(
      [
        { x: 0, y: 0 },
        { x: 100, y: 0 },
      ],
      [
        { x: -50, y: 10 },
        { x: 150, y: 10 },
      ],
    )

    expect(transform).toEqual({ panX: 0, panY: 10, zoomChange: 2 })
  })

  it('reports nothing for no move, no pointers or pointers that came or went', () => {
    expect(transformBetween([{ x: 1, y: 1 }], [{ x: 1, y: 1 }])).toBeNull()
    expect(transformBetween([], [])).toBeNull()
    expect(transformBetween([{ x: 1, y: 1 }], [])).toBeNull()
  })

  it('doesn’t zoom from two pointers on the same spot', () => {
    const transform = transformBetween(
      [
        { x: 5, y: 5 },
        { x: 5, y: 5 },
      ],
      [
        { x: 5, y: 5 },
        { x: 25, y: 5 },
      ],
    )

    expect(transform).toEqual({ panX: 10, panY: 0, zoomChange: 1 })
  })
})

describe('wheelZoomChange', () => {
  it('zooms in scrolling up and out scrolling down', () => {
    expect(wheelZoomChange(-100, 0, false)).toBeGreaterThan(1)
    expect(wheelZoomChange(100, 0, false)).toBeLessThan(1)
    expect(wheelZoomChange(0, 0, false)).toBe(1)
  })

  it('counts lines as 16 pixels, and a trackpad pinch faster than the wheel', () => {
    expect(wheelZoomChange(1, 1, false)).toBeCloseTo(wheelZoomChange(16, 0, false))
    expect(wheelZoomChange(-10, 0, true)).toBeGreaterThan(wheelZoomChange(-10, 0, false))
  })
})

describe('photoTransform', () => {
  it('centers the photo, moves it by the offsets, turns it and mirrors a flipped axis', () => {
    expect(
      photoTransform({
        zoom: 2,
        offsetX: 12,
        offsetY: -4,
        rotationDegrees: 90,
        horizontalScale: -1,
        verticalScale: 1,
      }),
    ).toBe('translate(calc(-50% + 12px), calc(-50% + -4px)) rotate(90deg) scale(-2, 2)')
  })
})
