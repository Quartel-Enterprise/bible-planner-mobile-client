import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { DayReadingCompleteContent } from './DayReadingCompleteContent'
import type { DayReadingCompleteEvents, DayReadingCompleteState } from './model'

function fakeEvents() {
  return {
    handleCtaClick: vi.fn<(readingLabel: string) => void>(),
    handleDismiss: vi.fn<() => void>(),
    handleNeverShowAgain: vi.fn<() => void>(),
  } satisfies DayReadingCompleteEvents
}

function aState(overrides: Partial<DayReadingCompleteState> = {}): DayReadingCompleteState {
  return {
    timing: 'on_time',
    plannedReadDate: '2026-03-03',
    passages: [
      { bookId: 'GEN', chapterRanges: '1-2' },
      { bookId: 'MRK', chapterRanges: '1' },
    ],
    chapterCount: 3,
    cta: { kind: 'free_with_quota', remaining: 2, limit: 3, isRewardedUnlockOffered: false },
    ...overrides,
  }
}

const bookNames = new Map([
  ['GEN', 'Genesis'],
  ['MRK', 'Mark'],
])

function renderContent(state: DayReadingCompleteState | null, events = fakeEvents()) {
  render(<DayReadingCompleteContent state={state} bookNames={bookNames} offlineNoticeCount={0} events={events} />)
  return events
}

interface SheetProps {
  names?: typeof bookNames | null
  offlineNoticeCount?: number
  isTop?: boolean
}

/** The sheet with the props a test changes between renders, so it can rerender it. */
function sheet(
  events: DayReadingCompleteEvents,
  { names = bookNames, offlineNoticeCount = 0, isTop = true }: SheetProps = {},
) {
  return (
    <ScreenVisibilityContext value={isTop}>
      <DayReadingCompleteContent
        state={aState()}
        bookNames={names}
        offlineNoticeCount={offlineNoticeCount}
        events={events}
      />
    </ScreenVisibilityContext>
  )
}

const generate = { name: 'Generate Today’s Study' }

describe('DayReadingCompleteContent', () => {
  it('shows a loading status until the day loads', () => {
    renderContent(null)

    expect(screen.getByRole('dialog').textContent).toContain('Loading')
  })

  it('congratulates on the day’s passages and offers its study', () => {
    renderContent(aState())

    const dialog = screen.getByRole('dialog', { name: 'You finished Genesis 1-2, Mark 1' })
    expect(dialog.textContent).toContain('TODAY’S READING COMPLETE')
    expect(dialog.textContent).toContain('Genesis 1-2, Mark 1 · summary, context and reflections for the 3 chapters')
    expect(dialog.textContent).toContain('2 of 3 free analyses left · generating uses 1')
  })

  it('generates the study with the day’s reading label', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Generate Today’s Study' }))

    expect(events.handleCtaClick).toHaveBeenCalledWith('Genesis 1-2, Mark 1')
  })

  it('waits for the study’s plan before offering the button', () => {
    renderContent(aState({ cta: null }))

    expect(screen.queryByRole('button', { name: /Study/ })).toBeNull()
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('words an overdue day by its planned date', () => {
    renderContent(aState({ timing: 'overdue', cta: { kind: 'pro', remaining: 0, limit: 0, isRewardedUnlockOffered: false } }))

    expect(screen.getByRole('dialog', { name: 'You caught up on March 3' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'View That Day’s Study' })).toBeTruthy()
  })

  it('closes once, from its button or Escape', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('turns the suggestion off, then takes no close', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Don’t Show Again' }))
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))

    expect(events.handleNeverShowAgain).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('waits for the book names before offering the study, so its label isn’t made of BookIds', () => {
    const events = fakeEvents()
    const { rerender } = render(sheet(events, { names: null }))

    const button = screen.getByRole<HTMLButtonElement>('button', generate)
    expect(button.disabled).toBe(true)
    fireEvent.click(button)
    expect(events.handleCtaClick).not.toHaveBeenCalled()

    rerender(sheet(events))
    fireEvent.click(screen.getByRole('button', generate))
    expect(events.handleCtaClick).toHaveBeenCalledWith('Genesis 1-2, Mark 1')
  })

  it('offers the study with the books by id when the names fail to load', () => {
    const events = fakeEvents()
    render(sheet(events, { names: new Map() }))

    const button = screen.getByRole<HTMLButtonElement>('button', generate)
    expect(button.disabled).toBe(false)
    fireEvent.click(button)
    expect(events.handleCtaClick).toHaveBeenCalledExactlyOnceWith('GEN 1-2, MRK 1')
  })

  it('handles one study click at a time, taking no close meanwhile', () => {
    const events = fakeEvents()
    render(sheet(events))

    fireEvent.click(screen.getByRole('button', generate))
    fireEvent.click(screen.getByRole('button', generate))
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Don’t Show Again' }))

    expect(events.handleCtaClick).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
    expect(events.handleNeverShowAgain).not.toHaveBeenCalled()
  })

  it('lets the study be clicked again, and the sheet close, once the ViewModel reports it is offline', () => {
    const events = fakeEvents()
    const { rerender } = render(sheet(events))
    fireEvent.click(screen.getByRole('button', generate))

    rerender(sheet(events, { offlineNoticeCount: 1 }))
    fireEvent.click(screen.getByRole('button', generate))
    rerender(sheet(events, { offlineNoticeCount: 2 }))
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))

    expect(events.handleCtaClick).toHaveBeenCalledTimes(2)
    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('lets the study be clicked again once what it opened over the sheet closes', () => {
    const events = fakeEvents()
    const { rerender } = render(sheet(events))
    fireEvent.click(screen.getByRole('button', generate))

    rerender(sheet(events, { isTop: false }))
    rerender(sheet(events))
    fireEvent.click(screen.getByRole('button', generate))

    expect(events.handleCtaClick).toHaveBeenCalledTimes(2)
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <DayReadingCompleteContent
          state={aState()}
          bookNames={bookNames}
          offlineNoticeCount={0}
          events={fakeEvents()}
        />
      </I18nProvider>,
    )

    expect(screen.getByRole('button', { name: 'Generar Estudio del Día' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'No Mostrar de Nuevo' })).toBeTruthy()
  })
})
