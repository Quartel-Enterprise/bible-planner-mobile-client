import type { JsRoute } from 'bibleplanner-shared'
import { useEffect, useMemo, useRef, useState, type ReactNode } from 'react'

import { useMainTabs, type TabKey } from '@/app/mainTabs'
import { usePanelPlace } from '@/app/usePanelPlace'
import { BOOK_TITLE_ID } from '@/features/book-details/model'
import { BooksScreen } from '@/features/books/BooksScreen'
import { OpenBookContext, type OpenBook } from '@/features/books/openBook'
import { ProfileScreen } from '@/features/profile/ProfileScreen'
import { ReadingPlanScreen } from '@/features/reading-plan/ReadingPlanScreen'
import { useMessages } from '@/i18n/I18nProvider'
import { useHeaderHeightVariable } from '@/lib/useHeaderHeightVariable'
import { cn } from '@/lib/utils'
import type { ScreenPanel } from '@/navigation/NavigationHost'
import { useScreenLabel } from '@/navigation/screenPath'
import { useIsTopScreen } from '@/navigation/screenVisibility'

/*
 * Why: the app's frame draws the main tabs and keeps the selected one, which switches with plain state. The hidden
 * tab's screen unmounts and disposes its presenter, so a search or filter resets on the way back; the other UIs keep a
 * tab's ViewModel. The main screen itself stays mounted under the screens the back stack pushes over it, so a day opened
 * from the Plans tab, or a sheet opened from the Profile tab, returns to it as it was.
 */
const screens: Record<TabKey, () => ReactNode> = {
  plans: ReadingPlanScreen,
  books: BooksScreen,
  profile: ProfileScreen,
}

interface Props {
  /** The entry above the main screen that it draws inside its frame: a book of the Books tab. */
  panel: ScreenPanel<JsRoute> | null
  /** Pops the panel off the shared back stack. */
  onPanelClose: () => void
}

/**
 * The main route: the selected tab, inside the app's frame. A book opens inside the frame too: beside the books on the
 * desktop, in the tab's place on a tablet or a phone.
 */
export function MainScreen({ panel: stackPanel, onPanelClose }: Props) {
  const strings = useMessages()
  const headerRef = useHeaderHeightVariable()
  const { currentKey, setCurrentKey, onBeforeTabSelect } = useMainTabs()
  /*
   * Why: a book the stack brings back on its own (the browser's Forward after a tab switch closed it) belongs to the
   * Books tab, so the tab follows it instead of leaving an entry on the stack that nothing shows.
   */
  const stackPanelId = stackPanel?.route.id
  const [seenPanelId, setSeenPanelId] = useState(stackPanelId)
  if (stackPanelId !== seenPanelId) {
    setSeenPanelId(stackPanelId)
    if (stackPanelId !== undefined && currentKey !== 'books') setCurrentKey('books')
  }
  const Screen = screens[currentKey]
  const title = strings.tabs[currentKey]
  // Why: the screens pushed over a tab name it as where they came from.
  useScreenLabel(title)
  const panelRef = useRef<HTMLElement>(null)
  const isShown = useIsTopScreen()
  // Why: a book belongs to the Books tab, so it leaves the frame with the tab, before the back stack has popped it.
  const panel = currentKey === 'books' ? stackPanel : null
  const place = usePanelPlace(panel?.route.id, panelRef, isShown)
  // Why: the open book belongs to the tab being left, so the frame, which pops it, leaves no place to come back to.
  const forgetTabPlace = useRef(place.forgetTabPlace)
  useEffect(() => {
    forgetTabPlace.current = place.forgetTabPlace
  })
  useEffect(
    () =>
      onBeforeTabSelect(() => {
        forgetTabPlace.current()
      }),
    [onBeforeTabSelect],
  )
  const openBookId = panel?.route.bookDetails?.bookId
  const openBook = useMemo<OpenBook | null>(
    () => (openBookId === undefined ? null : { bookId: openBookId, close: onPanelClose }),
    [openBookId, onPanelClose],
  )

  return (
    <>
      {/*
       * Why: the sidebar names the tab on the desktop and the bottom navigation on the phone, so only the tablet, whose
       * rail draws the icons alone, shows the title. The others keep it as the page's heading for screen readers,
       * outside the bar, so the hidden bar measures 0 for what sticks under it. An open book is the page's heading
       * instead, with a bar of its own where it takes the tab's place.
       */}
      {!panel && <h1 className="sr-only md:max-lg:hidden">{title}</h1>}
      <header
        ref={headerRef}
        className={cn(
          'sticky top-0 z-10 hidden h-14 items-center border-b bg-background/90 px-6 backdrop-blur',
          !panel && 'md:max-lg:flex',
        )}
      >
        <h1 className="text-lg font-semibold">{title}</h1>
      </header>
      <main className="mx-auto w-full max-w-6xl p-4 md:p-6 lg:px-8">
        <OpenBookContext value={openBook}>
          {/* Why: the tab keeps its place in the tree with and without a panel, so opening a book never remounts it. */}
          <div className={cn(panel && 'lg:grid lg:grid-cols-[22.5rem_minmax(0,1fr)] lg:items-start lg:gap-6')}>
            <div
              className={cn(panel && 'max-lg:hidden')}
              onClickCapture={(event) => {
                place.noteTabClick(event.target)
              }}
            >
              <Screen />
            </div>
            {panel && (
              <section
                ref={panelRef}
                tabIndex={-1}
                role="region"
                aria-labelledby={BOOK_TITLE_ID}
                onScroll={place.notePanelScroll}
                className="outline-none lg:sticky lg:top-6 lg:max-h-[calc(100dvh-4rem)] lg:overflow-y-auto lg:border-s lg:ps-6"
              >
                {panel.content}
              </section>
            )}
          </div>
        </OpenBookContext>
      </main>
    </>
  )
}
