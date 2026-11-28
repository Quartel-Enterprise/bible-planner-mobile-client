import { MainPresenter, type JsMainTab } from 'bibleplanner-shared'
import { useEffect, useRef, useState } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { MainTabList } from '@/app/MainTabList'
import { BooksScreen } from '@/features/books/BooksScreen'
import { ReadingPlanScreen } from '@/features/reading-plan/ReadingPlanScreen'
import { useMessages } from '@/i18n/I18nProvider'

/*
 * Why: the main screen's tabs come from its shared ViewModel. Until the web has navigation, the tabs it already draws
 * switch with plain state, and the profile tab is listed without a way to open it. The hidden tab's screen unmounts and
 * disposes its presenter, so a search or filter resets on the way back; the other UIs keep a tab's ViewModel, which
 * comes with web navigation.
 */
const screens = {
  plans: ReadingPlanScreen,
  books: BooksScreen,
} as const

type ScreenKey = keyof typeof screens

const screenKeys = Object.keys(screens) as ScreenKey[]

function isScreenKey(key: string): key is ScreenKey {
  return key in screens
}

/*
 * Why: the header wraps to two rows on a narrow screen, so what scrolls under it (a week the plan jumps to, the sticky
 * overview) reads its real height from --header-height instead of assuming one row.
 */
function useHeaderHeightVariable() {
  const headerRef = useRef<HTMLElement>(null)
  useEffect(() => {
    const header = headerRef.current
    if (!header || typeof ResizeObserver === 'undefined') return
    const root = document.documentElement
    const observer = new ResizeObserver(() => {
      root.style.setProperty('--header-height', `${String(header.offsetHeight)}px`)
    })
    observer.observe(header)
    return () => {
      observer.disconnect()
      root.style.removeProperty('--header-height')
    }
  }, [])
  return headerRef
}

export function App() {
  const strings = useMessages()
  const presenter = usePresenter(() => new MainPresenter())
  const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
  const headerRef = useHeaderHeightVariable()
  const [currentKey, setCurrentKey] = useState<ScreenKey>('plans')
  const Screen = screens[currentKey]

  return (
    <div className="min-h-svh bg-background text-foreground">
      <header ref={headerRef} className="sticky top-0 z-10 border-b bg-background/90 backdrop-blur">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <p className="text-lg font-semibold">{strings.appName}</p>
          {tabs && (
            <nav>
              <MainTabList
                tabs={tabs}
                currentKey={currentKey}
                selectableKeys={screenKeys}
                onTabSelect={(key) => {
                  if (isScreenKey(key)) {
                    setCurrentKey(key)
                    window.scrollTo({ top: 0 })
                  }
                }}
              />
            </nav>
          )}
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-6">
        <h1 className="sr-only">{strings.tabs[currentKey]}</h1>
        <Screen />
      </main>
    </div>
  )
}
