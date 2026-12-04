import { fireEvent, render, screen, within } from '@testing-library/react'
import { useEffect, useState } from 'react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { NavigationHost, type ScreenControls } from './NavigationHost'
import type { Route } from './model'
import { useIsTopScreen } from './screenVisibility'
import { UnsupportedRouteScreen } from './UnsupportedRouteScreen'

function aRoute(id: string, kind = id): Route {
  return { id, kind, day: null, deleteNotes: null }
}

function Screen({ route, controls }: { route: Route; controls: ScreenControls }) {
  const [clicks, setClicks] = useState(0)
  const isTop = useIsTopScreen()
  if (route.kind === 'unsupported') return <UnsupportedRouteScreen onBack={controls.onBack} />
  return (
    <main>
      {controls.panel && <section aria-label={`panel of ${route.id}`}>{controls.panel.content}</section>}
      <h1>{route.id}</h1>
      <p>{`${route.id} is ${isTop ? 'on top' : 'covered'}`}</p>
      <button
        type="button"
        onClick={() => {
          setClicks(clicks + 1)
        }}
      >
        {`Open from ${route.id}`}
      </button>
      <p>{`${route.id} clicked ${String(clicks)}`}</p>
    </main>
  )
}

/** How many times each dialog entry mounted, so a test sees one kept mounted while covered. */
const dialogMounts = new Map<string, number>()

/** A dialog entry with state of its own, drawn only while it is on top, as the real sheets close while covered. */
function Dialog({ route }: { route: Route }) {
  const [edits, setEdits] = useState(0)
  const isTop = useIsTopScreen()
  useEffect(() => {
    dialogMounts.set(route.id, (dialogMounts.get(route.id) ?? 0) + 1)
  }, [route.id])
  if (!isTop) return null
  return (
    <div role="dialog" aria-label={route.id}>
      <button
        type="button"
        onClick={() => {
          setEdits(edits + 1)
        }}
      >
        {`Edit ${route.id}`}
      </button>
      <p>{`${route.id} edited ${String(edits)}`}</p>
    </div>
  )
}

function renderHost(stack: readonly Route[], onBack = vi.fn<() => void>()) {
  const host = (next: readonly Route[]) => (
    <NavigationHost
      stack={next}
      renderScreen={(route, controls) => <Screen route={route} controls={controls} />}
      renderDialog={(route) => <Dialog route={route} />}
      onBack={onBack}
    />
  )
  const view = render(host(stack))
  return {
    onBack,
    rerender: (next: readonly Route[]) => {
      view.rerender(host(next))
    },
  }
}

function visibleHeadings(): string[] {
  return screen.queryAllByRole('heading', { level: 1 }).map((heading) => heading.textContent)
}

describe('NavigationHost', () => {
  beforeEach(() => {
    dialogMounts.clear()
  })

  it('shows only the top screen and keeps the ones below mounted', () => {
    renderHost([aRoute('main'), aRoute('day')])

    expect(visibleHeadings()).toEqual(['day'])
    expect(screen.getByRole('heading', { name: 'main', hidden: true })).toBeTruthy()
  })

  it('draws a dialog over the screen below it', () => {
    renderHost([aRoute('main'), aRoute('day'), aRoute('notes', 'delete_notes')])

    expect(visibleHeadings()).toEqual(['day'])
    expect(screen.getByRole('dialog', { name: 'notes' })).toBeTruthy()
  })

  it('draws the routes the other UIs show as sheets over the screen below them', () => {
    renderHost([aRoute('main'), aRoute('theme'), aRoute('app_language'), aRoute('contact_support')])

    expect(visibleHeadings()).toEqual(['main'])
    expect(screen.getByRole('dialog', { name: 'theme' })).toBeTruthy()
    expect(screen.getByRole('dialog', { name: 'app_language' })).toBeTruthy()
    expect(screen.getByRole('dialog', { name: 'contact_support' })).toBeTruthy()
  })

  it('keeps a sheet mounted but closed while a screen it opened covers it, and shows it again as it was', () => {
    const { rerender } = renderHost([aRoute('main'), aRoute('theme')])
    fireEvent.click(screen.getByRole('button', { name: 'Edit theme' }))

    rerender([aRoute('main'), aRoute('theme'), aRoute('warning', 'unsupported')])
    expect(screen.queryByRole('dialog', { name: 'theme' })).toBeNull()
    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Not available on the web yet')

    rerender([aRoute('main'), aRoute('theme')])

    expect(screen.getByRole('dialog', { name: 'theme' }).textContent).toContain('theme edited 1')
    expect(dialogMounts.get('theme')).toBe(1)
    expect(visibleHeadings()).toEqual(['main'])
  })

  it('draws the preference sheets over the screen below them', () => {
    renderHost([
      aRoute('main'),
      aRoute('bible_version'),
      aRoute('edit_plan_start_date'),
      aRoute('study_suggestion'),
      aRoute('reader_appearance'),
    ])

    expect(visibleHeadings()).toEqual(['main'])
    for (const kind of ['bible_version', 'edit_plan_start_date', 'study_suggestion', 'reader_appearance']) {
      expect(screen.getByRole('dialog', { name: kind })).toBeTruthy()
    }
  })

  it('draws the verse actions over the reader, which stays the screen on top', () => {
    const kinds = ['verse_selection', 'verse_note', 'delete_highlight_color', 'add_notes_free_warning']
    renderHost([aRoute('read'), ...kinds.map((kind) => aRoute(kind))])

    expect(visibleHeadings()).toEqual(['read'])
    expect(screen.getByText('read is on top')).toBeTruthy()
    for (const kind of kinds) {
      expect(screen.getByRole('dialog', { name: kind })).toBeTruthy()
    }
  })

  it('draws the share sheet and the image composer it opens over the screen below them', () => {
    renderHost([aRoute('main'), aRoute('share_verse'), aRoute('share_verse_image')])

    expect(visibleHeadings()).toEqual(['main'])
    for (const kind of ['share_verse', 'share_verse_image']) {
      expect(screen.getByRole('dialog', { name: kind })).toBeTruthy()
    }
  })

  it('keeps a screen as it was while another covers it', () => {
    const { rerender } = renderHost([aRoute('main')])
    fireEvent.click(screen.getByRole('button', { name: 'Open from main' }))

    rerender([aRoute('main'), aRoute('day')])
    rerender([aRoute('main')])

    expect(visibleHeadings()).toEqual(['main'])
    expect(screen.getByText('main clicked 1')).toBeTruthy()
  })

  it('gives the focus back to what opened the screen that was popped', () => {
    const { rerender } = renderHost([aRoute('main')])
    const opener = screen.getByRole('button', { name: 'Open from main' })
    opener.focus()

    rerender([aRoute('main'), aRoute('day')])
    expect(document.activeElement?.getAttribute('data-route-id')).toBe('day')
    rerender([aRoute('main')])

    expect(document.activeElement).toBe(opener)
  })

  it('hands a book to the main screen below it, which stays the screen that shows', () => {
    renderHost([aRoute('main'), aRoute('book', 'book_details')])

    const panel = screen.getByRole('region', { name: 'panel of main' })
    expect(within(panel).getByRole('heading', { level: 1, name: 'book' })).toBeTruthy()
    expect(visibleHeadings()).toEqual(['book', 'main'])
    expect(screen.getByText('main is on top')).toBeTruthy()
    expect(screen.getByText('book is on top')).toBeTruthy()
  })

  it('keeps the book and the main screen as they were while a screen covers them', () => {
    const { rerender } = renderHost([aRoute('main'), aRoute('book', 'book_details')])
    fireEvent.click(screen.getByRole('button', { name: 'Open from book' }))

    rerender([aRoute('main'), aRoute('book', 'book_details'), aRoute('read')])

    expect(visibleHeadings()).toEqual(['read'])
    expect(screen.getByText('book is covered')).toBeTruthy()
    expect(screen.getByText('main is covered')).toBeTruthy()

    rerender([aRoute('main'), aRoute('book', 'book_details')])

    expect(screen.getByText('book clicked 1')).toBeTruthy()
    expect(screen.getByText('book is on top')).toBeTruthy()
  })

  it('keeps the main screen where it was when a book opens and closes over it', () => {
    const { rerender } = renderHost([aRoute('main')])
    const opener = screen.getByRole('button', { name: 'Open from main' })
    opener.focus()
    fireEvent.click(opener)

    rerender([aRoute('main'), aRoute('book', 'book_details')])
    rerender([aRoute('main')])

    expect(screen.queryByRole('region', { name: 'panel of main' })).toBeNull()
    expect(screen.getByText('main clicked 1')).toBeTruthy()
    expect(document.activeElement).toBe(opener)
  })

  it('draws a dialog over an open book', () => {
    renderHost([aRoute('main'), aRoute('book', 'book_details'), aRoute('nudge', 'login_sync_nudge')])

    expect(screen.getByRole('dialog', { name: 'nudge' })).toBeTruthy()
    expect(screen.getByText('book is on top')).toBeTruthy()
  })

  it('draws a panel entry as a screen when no main screen is right below it to draw it', () => {
    renderHost([aRoute('main'), aRoute('day'), aRoute('book', 'book_details')])

    expect(visibleHeadings()).toEqual(['book'])
  })

  it('shows the placeholder for a route the web lacks, whose back pops the stack once', () => {
    const { onBack } = renderHost([aRoute('main'), aRoute('reader', 'unsupported')])

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Not available on the web yet')
    fireEvent.click(screen.getAllByRole('button', { name: 'Back' })[0] as HTMLElement)
    fireEvent.click(screen.getAllByRole('button', { name: 'Back' })[1] as HTMLElement)

    expect(onBack).toHaveBeenCalledOnce()
  })

  it('tells each screen whether it is on top, so its overlays close while covered', () => {
    const { rerender } = renderHost([aRoute('main')])

    rerender([aRoute('main'), aRoute('day'), aRoute('notes', 'delete_notes')])

    expect(screen.getByText('main is covered')).toBeTruthy()
    expect(screen.getByText('day is on top')).toBeTruthy()
  })
})
