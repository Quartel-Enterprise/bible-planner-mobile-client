import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ScreenIdContext, ScreenLabels, ScreenLabelsContext } from '@/navigation/screenPath'
import { aHero } from '@/features/study/testData'
import { ChapterStudyContent } from './ChapterStudyContent'
import type { ChapterStudyState } from './model'
import { aChapterStudyState, fakeChapterStudyEvents } from './testData'

const bookNames = new Map([
  ['JHN', 'John'],
  ['ROM', 'Romans'],
])

function renderContent(state: ChapterStudyState, events = fakeChapterStudyEvents(), onBack = vi.fn<() => void>()) {
  render(<ChapterStudyContent state={state} bookNames={bookNames} events={events} onBack={onBack} />)
  return { events, onBack }
}

describe('ChapterStudyContent', () => {
  it('names the study and its chapter in the heading while it loads', () => {
    renderContent(aChapterStudyState({ content: 'loading', study: null }))

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('AI study')
    expect(screen.getByText('John 3')).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.queryByRole('button', { name: 'Chat' })).toBeNull()
  })

  it("shows the study's shapes under its title until the first state", () => {
    render(<ChapterStudyContent state={null} bookNames={bookNames} events={null} onBack={vi.fn()} />)

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('AI study')
    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.queryByRole('button', { name: 'Chat' })).toBeNull()
  })

  it('goes back once, however many times the app asks', () => {
    const labels = new ScreenLabels()
    const onBack = vi.fn<() => void>()
    render(
      <ScreenLabelsContext value={labels}>
        <ScreenIdContext value="study">
          <ChapterStudyContent
            state={aChapterStudyState()}
            bookNames={bookNames}
            events={fakeChapterStudyEvents()}
            onBack={onBack}
          />
        </ScreenIdContext>
      </ScreenLabelsContext>,
    )

    labels.back('study')?.()
    labels.back('study')?.()

    expect(labels.snapshot().get('study')).toBe('AI study')
    expect(onBack).toHaveBeenCalledOnce()
  })

  it('generates from the hero', () => {
    const { events } = renderContent(aChapterStudyState({ content: 'not_generated', hero: aHero(), study: null }))

    expect(screen.getByRole('heading', { level: 2 }).textContent).toContain('Chapter study')
    fireEvent.click(screen.getByRole('button', { name: 'Generate' }))
    expect(events.handleGenerateClick).toHaveBeenCalledOnce()
  })

  it('names the chapter it reads while generating', () => {
    renderContent(aChapterStudyState({ content: 'generating', currentPhaseIndex: 2, study: null }))

    expect(screen.getByText('Reading John 3')).toBeTruthy()
    expect(screen.getByText('Gathering context and characters').closest('li')?.getAttribute('aria-current')).toBe(
      'step',
    )
  })

  it('retries a failed generation', () => {
    const { events } = renderContent(aChapterStudyState({ content: 'failed', isOffline: true, study: null }))

    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))
    expect(events.handleRetryClick).toHaveBeenCalledOnce()
  })

  it('shows every section of the loaded study', () => {
    renderContent(aChapterStudyState())

    for (const label of [
      'SUMMARY',
      'CONTEXT',
      'OUTLINE',
      'PEOPLE AND PLACES',
      'KEY VERSE · 3:16',
      'CROSS REFERENCES',
      'TO REFLECT ON',
    ]) {
      expect(screen.getByRole('heading', { name: label })).toBeTruthy()
    }
    expect(screen.getByText('For God so loved the world…')).toBeTruthy()
    expect(screen.getByText('John 3:16 · The gospel in one verse')).toBeTruthy()
    expect(screen.getByText('Nicodemus')).toBeTruthy()
    expect(screen.getByText('What does it mean to be born again?')).toBeTruthy()
    expect(screen.getByText(/AI-generated content/)).toBeTruthy()
  })

  it('sends the outline section, cross reference, share and chat clicks', () => {
    const { events } = renderContent(aChapterStudyState())

    fireEvent.click(screen.getByRole('button', { name: /God so loved the world/ }))
    fireEvent.click(screen.getByRole('button', { name: 'Romans 5:8' }))
    fireEvent.click(screen.getByRole('button', { name: 'Share' }))
    fireEvent.click(screen.getByRole('button', { name: 'Chat' }))

    expect(events.handleOutlineSectionClick).toHaveBeenCalledWith(1)
    expect(events.handleCrossReferenceClick).toHaveBeenCalledWith(0)
    expect(events.handleShareKeyVerseClick).toHaveBeenCalledOnce()
    expect(events.handleAskAiClick).toHaveBeenCalledOnce()
  })

  it('offers no chat before the study loads', () => {
    renderContent(
      aChapterStudyState({
        study: undefined,
        content: 'failed',
      }),
    )

    expect(screen.queryByRole('button', { name: 'Chat' })).toBeNull()
  })

  it('leaves out the sections the study has nothing for', () => {
    renderContent(
      aChapterStudyState({
        study: {
          summary: 'Summary',
          context: 'Context',
          outline: [],
          peopleAndPlaces: [],
          keyVerse: null,
          crossReferences: [],
          reflectionQuestions: [],
        },
      }),
    )

    expect(screen.getAllByRole('heading', { level: 2 }).map((heading) => heading.textContent)).toEqual([
      'SUMMARY',
      'CONTEXT',
    ])
  })
})
