import { fireEvent, render, screen } from '@testing-library/react'
import { useRef } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { usePanelPlace } from './usePanelPlace'

function Frame({ panelId, isShown = true }: { panelId: string | undefined; isShown?: boolean }) {
  const panelRef = useRef<HTMLElement>(null)
  const place = usePanelPlace(panelId, panelRef, isShown)
  return (
    <>
      <div
        onClickCapture={(event) => {
          place.noteTabClick(event.target)
        }}
      >
        <button type="button">Genesis</button>
        <button type="button">Exodus</button>
        <button
          type="button"
          onClick={() => {
            place.forgetTabPlace()
          }}
        >
          Another tab
        </button>
      </div>
      {panelId !== undefined && (
        <section ref={panelRef} tabIndex={-1} aria-label="Book" onScroll={place.notePanelScroll}>
          <button type="button">Close</button>
        </section>
      )}
    </>
  )
}

function setScrollY(value: number) {
  Object.defineProperty(window, 'scrollY', { configurable: true, value })
}

/** Stands in for a desktop window, where the book opens beside the books. */
function matchWide(matches: boolean) {
  vi.stubGlobal(
    'matchMedia',
    vi.fn(() => ({ matches, addEventListener: vi.fn(), removeEventListener: vi.fn() })),
  )
}

describe('usePanelPlace', () => {
  const scrollTo = vi.fn<(options: ScrollToOptions) => void>()

  beforeEach(() => {
    vi.stubGlobal('scrollTo', scrollTo)
    setScrollY(0)
  })

  afterEach(() => {
    scrollTo.mockClear()
    vi.unstubAllGlobals()
  })

  /** Clicks a book as the reader would: the click notes the place, then the stack hands the panel over. */
  function open(name: string, rerender: (ui: React.ReactNode) => void, panelId: string) {
    const book = screen.getByRole('button', { name })
    book.focus()
    fireEvent.click(book)
    rerender(<Frame panelId={panelId} />)
    return book
  }

  it('moves the keyboard to the book that opens, and back to what opened it', () => {
    const { rerender } = render(<Frame panelId={undefined} />)

    const genesis = open('Genesis', rerender, 'gen')
    expect(document.activeElement).toBe(screen.getByRole('region', { name: 'Book' }))

    rerender(<Frame panelId={undefined} />)
    expect(document.activeElement).toBe(genesis)
  })

  it('goes back to the last book picked when another replaced the open one', () => {
    const { rerender } = render(<Frame panelId={undefined} />)
    open('Genesis', rerender, 'gen')

    const exodus = open('Exodus', rerender, 'exo')
    rerender(<Frame panelId={undefined} />)

    expect(document.activeElement).toBe(exodus)
  })

  it("starts a book that takes the tab's place from the top, and returns to where the tab was", () => {
    const { rerender } = render(<Frame panelId={undefined} />)
    setScrollY(900)

    open('Genesis', rerender, 'gen')
    // Why: the page is shorter once the book replaced the tab, so the browser has moved it up by now.
    setScrollY(0)
    expect(scrollTo.mock.calls).toEqual([[{ top: 0 }]])

    rerender(<Frame panelId={undefined} />)
    expect(scrollTo.mock.calls).toEqual([[{ top: 0 }], [{ top: 900 }]])
  })

  it('leaves the page where it is when the book opens beside the tab', () => {
    matchWide(true)
    const { rerender } = render(<Frame panelId={undefined} />)
    setScrollY(900)

    open('Genesis', rerender, 'gen')
    rerender(<Frame panelId={undefined} />)

    expect(scrollTo).not.toHaveBeenCalled()
  })

  it('goes back to the book that was clicked even when the focus is elsewhere', () => {
    const { rerender } = render(<Frame panelId={undefined} />)
    const genesis = screen.getByRole('button', { name: 'Genesis' })
    // Why: Safari doesn't focus a button on a click, so the focus stays on the page.
    fireEvent.click(genesis)
    rerender(<Frame panelId="gen" />)

    rerender(<Frame panelId={undefined} />)

    expect(document.activeElement).toBe(genesis)
  })

  it('goes back to the last book picked even when the stack showed no book in between', () => {
    const { rerender } = render(<Frame panelId={undefined} />)
    open('Genesis', rerender, 'gen')
    const exodus = screen.getByRole('button', { name: 'Exodus' })
    fireEvent.click(exodus)

    rerender(<Frame panelId={undefined} />)
    rerender(<Frame panelId="exo" />)
    rerender(<Frame panelId={undefined} />)

    expect(document.activeElement).toBe(exodus)
  })

  it('starts another tab from its top when the book closes because its tab was left', () => {
    const { rerender } = render(<Frame panelId={undefined} />)
    setScrollY(900)
    open('Genesis', rerender, 'gen')
    scrollTo.mockClear()

    fireEvent.click(screen.getByRole('button', { name: 'Another tab' }))
    rerender(<Frame panelId={undefined} />)

    expect(scrollTo).not.toHaveBeenCalled()
  })

  it('gives the panel its own scroll position back when the screen that covered it is popped', () => {
    matchWide(true)
    const { rerender } = render(<Frame panelId={undefined} />)
    open('Genesis', rerender, 'gen')
    const panel = screen.getByRole('region', { name: 'Book' })
    panel.scrollTop = 400
    fireEvent.scroll(panel)

    rerender(<Frame panelId="gen" isShown={false} />)
    // Why: a hidden element forgets how far it was scrolled, and may say so with a scroll event.
    panel.scrollTop = 0
    fireEvent.scroll(panel)
    rerender(<Frame panelId="gen" isShown />)

    expect(panel.scrollTop).toBe(400)
  })

  it('starts another book from its top', () => {
    matchWide(true)
    const { rerender } = render(<Frame panelId={undefined} />)
    open('Genesis', rerender, 'gen')
    const panel = screen.getByRole('region', { name: 'Book' })
    panel.scrollTop = 400
    fireEvent.scroll(panel)

    open('Exodus', rerender, 'exo')
    expect(panel.scrollTop).toBe(0)
    panel.scrollTop = 0
    rerender(<Frame panelId="exo" isShown={false} />)
    panel.scrollTop = 0
    rerender(<Frame panelId="exo" isShown />)

    expect(panel.scrollTop).toBe(0)
  })

  it('does not take an old click for what opened a book the stack brought back on its own', () => {
    vi.useFakeTimers()
    const { rerender } = render(<Frame panelId={undefined} />)
    fireEvent.click(screen.getByRole('button', { name: 'Genesis' }))
    vi.advanceTimersByTime(5000)
    const focused = screen.getByRole('button', { name: 'Exodus' })
    focused.focus()

    rerender(<Frame panelId="gen" />)
    rerender(<Frame panelId={undefined} />)
    vi.useRealTimers()

    expect(document.activeElement).toBe(focused)
  })

  it('leaves the books where they are when the window became wide while the book was open', () => {
    // Why: one query list whose answer changes, as the browser's does when the window is resized.
    const query = { matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }
    vi.stubGlobal('matchMedia', vi.fn(() => query))
    const { rerender } = render(<Frame panelId={undefined} />)
    setScrollY(900)
    open('Genesis', rerender, 'gen')
    scrollTo.mockClear()
    query.matches = true

    rerender(<Frame panelId={undefined} />)

    expect(scrollTo).not.toHaveBeenCalled()
  })

  it('keeps the place of the first book when another replaces it on a narrow window', () => {
    const { rerender } = render(<Frame panelId={undefined} />)
    setScrollY(900)
    open('Genesis', rerender, 'gen')
    setScrollY(0)

    rerender(<Frame panelId="exo" />)
    rerender(<Frame panelId={undefined} />)

    expect(scrollTo.mock.calls).toEqual([[{ top: 0 }], [{ top: 900 }]])
  })
})
