import { act, render, renderHook, screen } from '@testing-library/react'
import type { ReactNode } from 'react'
import { describe, expect, it, vi } from 'vitest'

import {
  goBackTo,
  ScreenIdContext,
  ScreenLabels,
  ScreenLabelsContext,
  ScreenPathContext,
  useScreenLabel,
  useScreenParents,
  type ScreenPath,
} from './screenPath'

function aPath(ids: string[], labels = new ScreenLabels()): ScreenPath & { popTo: ReturnType<typeof vi.fn> } {
  return { ids, labels, popTo: vi.fn<(id: string) => void>() }
}

function inScreen(path: ScreenPath, id: string) {
  return ({ children }: { children: ReactNode }) => (
    <ScreenLabelsContext value={path.labels}>
      <ScreenPathContext value={path}>
        <ScreenIdContext value={id}>{children}</ScreenIdContext>
      </ScreenPathContext>
    </ScreenLabelsContext>
  )
}

function Named({ label, onBack }: { label: string | null; onBack?: () => void }) {
  useScreenLabel(label, onBack)
  return <p>{label}</p>
}

describe('goBackTo', () => {
  /** A stack that pops one entry per call, down to the sizes given. */
  function aNavigation(sizes: number[]) {
    return { navigateBack: vi.fn(() => sizes.shift() ?? 0), navigateForward: vi.fn(() => 0) }
  }

  it('pops until the entry is on top', () => {
    const navigation = aNavigation([3, 2, 1])

    goBackTo(navigation, ['main', 'day', 'read', 'study'], 1, new ScreenLabels())

    expect(navigation.navigateBack).toHaveBeenCalledTimes(2)
  })

  it('pops nothing when the entry is already on top', () => {
    const navigation = aNavigation([])

    goBackTo(navigation, ['main', 'day'], 1, new ScreenLabels())

    expect(navigation.navigateBack).not.toHaveBeenCalled()
  })

  it('stops when the stack no longer pops', () => {
    const navigation = aNavigation([3, 3, 3])

    goBackTo(navigation, ['main', 'day', 'read', 'study'], 0, new ScreenLabels())

    expect(navigation.navigateBack).toHaveBeenCalledTimes(2)
  })

  it("sends the top screen's own back event to go one screen back", () => {
    const navigation = aNavigation([1])
    const labels = new ScreenLabels()
    const back = vi.fn<() => void>()
    labels.setBack('day', back)

    goBackTo(navigation, ['main', 'day'], 0, labels)

    expect(back).toHaveBeenCalledOnce()
    expect(navigation.navigateBack).not.toHaveBeenCalled()
  })

  it("sends a back event meant for any leave when going further back, and says there is more to go", () => {
    const navigation = aNavigation([2])
    const labels = new ScreenLabels()
    const back = vi.fn<() => void>()
    labels.setBack('paywall', back, true)

    const hasMore = goBackTo(navigation, ['main', 'day', 'paywall'], 0, labels)

    expect(back).toHaveBeenCalledOnce()
    expect(navigation.navigateBack).not.toHaveBeenCalled()
    expect(hasMore).toBe(true)
    expect(labels.isSentOnAnyLeave('paywall')).toBe(true)
  })

  it('has no more to go after one screen back or after popping the stack itself', () => {
    const labels = new ScreenLabels()
    labels.setBack('paywall', vi.fn(), true)

    expect(goBackTo(aNavigation([1]), ['main', 'paywall'], 0, labels)).toBe(false)
    expect(goBackTo(aNavigation([2, 1]), ['main', 'day', 'read'], 0, labels)).toBe(false)
  })

  it('forgets that a back event was meant for any leave along with the event', () => {
    const labels = new ScreenLabels()
    labels.setBack('paywall', vi.fn(), true)

    labels.setBack('paywall', null)

    expect(labels.isSentOnAnyLeave('paywall')).toBe(false)
  })

  it('pops the stack to go further back than one screen, or from a screen that left no back event', () => {
    const navigation = aNavigation([2, 1, 1])
    const labels = new ScreenLabels()
    const back = vi.fn<() => void>()
    labels.setBack('read', back)

    goBackTo(navigation, ['main', 'day', 'read'], 0, labels)
    labels.setBack('read', null)
    goBackTo(navigation, ['main', 'read'], 0, labels)

    expect(back).not.toHaveBeenCalled()
    expect(navigation.navigateBack).toHaveBeenCalledTimes(3)
  })
})

describe('useScreenLabel', () => {
  it('names the screen by its entry, follows a new name and forgets it when the screen goes away', () => {
    const path = aPath(['main', 'day'])
    const Wrapper = inScreen(path, 'day')
    const { rerender, unmount } = render(<Named label={null} />, { wrapper: Wrapper })

    expect(path.labels.snapshot().has('day')).toBe(false)
    rerender(<Named label="Day 12" />)
    expect(path.labels.snapshot().get('day')).toBe('Day 12')
    rerender(<Named label="Day 13" />)
    expect(path.labels.snapshot().get('day')).toBe('Day 13')
    unmount()
    expect(path.labels.snapshot().has('day')).toBe(false)
  })

  it("keeps the screen's latest back event while it is mounted", () => {
    const path = aPath(['main', 'day'])
    const first = vi.fn<() => void>()
    const second = vi.fn<() => void>()
    const { rerender, unmount } = render(<Named label="Day 12" onBack={first} />, { wrapper: inScreen(path, 'day') })

    rerender(<Named label="Day 12" onBack={second} />)
    path.labels.back('day')?.()

    expect(first).not.toHaveBeenCalled()
    expect(second).toHaveBeenCalledOnce()
    unmount()
    expect(path.labels.back('day')).toBeUndefined()
  })

  it('keeps the name when the screen draws it from another place in its tree, as a study does once it loads', () => {
    const path = aPath(['main', 'study'])
    const back = vi.fn<() => void>()
    const { rerender } = render(<Named label="AI study" onBack={back} />, { wrapper: inScreen(path, 'study') })

    rerender(
      <div>
        <Named label="AI study" onBack={back} />
      </div>,
    )
    path.labels.back('study')?.()

    expect(path.labels.snapshot().get('study')).toBe('AI study')
    expect(back).toHaveBeenCalledOnce()
  })

  it('does nothing outside the app', () => {
    render(<Named label="Day 12" />)

    expect(screen.getByText('Day 12')).toBeTruthy()
  })
})

describe('useScreenParents', () => {
  it('lists the named entries under the screen, bottom first', () => {
    const path = aPath(['main', 'day', 'sheet', 'read', 'study'])
    path.labels.set('main', 'Plans')
    path.labels.set('day', 'Day 12')
    path.labels.set('study', 'Study')

    const { result } = renderHook(() => useScreenParents(), { wrapper: inScreen(path, 'read') })

    expect(result.current.map(({ id, label }) => ({ id, label }))).toEqual([
      { id: 'main', label: 'Plans' },
      { id: 'day', label: 'Day 12' },
    ])
  })

  it('goes back to a parent through the app', () => {
    const path = aPath(['main', 'day'])
    path.labels.set('main', 'Plans')
    const { result } = renderHook(() => useScreenParents(), { wrapper: inScreen(path, 'day') })

    result.current[0]?.open()

    expect(path.popTo).toHaveBeenCalledWith('main')
  })

  it('follows a parent that names itself later', () => {
    const path = aPath(['main', 'day'])
    const { result } = renderHook(() => useScreenParents(), { wrapper: inScreen(path, 'day') })

    expect(result.current).toEqual([])
    act(() => {
      path.labels.set('main', 'Books')
    })

    expect(result.current.map((parent) => parent.label)).toEqual(['Books'])
  })

  it('has no parents outside the app', () => {
    const { result } = renderHook(() => useScreenParents())

    expect(result.current).toEqual([])
  })
})
