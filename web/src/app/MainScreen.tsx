import { MainPresenter, type JsMainTab } from 'bibleplanner-shared'
import { useState } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { MainTabList } from '@/app/MainTabList'
import { BooksScreen } from '@/features/books/BooksScreen'
import { ProfileScreen } from '@/features/profile/ProfileScreen'
import { ReadingPlanScreen } from '@/features/reading-plan/ReadingPlanScreen'
import { useMessages } from '@/i18n/I18nProvider'
import { useHeaderHeightVariable } from '@/lib/useHeaderHeightVariable'

/*
 * Why: the main screen's tabs come from its shared ViewModel, and switch with plain state. The hidden tab's screen
 * unmounts and disposes its presenter, so a search or filter resets on the way back; the other UIs keep a tab's
 * ViewModel. The main screen itself stays mounted under the screens the back stack pushes over it, so a day opened from
 * the Plans tab, or a sheet opened from the Profile tab, returns to it as it was.
 */
const screens = {
  plans: ReadingPlanScreen,
  books: BooksScreen,
  profile: ProfileScreen,
} as const

type ScreenKey = keyof typeof screens

const screenKeys = Object.keys(screens) as ScreenKey[]

function isScreenKey(key: string): key is ScreenKey {
  return key in screens
}

/** The main route: the app's header with the main tabs, and the selected tab below. */
export function MainScreen() {
  const strings = useMessages()
  const presenter = usePresenter(() => new MainPresenter())
  const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
  const headerRef = useHeaderHeightVariable()
  const [currentKey, setCurrentKey] = useState<ScreenKey>('plans')
  const Screen = screens[currentKey]

  return (
    <>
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
    </>
  )
}
