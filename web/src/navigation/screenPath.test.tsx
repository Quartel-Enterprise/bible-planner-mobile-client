import { act, render, renderHook, screen } from '@testing-library/react'
import type { ReactNode } from 'react'
import { describe, expect, it, vi } from 'vitest'

import {
  popToIndex,
  ScreenIdContext,
  ScreenLabels,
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
    <ScreenPathContext value={path}>
      <ScreenIdContext value={id}>{children}</ScreenIdContext>
    </ScreenPathContext>
  )
}

function Named({ label }: { label: string | null }) {
  useScreenLabel(label)
  return <p>{label}</p>
}

describe('popToIndex', () => {
  /** A stack that pops one entry per call, down to the sizes given. */
  function aNavigation(sizes: number[]) {
    return { navigateBack: vi.fn(() => sizes.shift() ?? 0), navigateForward: vi.fn(() => 0) }
  }

  it('pops until the entry is on top', () => {
    const navigation = aNavigation([3, 2, 1])

    expect(popToIndex(navigation, 4, 1)).toBe(2)
    expect(navigation.navigateBack).toHaveBeenCalledTimes(2)
  })

  it('pops nothing when the entry is already on top', () => {
    const navigation = aNavigation([])

    expect(popToIndex(navigation, 2, 1)).toBe(2)
    expect(navigation.navigateBack).not.toHaveBeenCalled()
  })

  it('stops when the stack no longer pops', () => {
    const navigation = aNavigation([3, 3, 3])

    expect(popToIndex(navigation, 4, 0)).toBe(3)
    expect(navigation.navigateBack).toHaveBeenCalledTimes(2)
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

  it('does nothing outside the app', () => {
    render(<Named label="Day 12" />)

    expect(screen.getByText('Day 12')).toBeTruthy()
  })
})

describe('useScreenParents', () => {
  it('lists the named entries under the screen, bottom first, and marks the one right under it', () => {
    const path = aPath(['main', 'day', 'sheet', 'read', 'study'])
    path.labels.set('main', 'Plans')
    path.labels.set('day', 'Day 12')
    path.labels.set('study', 'Study')

    const { result } = renderHook(() => useScreenParents(), { wrapper: inScreen(path, 'read') })

    expect(result.current.map(({ id, label, isDirect }) => ({ id, label, isDirect }))).toEqual([
      { id: 'main', label: 'Plans', isDirect: false },
      { id: 'day', label: 'Day 12', isDirect: false },
    ])
  })

  it('goes back to a parent by popping to its entry', () => {
    const path = aPath(['main', 'day'])
    path.labels.set('main', 'Plans')
    const { result } = renderHook(() => useScreenParents(), { wrapper: inScreen(path, 'day') })

    expect(result.current[0]?.isDirect).toBe(true)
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
