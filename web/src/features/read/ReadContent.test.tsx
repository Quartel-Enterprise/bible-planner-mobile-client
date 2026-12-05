import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ScreenIdContext, ScreenLabels, ScreenLabelsContext, ScreenPathContext } from '@/navigation/screenPath'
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

/** The row of actions over the text, which the tablet and the desktop show; the phone's bar comes after the text. */
function actions(): { row: HTMLElement; phoneBar: HTMLElement } {
  const [row, phoneBar] = screen.getAllByRole('toolbar', { name: 'Reading actions' })
  if (!row || !phoneBar) throw new Error('Expected the row of actions and the phone bar')
  return { row, phoneBar }
}

function chapterLinks(): HTMLElement {
  return screen.getByRole('navigation', { name: 'Chapters' })
}

describe('ReadContent', () => {
  describe('header', () => {
    it('titles the screen by the chapter, in its breadcrumb too', () => {
      renderContent(aState())

      expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Genesis 1')
      const breadcrumb = screen.getByRole('navigation', { name: 'You are here' })
      expect(within(breadcrumb).getByText('Genesis 1').getAttribute('aria-current')).toBe('page')
    })

    it('names itself for the study opened from it, and leaves the app its back event', () => {
      const events = fakeEvents()
      const labels = new ScreenLabels()
      labels.set('day', 'Day 12')
      const popTo = vi.fn<(id: string) => void>()
      render(
        <ScreenLabelsContext value={labels}>
          <ScreenPathContext value={{ ids: ['main', 'day', 'read'], labels, popTo }}>
            <ScreenIdContext value="read">
              <ReadContent state={aState()} bookNames={bookNames} events={events} />
            </ScreenIdContext>
          </ScreenPathContext>
        </ScreenLabelsContext>,
      )

      fireEvent.click(screen.getByRole('button', { name: 'Day 12' }))
      labels.back('read')?.()

      expect(popTo).toHaveBeenCalledWith('day')
      expect(events.handleBackClick).toHaveBeenCalledOnce()
      expect(labels.snapshot().get('read')).toBe('Genesis 1')
    })

    it('opens the appearance, the chapter study and the Bible versions from the row and from the phone bar', () => {
      const { events } = renderContent(aState())

      for (const toolbar of Object.values(actions())) {
        fireEvent.click(within(toolbar).getByRole('button', { name: 'Reading appearance' }))
        fireEvent.click(within(toolbar).getByRole('button', { name: 'Study' }))
        fireEvent.click(within(toolbar).getByRole('button', { name: 'Change Bible Version, KJV' }))
      }

      expect(events.handleAppearanceClick).toHaveBeenCalledTimes(2)
      expect(events.handleChapterStudyClick.mock.calls).toEqual([
        ['GEN', 1, false],
        ['GEN', 1, false],
      ])
      expect(events.handleBibleVersionClick).toHaveBeenCalledTimes(2)
    })

    it('reports the More options menu when it opens and the option picked from it', () => {
      const { events } = renderContent(aState())
      const open = () => {
        fireEvent.keyDown(screen.getByRole('button', { name: 'More options' }), { key: 'Enter' })
      }

      open()
      expect(events.handleMoreOptionsClick).toHaveBeenCalledOnce()
      const menu = screen.getByRole('menu')
      expect(Array.from(menu.children, (item) => item.textContent)).toEqual([
        'Annotations',
        'Manage Bible Versions',
        'Vertical reading',
      ])
      fireEvent.click(screen.getByRole('menuitem', { name: 'Annotations' }))
      open()
      fireEvent.click(screen.getByRole('menuitem', { name: 'Manage Bible Versions' }))
      open()
      fireEvent.click(screen.getByRole('menuitemcheckbox', { name: 'Vertical reading' }))

      expect(events.handleMoreOptionSelect.mock.calls).toEqual([
        ['annotations'],
        ['bible_versions'],
        ['vertical_reading'],
      ])
      expect(events.handleMoreOptionsClick).toHaveBeenCalledTimes(3)
    })

    it('checks the vertical reading option while the setting is on', () => {
      const { rerender } = renderContent(aState())
      const isChecked = () => {
        fireEvent.keyDown(screen.getByRole('button', { name: 'More options' }), { key: 'Enter' })
        const checked = screen.getByRole('menuitemcheckbox', { name: 'Vertical reading' }).getAttribute('aria-checked')
        fireEvent.keyDown(screen.getByRole('menu'), { key: 'Escape' })
        return checked
      }

      expect(isChecked()).toBe('false')
      rerender(aState({ settings: someSettings({ isVerticalReadingEnabled: true }) }))
      expect(isChecked()).toBe('true')
    })

    it('draws the study tonal, between the filled read button and the outlined controls', () => {
      renderContent(aState())

      for (const toolbar of Object.values(actions())) {
        const classes = (name: string) => within(toolbar).getByRole('button', { name }).className.split(' ')
        expect(classes('Study')).toEqual(expect.arrayContaining(['bg-primary/12', 'text-primary']))
        expect(classes('Mark as Read')).toContain('bg-primary')
        expect(classes('Reading appearance')).toContain('border')
      }
    })

    it('keeps the study tonal beside the gray, pressed button of a read chapter', () => {
      renderContent(aState({ isChapterRead: true }))

      for (const toolbar of Object.values(actions())) {
        const classes = (name: string) => within(toolbar).getByRole('button', { name }).className.split(' ')
        expect(classes('Study')).toEqual(expect.arrayContaining(['bg-primary/12', 'text-primary']))
        expect(classes('Read')).toContain('bg-secondary')
        expect(classes('Read')).not.toContain('bg-primary')
      }
    })

    it('shows the row from the tablet up and the bar on a phone only', () => {
      renderContent(aState())

      const { row, phoneBar } = actions()
      expect(row.className.split(' ')).toContain('max-md:hidden')
      expect(phoneBar.className.split(' ')).toContain('md:hidden')
    })

    it("reserves the phone bar's height for the snackbar while the reader is mounted", () => {
      const { unmount } = renderContent(aState())

      expect(document.documentElement.style.getPropertyValue('--reader-bar-height')).toBe('0px')
      unmount()
      expect(document.documentElement.style.getPropertyValue('--reader-bar-height')).toBe('')
    })

    it('shows the version loading and the study opening as busy', () => {
      renderContent(aState({ versionAbbreviation: null, isOpeningChapterStudy: true }))

      const { row } = actions()
      expect(within(row).getByRole('button', { name: 'Change Bible Version' }).textContent).toBe('')
      const study = within(row).getByRole<HTMLButtonElement>('button', { name: 'Study' })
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
      // Why: addRange is ignored while the selection holds a range, and focusing a control leaves a collapsed one.
      window.getSelection()?.removeAllRanges()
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
      // Why: addRange is ignored while the selection holds a range, and focusing a control leaves a collapsed one.
      window.getSelection()?.removeAllRanges()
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

    it('says what the study costs on the card of the chapter the badge is for', () => {
      const chapters = [aChapter(), aChapter({ chapterNumber: 2 })]
      const settings = someSettings({ isVerticalReadingEnabled: true })
      const { rerender } = renderContent(
        aState({ chapters, settings, studyBadges: [{ bookId: 'GEN', chapterNumber: 2, kind: 'free', freeLeft: 3 }] }),
      )

      const second = screen.getByRole('region', { name: 'Genesis 2' })
      expect(within(second).getByText('3 free')).toBeTruthy()
      expect(within(screen.getByRole('region', { name: 'Genesis 1' })).queryByText('3 free')).toBeNull()
      rerender(
        aState({ chapters, settings, studyBadges: [{ bookId: 'GEN', chapterNumber: 2, kind: 'pro', freeLeft: 0 }] }),
      )
      expect(within(second).getByText('PRO')).toBeTruthy()
      rerender(
        aState({
          chapters,
          settings,
          studyBadges: [{ bookId: 'GEN', chapterNumber: 2, kind: 'generated', freeLeft: 0 }],
        }),
      )
      expect(within(second).getByText('Generated')).toBeTruthy()
      rerender(aState({ chapters, settings, studyBadges: [] }))
      expect(within(second).queryByText('Generated')).toBeNull()
    })

    it('keeps a badge on every chapter of vertical reading that has one', () => {
      const chapters = [aChapter(), aChapter({ chapterNumber: 2 }), aChapter({ chapterNumber: 3 })]
      renderContent(
        aState({
          chapters,
          settings: someSettings({ isVerticalReadingEnabled: true }),
          studyBadges: [
            { bookId: 'GEN', chapterNumber: 1, kind: 'generated', freeLeft: 0 },
            { bookId: 'GEN', chapterNumber: 2, kind: 'free', freeLeft: 2 },
          ],
        }),
      )

      expect(within(screen.getByRole('region', { name: 'Genesis 1' })).getByText('Generated')).toBeTruthy()
      expect(within(screen.getByRole('region', { name: 'Genesis 2' })).getByText('2 free')).toBeTruthy()
      const third = screen.getByRole('region', { name: 'Genesis 3' })
      expect(within(third).queryByText('Generated')).toBeNull()
      expect(within(third).queryByText('2 free')).toBeNull()
    })

    it('opens the study of the chapter from the card at its end', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByRole('button', { name: /Study this chapter/ }))

      expect(events.handleChapterStudyClick).toHaveBeenCalledWith('GEN', 1, true)
    })
  })

  describe('read state and the chapters around', () => {
    it('marks the chapter read from the row and from the phone bar', () => {
      const { events } = renderContent(aState())

      for (const toolbar of Object.values(actions())) {
        fireEvent.click(within(toolbar).getByRole('button', { name: 'Mark as Read' }))
      }

      expect(events.handleReadToggle).toHaveBeenCalledTimes(2)
    })

    it('shows a read chapter as pressed', () => {
      renderContent(aState({ isChapterRead: true }))

      expect(within(actions().row).getByRole('button', { name: 'Read' }).getAttribute('aria-pressed')).toBe('true')
    })

    it('moves to the chapters around from links that name them, under the text', () => {
      const { events } = renderContent(aState({ previous: { bookId: 'RUT', chapterNumber: 4 } }))

      fireEvent.click(within(chapterLinks()).getByRole('button', { name: 'Previous, Ruth 4' }))
      fireEvent.click(within(chapterLinks()).getByRole('button', { name: 'Next, Genesis 2' }))

      expect(events.handlePreviousClick).toHaveBeenCalledOnce()
      expect(events.handleNextClick).toHaveBeenCalledOnce()
    })

    it('leaves the place of a missing neighbor empty, and draws no links without neighbors', () => {
      const { rerender } = renderContent(aState({ previous: null }))

      expect(within(chapterLinks()).getAllByRole('button')).toHaveLength(1)
      expect(within(chapterLinks()).getByRole('button', { name: 'Next, Genesis 2' })).toBeTruthy()
      rerender(aState({ previous: null, next: null }))
      expect(screen.queryByRole('navigation', { name: 'Chapters' })).toBeNull()
    })
  })

  describe('vertical reading', () => {
    const verticalState = aState({
      chapters: [aChapter(), aChapter({ chapterNumber: 2, isRead: true })],
      settings: someSettings({ isVerticalReadingEnabled: true }),
    })

    it('ends each chapter with its own read button and study card, without the links nor the bars\' read button', () => {
      const { events } = renderContent(verticalState)

      expect(screen.queryByRole('navigation', { name: 'Chapters' })).toBeNull()
      for (const toolbar of Object.values(actions())) {
        expect(within(toolbar).queryByRole('button', { name: 'Mark as Read' })).toBeNull()
        expect(within(toolbar).getByRole('button', { name: 'Study' })).toBeTruthy()
      }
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
    it('shows a loading status with the actions while the chapter loads', () => {
      renderContent(aState({ content: 'loading', chapters: [] }))

      expect(screen.getByRole('status').textContent).toBe('Loading')
      expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Genesis 1')
      expect(within(actions().row).getByRole('button', { name: 'Mark as Read' })).toBeTruthy()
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
