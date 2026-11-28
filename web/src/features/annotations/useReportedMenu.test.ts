import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { useReportedMenu } from './useReportedMenu'

function renderMenu() {
  const onOpen = vi.fn()
  const onDismiss = vi.fn()
  const view = renderHook(() => useReportedMenu(onOpen, onDismiss))
  return { onOpen, onDismiss, view }
}

describe('useReportedMenu', () => {
  it('reports opening and a dismissal', () => {
    const { onOpen, onDismiss, view } = renderMenu()

    act(() => {
      view.result.current.onOpenChange(true)
    })
    expect(view.result.current.open).toBe(true)
    act(() => {
      view.result.current.onOpenChange(false)
    })

    expect(onOpen).toHaveBeenCalledOnce()
    expect(onDismiss).toHaveBeenCalledOnce()
    expect(view.result.current.open).toBe(false)
  })

  it('does not report the close that follows a pick', () => {
    const { onDismiss, view } = renderMenu()
    const option = vi.fn()

    act(() => {
      view.result.current.onOpenChange(true)
    })
    act(() => {
      view.result.current.pick(option)
      view.result.current.onOpenChange(false)
    })

    expect(option).toHaveBeenCalledOnce()
    expect(onDismiss).not.toHaveBeenCalled()
  })

  it('reports a dismissal again after reopening the menu that was picked from', () => {
    const { onDismiss, view } = renderMenu()

    act(() => {
      view.result.current.onOpenChange(true)
    })
    act(() => {
      view.result.current.pick(() => undefined)
      view.result.current.onOpenChange(false)
    })
    act(() => {
      view.result.current.onOpenChange(true)
    })
    act(() => {
      view.result.current.onOpenChange(false)
    })

    expect(onDismiss).toHaveBeenCalledOnce()
  })
})
