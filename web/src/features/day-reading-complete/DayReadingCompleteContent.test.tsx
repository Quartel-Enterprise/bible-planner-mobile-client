import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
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
  render(<DayReadingCompleteContent state={state} bookNames={bookNames} events={events} />)
  return events
}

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

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <DayReadingCompleteContent state={aState()} bookNames={bookNames} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('button', { name: 'Generar Estudio del Día' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'No Mostrar de Nuevo' })).toBeTruthy()
  })
})
