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

/** The main route: the main tabs in a sidebar, a rail or a bottom bar, and the selected tab beside them. */
export function MainScreen() {
  const strings = useMessages()
  const presenter = usePresenter(() => new MainPresenter())
  const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
  const headerRef = useHeaderHeightVariable()
  const [currentKey, setCurrentKey] = useState<TabKey>('plans')
  const Screen = screens[currentKey]
  const title = strings.tabs[currentKey]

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
        /*
         * Why: the sidebar names the tab on the desktop and the bottom navigation on the phone, so only the tablet,
         * whose rail draws the icons alone, shows the title. The others keep it as the page's heading for screen
         * readers, outside the bar, so the hidden bar measures 0 for what sticks under it.
         */
        <>
          <h1 className="sr-only md:max-lg:hidden">{title}</h1>
          <header
            ref={headerRef}
            className="sticky top-0 z-10 hidden h-14 items-center rounded-t-xl border-b bg-background/90 px-6 backdrop-blur md:max-lg:flex"
          >
            <h1 className="text-lg font-semibold">{title}</h1>
          </header>
        </>
      }
    >
      <main className="mx-auto w-full max-w-6xl p-4 md:p-6 lg:px-8">
        <Screen />
      </main>
    </MainNavigation>
  )
}
