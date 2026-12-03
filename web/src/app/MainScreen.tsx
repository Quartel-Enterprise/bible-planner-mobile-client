import { MainPresenter, type JsMainTab } from 'bibleplanner-shared'
import { useState, type ReactNode } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { MainNavigation, type TabKey } from '@/app/MainNavigation'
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
const screens: Record<TabKey, () => ReactNode> = {
  plans: ReadingPlanScreen,
  books: BooksScreen,
  profile: ProfileScreen,
}

function isScreenKey(key: string): key is TabKey {
  return key in screens
}

/** The main route: the main tabs in a navigation rail or bottom bar, and the selected tab beside them. */
export function MainScreen() {
  const strings = useMessages()
  const presenter = usePresenter(() => new MainPresenter())
  const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
  const headerRef = useHeaderHeightVariable()
  const [currentKey, setCurrentKey] = useState<TabKey>('plans')
  const Screen = screens[currentKey]

  return (
    <MainNavigation
      // Why: a tab the shared ViewModel lists but the web doesn't draw yet would be an item that opens nothing.
      tabs={tabs?.flatMap(({ key, profileName }) => (isScreenKey(key) ? [{ key, profileName }] : [])) ?? []}
      currentKey={currentKey}
      onTabSelect={(key) => {
        setCurrentKey(key)
        window.scrollTo({ top: 0 })
      }}
      header={
        <header ref={headerRef} className="sticky top-0 z-10 border-b bg-background/90 backdrop-blur">
          <div className="mx-auto flex h-14 max-w-6xl items-center px-4">
            {/* Why: the phone names the app, as the rail's sidebar does on the desktop; from the tablet up the bar names
                the tab, which the phone's bottom navigation names instead. */}
            <p className="text-lg font-semibold md:hidden">{strings.appName}</p>
            <h1 className="sr-only md:not-sr-only md:text-lg md:font-semibold">{strings.tabs[currentKey]}</h1>
          </div>
        </header>
      }
    >
      <main className="mx-auto w-full max-w-6xl px-4 py-6">
        <Screen />
      </main>
    </MainNavigation>
  )
}
