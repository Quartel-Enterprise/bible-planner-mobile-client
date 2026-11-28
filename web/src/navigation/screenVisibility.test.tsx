import { act, render, renderHook, screen } from '@testing-library/react'
import type { ReactNode } from 'react'
import { describe, expect, it, vi } from 'vitest'

import { ScreenVisibilityContext, useIsTopScreen, useScreenOverlay } from './screenVisibility'

function withVisibility(isTop: { current: boolean }) {
  return function Wrapper({ children }: { children: ReactNode }) {
    return <ScreenVisibilityContext value={isTop.current}>{children}</ScreenVisibilityContext>
  }
}

describe('useIsTopScreen', () => {
  it('is true outside a navigation host', () => {
    function Probe() {
      return <p>{useIsTopScreen() ? 'top' : 'covered'}</p>
    }
    render(<Probe />)

    expect(screen.getByText('top')).toBeTruthy()
  })
})

describe('useScreenOverlay', () => {
  it('closes an open menu and reports it closed once its screen is covered', () => {
    const isTop = { current: true }
    const onOpenChange = vi.fn<(isOpen: boolean) => void>()
    const { result, rerender } = renderHook(() => useScreenOverlay(onOpenChange), { wrapper: withVisibility(isTop) })

    act(() => {
      result.current.onOpenChange(true)
    })
    expect(result.current.open).toBe(true)
    isTop.current = false
    rerender()

    expect(result.current.open).toBe(false)
    expect(onOpenChange.mock.calls).toEqual([[true], [false]])
    isTop.current = true
    rerender()
    expect(result.current.open).toBe(false)
  })

  it('reports nothing when a closed menu\'s screen is covered', () => {
    const isTop = { current: true }
    const onOpenChange = vi.fn<(isOpen: boolean) => void>()
    const { rerender } = renderHook(() => useScreenOverlay(onOpenChange), { wrapper: withVisibility(isTop) })

    isTop.current = false
    rerender()

    expect(onOpenChange).not.toHaveBeenCalled()
  })
})
