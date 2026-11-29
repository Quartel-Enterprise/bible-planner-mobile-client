import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { ReadContent } from './ReadContent'
import type { ReadState } from './model'
import { aChapter, aMissingChapter, aState, aVerse, bookNames, fakeEvents, someSettings } from './testData'

function renderContent(state: ReadState, events = fakeEvents(), isTopScreen = true) {
  const view = render(
    <ScreenVisibilityContext value={isTopScreen}>
      <ReadContent state={state} bookNames={bookNames} events={events} />
    </ScreenVisibilityContext>,
  )
  const rerender = (next: ReadState) => {
    view.rerender(
      <ScreenVisibilityContext value={isTopScreen}>
        <ReadContent state={next} bookNames={bookNames} events={events} />
      </ScreenVisibilityContext>,
    )
  }
  return { events, ...view, rerender }
}

function bottomBar(): HTMLElement {
  return screen.getByRole('navigation')
}

describe('ReadContent', () => {
  describe('header', () => {
    it('titles the screen by the chapter and goes back through the ViewModel', () => {
      const { events } = renderContent(aState())

      expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Genesis 1')
      fireEvent.click(screen.getByRole('button', { name: 'Back' }))
      expect(events.handleBackClick).toHaveBeenCalledOnce()
    })

    it('opens the appearance, the chapter study and the Bible versions', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByRole('button', { name: 'Reading appearance' }))
      fireEvent.click(screen.getByRole('button', { name: 'Study' }))
      fireEvent.click(screen.getByRole('button', { name: 'Change Bible Version, KJV' }))

      expect(events.handleAppearanceClick).toHaveBeenCalledOnce()
      expect(events.handleChapterStudyClick).toHaveBeenCalledWith('GEN', 1, false)
      expect(events.handleBibleVersionClick).toHaveBeenCalledOnce()
    })

    it('shows the version loading and the study opening as busy', () => {
      renderContent(aState({ versionAbbreviation: null, isOpeningChapterStudy: true }))

      expect(screen.getByRole('button', { name: 'Change Bible Version' }).textContent).toBe('')
      const study = screen.getByRole<HTMLButtonElement>('button', { name: 'Study' })
      expect(study.disabled).toBe(true)
      expect(study.getAttribute('aria-busy')).toBe('true')
    })

    it('reports the chapter at the top of the text, the route one before the page scrolls', () => {
      const { events } = renderContent(aState())

      expect(events.handleVisibleChapterChange).toHaveBeenCalledWith('GEN', 1)
    })
  })

  describe('text', () => {
    it('shows each verse with its number and heading under the chapter header', () => {
      renderContent(aState())

      const chapter = screen.getByRole('region', { name: 'Genesis 1' })
      expect(within(chapter).getByRole('heading', { level: 2 }).textContent).toContain('Genesis 1')
      expect(within(chapter).getByRole('heading', { level: 3 }).textContent).toBe('The Creation')
      expect(within(chapter).getByText('In the beginning God created the heavens and the earth.')).toBeTruthy()
      expect(within(chapter).getByText('The earth was without form.')).toBeTruthy()
      expect(within(chapter).getByText('2').tagName).toBe('SUP')
    })

    it('draws the text at the reader settings font size and font', () => {
      renderContent(aState({ settings: someSettings({ fontSize: 20, font: 'SYSTEM' }) }))

      const verse = screen.getByText('The earth was without form.')
      const text = verse.closest<HTMLElement>('div[style]')
      expect(text?.style.fontSize).toBe('20px')
      expect(text?.style.fontFamily).toContain('sans-serif')
    })

    it('marks a highlighted verse and says so to screen readers', () => {
      renderContent(
        aState({ chapters: [aChapter({ verses: [aVerse({ highlight: 'yellow', text: 'Let there be light' })] })] }),
      )

      const text = screen.getByText('Let there be light')
      expect(text.style.backgroundColor).not.toBe('')
      expect(screen.getByText('(Highlighted)')).toBeTruthy()
    })

    it('selects a verse on a click, Enter or Space, and marks the selected ones', () => {
      const chapter = aChapter({
        verses: [aVerse({ number: 1, text: 'First' }), aVerse({ number: 2, text: 'Second', isSelected: true })],
      })
      const { events } = renderContent(aState({ chapters: [chapter] }))

      const first = screen.getByRole('button', { name: '1 First', pressed: false })
      const second = screen.getByRole('button', { name: '2 Second', pressed: true })
      expect(screen.getByText('Second').className).toContain('decoration-dotted')
      fireEvent.click(first)
      fireEvent.keyDown(second, { key: 'Enter' })
      fireEvent.keyDown(first, { key: ' ' })
      fireEvent.keyDown(first, { key: 'a' })

      expect(events.handleVerseClick.mock.calls).toEqual([
        ['GEN', 1, 1],
        ['GEN', 1, 2],
        ['GEN', 1, 1],
      ])
    })

    it('leaves the selection alone on a click that ends selecting text', () => {
      const { events } = renderContent(aState())
      const verse = screen.getByText('The earth was without form.')
      const range = document.createRange()
      range.selectNodeContents(verse)
      window.getSelection()?.addRange(range)

      fireEvent.click(verse)

      expect(events.handleVerseClick).not.toHaveBeenCalled()
      window.getSelection()?.removeAllRanges()
    })

    it('takes back the first click of a double-click that selects a word', () => {
      const { events } = renderContent(aState())
      const verse = screen.getByText('The earth was without form.')

      fireEvent.click(verse, { detail: 1 })
      fireEvent.click(verse, { detail: 2 })
      fireEvent.click(verse, { detail: 3 })

      expect(events.handleVerseClick.mock.calls).toEqual([
        ['GEN', 1, 2],
        ['GEN', 1, 2],
      ])
    })

    it('sends nothing on a double-click after a click that ended selecting text', () => {
      const { events } = renderContent(aState())
      const verse = screen.getByText('The earth was without form.')
      const range = document.createRange()
      range.selectNodeContents(verse)
      window.getSelection()?.addRange(range)

      fireEvent.click(verse, { detail: 1 })
      fireEvent.click(verse, { detail: 2 })

      expect(events.handleVerseClick).not.toHaveBeenCalled()
      window.getSelection()?.removeAllRanges()
    })

    it('opens a note from its icon, unless the settings hide the icons', () => {
      const chapter = aChapter({ verses: [aVerse({ number: 1 }), aVerse({ number: 2, hasNoteIcon: true })] })
      const { events, rerender } = renderContent(aState({ chapters: [chapter] }))

      fireEvent.click(screen.getByRole('button', { name: 'Open note' }))
      expect(events.handleNoteClick).toHaveBeenCalledWith('GEN', 1, 2)

      rerender(aState({ chapters: [chapter], settings: someSettings({ isNoteIconEnabled: false }) }))
      expect(screen.queryByRole('button', { name: 'Open note' })).toBeNull()
    })

    it('opens the study of the chapter from the card at its end', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByRole('button', { name: /Study this chapter/ }))

      expect(events.handleChapterStudyClick).toHaveBeenCalledWith('GEN', 1, true)
    })
  })

  describe('bottom bar', () => {
    it('marks the chapter read and moves to the chapters around it', () => {
      const { events } = renderContent(aState({ previous: { bookId: 'RUT', chapterNumber: 4 } }))

      fireEvent.click(within(bottomBar()).getByRole('button', { name: 'Mark as Read' }))
      fireEvent.click(within(bottomBar()).getByRole('button', { name: 'Previous, Ruth 4' }))
      fireEvent.click(within(bottomBar()).getByRole('button', { name: 'Next, Genesis 2' }))

      expect(events.handleReadToggle).toHaveBeenCalledOnce()
      expect(events.handlePreviousClick).toHaveBeenCalledOnce()
      expect(events.handleNextClick).toHaveBeenCalledOnce()
    })

    it('shows a read chapter as pressed and turns off a missing neighbor', () => {
      renderContent(aState({ isChapterRead: true, next: null }))

      expect(within(bottomBar()).getByRole('button', { name: 'Read' }).getAttribute('aria-pressed')).toBe('true')
      expect(within(bottomBar()).getByRole<HTMLButtonElement>('button', { name: 'Previous' }).disabled).toBe(true)
      expect(within(bottomBar()).getByRole<HTMLButtonElement>('button', { name: 'Next' }).disabled).toBe(true)
    })
  })

  describe('vertical reading', () => {
    const verticalState = aState({
      chapters: [aChapter(), aChapter({ chapterNumber: 2, isRead: true })],
      settings: someSettings({ isVerticalReadingEnabled: true }),
    })

    it('ends each chapter with its own read button and study card instead of the bottom bar', () => {
      const { events } = renderContent(verticalState)

      expect(screen.queryByRole('navigation')).toBeNull()
      const second = screen.getByRole('region', { name: 'Genesis 2' })
      fireEvent.click(within(second).getByRole('button', { name: 'Read' }))
      expect(events.handleChapterReadToggle).toHaveBeenCalledWith('GEN', 2)
      expect(within(second).getByText('Genesis 2 · Summary, context and reflections · AI')).toBeTruthy()
    })

    it('keeps naming the chapters it drew when the chapter before is added above them', () => {
      const second = aChapter({ chapterNumber: 2 })
      const { events, rerender } = renderContent({ ...verticalState, chapterNumber: 2, chapters: [second] })

      rerender({ ...verticalState, chapterNumber: 2, chapters: [aChapter(), second] })
      fireEvent.click(
        within(screen.getByRole('region', { name: 'Genesis 2' })).getByRole('button', { name: 'Mark as Read' }),
      )

      expect(events.handleVisibleChapterChange.mock.calls).toEqual([['GEN', 2]])
      expect(events.handleChapterReadToggle).toHaveBeenCalledWith('GEN', 2)
    })

    it('shows a status while the chapter before or after loads', () => {
      renderContent({ ...verticalState, isLoadingNextChapter: true })

      expect(screen.getByRole('status').textContent).toBe('Loading')
    })
  })

  describe('reaching the ends', () => {
    let observers: { callback: IntersectionObserverCallback; elements: Element[] }[] = []

    afterEach(() => {
      vi.unstubAllGlobals()
      observers = []
    })

    function stubIntersectionObserver() {
      vi.stubGlobal(
        'IntersectionObserver',
        class {
          private readonly record: { callback: IntersectionObserverCallback; elements: Element[] }
          constructor(callback: IntersectionObserverCallback) {
            this.record = { callback, elements: [] }
            observers.push(this.record)
          }
          observe(element: Element) {
            this.record.elements.push(element)
          }
          disconnect() {
            this.record.elements = []
          }
        },
      )
    }

    function showEdges() {
      act(() => {
        for (const { callback, elements } of observers) {
          const entries = elements
            .filter((element) => !(element as HTMLElement).dataset.chapterKey)
            .map((target) => ({ target, isIntersecting: true }) as unknown as IntersectionObserverEntry)
          if (entries.length > 0) callback(entries, {} as IntersectionObserver)
        }
      })
    }

    it('asks for the chapters around once the text reaches its ends in vertical reading', () => {
      stubIntersectionObserver()
      const { events } = renderContent(aState({ settings: someSettings({ isVerticalReadingEnabled: true }) }))

      showEdges()

      expect(events.handleReachedStart).toHaveBeenCalledOnce()
      expect(events.handleReachedEnd).toHaveBeenCalledOnce()
    })

    it('never asks for more chapters in paged reading or while covered', () => {
      stubIntersectionObserver()
      const paged = renderContent(aState())
      showEdges()
      paged.unmount()
      const covered = renderContent(
        aState({ settings: someSettings({ isVerticalReadingEnabled: true }) }),
        fakeEvents(),
        false,
      )
      showEdges()

      expect(paged.events.handleReachedEnd).not.toHaveBeenCalled()
      expect(covered.events.handleReachedEnd).not.toHaveBeenCalled()
      expect(covered.events.handleReachedStart).not.toHaveBeenCalled()
    })
  })

  describe('verse focus', () => {
    it('scrolls to the first focused verse once the text is there, then reports it shown', () => {
      const scrollIntoView = vi.spyOn(Element.prototype, 'scrollIntoView')
      const focus = { bookId: 'GEN', chapterNumber: 1, verseNumbers: [2] }
      const { events, rerender } = renderContent(aState({ content: 'loading', chapters: [], verseFocus: focus }))
      expect(events.handleVerseFocusShown).not.toHaveBeenCalled()

      rerender(aState({ verseFocus: focus }))

      expect(scrollIntoView.mock.contexts.at(-1)).toBe(document.getElementById('verse-GEN-1-2'))
      expect(events.handleVerseFocusShown).toHaveBeenCalledOnce()
    })

    it('waits until the screen is on top', () => {
      const { events } = renderContent(
        aState({ verseFocus: { bookId: 'GEN', chapterNumber: 1, verseNumbers: [1] } }),
        fakeEvents(),
        false,
      )

      expect(events.handleVerseFocusShown).not.toHaveBeenCalled()
    })
  })

  describe('loading and errors', () => {
    it('shows a loading status with the bottom bar while the chapter loads', () => {
      renderContent(aState({ content: 'loading', chapters: [] }))

      expect(screen.getByRole('status').textContent).toBe('Loading')
      expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Genesis 1')
      expect(within(bottomBar()).getByRole('button', { name: 'Mark as Read' })).toBeTruthy()
    })

    it('retries an unknown error', () => {
      const { events } = renderContent(aState({ content: 'unknown_error', chapters: [] }))

      expect(screen.getByText('An unknown error occurred.')).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: 'Retry' }))
      expect(events.handleRetryClick).toHaveBeenCalledOnce()
    })

    it('offers to download a chapter missing from the selected version, or to manage the versions', () => {
      const { events } = renderContent(
        aState({
          content: 'chapter_not_found',
          chapters: [],
          missingChapter: aMissingChapter({ versionSizeInBytes: 5 * 1024 * 1024 }),
        }),
      )

      expect(
        screen.getByText("You haven't downloaded “Genesis 1” in the “King James Version” version yet."),
      ).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: 'Download (5.0 MB)' }))
      fireEvent.click(screen.getByRole('button', { name: 'Manage Bible Versions' }))
      expect(events.handleDownloadClick).toHaveBeenCalledOnce()
      expect(events.handleBibleVersionClick).toHaveBeenCalledOnce()
    })

    it('shows a download in progress without a button, and a paused one with resume', () => {
      const downloading = aMissingChapter({ downloadStatus: 'downloading', progress: 0.42 })
      const { rerender } = renderContent(
        aState({ content: 'chapter_not_found', chapters: [], missingChapter: downloading }),
      )

      expect(screen.getByRole('progressbar', { name: 'Downloading 42%' })).toBeTruthy()
      expect(screen.queryByRole('button', { name: /Download/ })).toBeNull()

      rerender(
        aState({
          content: 'chapter_not_found',
          chapters: [],
          missingChapter: { ...downloading, downloadStatus: 'paused' },
        }),
      )
      expect(screen.getByText('Paused 42%')).toBeTruthy()
      expect(screen.getByRole('button', { name: 'Resume download' })).toBeTruthy()
    })
  })
})
