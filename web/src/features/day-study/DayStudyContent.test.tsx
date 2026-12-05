import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ScreenIdContext, ScreenLabels, ScreenLabelsContext } from '@/navigation/screenPath'
import { aHero } from '@/features/study/testData'
import { DayStudyContent } from './DayStudyContent'
import type { DayStudy, DayStudyEvents, DayStudyState } from './model'

function fakeEvents() {
  return {
    handleCardClick: vi.fn<() => void>(),
    handleRetryClick: vi.fn<() => void>(),
    handleAskAiClick: vi.fn<() => void>(),
  } satisfies DayStudyEvents
}

const study: DayStudy = {
  passageLabel: 'Genesis 1-2',
  overview: 'Creation.',
  chapterSummaries: [
    { title: 'Genesis 1', body: 'The six days.' },
    { title: 'Genesis 2', body: 'The garden.' },
  ],
  takeaways: ['God creates with purpose'],
  contextBody: 'Written for Israel.',
  facts: [{ label: 'Author', value: 'Moses' }],
  questions: [{ title: 'Why six days?', body: 'A pattern for the week.' }],
}

function aState(overrides: Partial<DayStudyState> = {}): DayStudyState {
  return {
    passageLabel: 'Genesis 1-2',
    content: 'loaded',
    hero: null,
    currentPhaseIndex: 0,
    isOffline: false,
    study,
    shouldAutoOpen: false,
    ...overrides,
  }
}

function renderContent(state: DayStudyState, events = fakeEvents()) {
  const view = render(<DayStudyContent state={state} events={events} onBack={vi.fn()} />)
  return { events, view }
}

describe('DayStudyContent', () => {
  it('names the study and the day passages in the header', () => {
    renderContent(aState({ content: 'loading', study: null }))

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Daily study')
    expect(screen.getByText('Genesis 1-2')).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it("shows the study's shapes under its title until the first state", () => {
    render(<DayStudyContent state={null} events={null} onBack={vi.fn()} />)

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Daily study')
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('goes back once, however many times the app asks', () => {
    const labels = new ScreenLabels()
    const onBack = vi.fn<() => void>()
    render(
      <ScreenLabelsContext value={labels}>
        <ScreenIdContext value="study">
          <DayStudyContent state={aState()} events={fakeEvents()} onBack={onBack} />
        </ScreenIdContext>
      </ScreenLabelsContext>,
    )

    labels.back('study')?.()
    labels.back('study')?.()

    expect(labels.snapshot().get('study')).toBe('Daily study')
    expect(onBack).toHaveBeenCalledOnce()
  })

  it('generates from the hero', () => {
    const { events } = renderContent(aState({ content: 'hero', hero: aHero(), study: null }))

    fireEvent.click(screen.getByRole('button', { name: 'Generate' }))
    expect(events.handleCardClick).toHaveBeenCalledOnce()
  })

  it('opens a study generated earlier on its own, once', () => {
    const hero = aHero({ badge: 'generated', subtitle: 'view', button: 'view' })
    const { events, view } = renderContent(aState({ content: 'hero', hero, study: null, shouldAutoOpen: true }))

    view.rerender(
      <DayStudyContent
        state={aState({ content: 'hero', hero: { ...hero, isStarting: true }, study: null, shouldAutoOpen: true })}
        events={events}
        onBack={vi.fn()}
      />,
    )

    expect(screen.getByText("Overview of this day's passages")).toBeTruthy()
    expect(events.handleCardClick).toHaveBeenCalledOnce()
  })

  it('does not open a study on its own otherwise', () => {
    const { events } = renderContent(aState({ content: 'hero', hero: aHero(), study: null }))

    expect(events.handleCardClick).not.toHaveBeenCalled()
  })

  it("shows the day's phases while generating", () => {
    renderContent(aState({ content: 'generating', currentPhaseIndex: 4, study: null }))

    expect(within(screen.getByRole('main')).getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      "Reading today's passages",
      'Summarizing each chapter',
      'Gathering the historical context',
      'Raising common questions',
    ])
    expect(screen.queryByRole('listitem', { current: 'step' })).toBeNull()
  })

  it('retries a failed generation', () => {
    const { events } = renderContent(aState({ content: 'failed', study: null }))

    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))
    expect(events.handleRetryClick).toHaveBeenCalledOnce()
  })

  it('shows the summary first, with the first chapter open', () => {
    renderContent(aState())

    expect(screen.getByRole('tab', { name: 'Summary' }).getAttribute('aria-selected')).toBe('true')
    expect(screen.getByText('Creation.')).toBeTruthy()
    expect(screen.getByText('The six days.')).toBeTruthy()
    expect(screen.queryByText('The garden.')).toBeNull()
    expect(screen.getByText('God creates with purpose')).toBeTruthy()
  })

  it('switches to the context and the questions, which ask the AI', () => {
    const { events } = renderContent(aState())

    fireEvent.mouseDown(screen.getByRole('tab', { name: 'Context' }), { button: 0 })
    expect(screen.getByText('Historical context')).toBeTruthy()
    expect(screen.getByText('Moses')).toBeTruthy()

    fireEvent.mouseDown(screen.getByRole('tab', { name: 'Questions' }), { button: 0 })
    fireEvent.click(screen.getByRole('button', { name: 'Why six days?' }))
    expect(screen.getByText('A pattern for the week.')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /Ask about this reading/ }))
    expect(events.handleAskAiClick).toHaveBeenCalledOnce()
  })
})
