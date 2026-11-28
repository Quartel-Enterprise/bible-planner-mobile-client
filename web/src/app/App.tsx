import { MainPresenter, type JsMainTab } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { MainTabList } from '@/app/MainTabList'
import { ReadingPlanScreen } from '@/features/reading-plan/ReadingPlanScreen'
import { useMessages } from '@/i18n/I18nProvider'

/*
 * Why: the main screen's tabs come from its shared ViewModel; until the web has navigation the Plans tab, the first
 * screen migrated, is the one shown, and the other tabs are listed without a way to open them.
 */
export function App() {
  const strings = useMessages()
  const presenter = usePresenter(() => new MainPresenter())
  const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))

  return (
    <div className="min-h-svh bg-background text-foreground">
      <header className="sticky top-0 z-10 border-b bg-background/90 backdrop-blur">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <p className="text-lg font-semibold">{strings.appName}</p>
          {tabs && (
            <nav>
              <MainTabList tabs={tabs} currentKey="plans" />
            </nav>
          )}
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-6">
        <h1 className="sr-only">{strings.tabs.plans}</h1>
        <ReadingPlanScreen />
      </main>
    </div>
  )
}
