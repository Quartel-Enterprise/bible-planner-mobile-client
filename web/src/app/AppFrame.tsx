import { MainPresenter, type JsMainTab } from 'bibleplanner-shared'
import { useCallback, useMemo, useState, type ReactNode } from 'react'

import { MainNavigation } from '@/app/MainNavigation'
import { isTabKey, MainTabsContext, type MainTabs, type TabKey } from '@/app/mainTabs'
import { usePresenter, useWatch } from '@/bridge/usePresenter'

/*
 * The kinds of screen drawn inside the frame, with the main tabs around them: the main screen and the screens of the
 * reading flow pushed over it. The others still fill the page, as they did before the frame.
 */
const framedKinds: ReadonlyMap<string, { hasBottomBar: boolean }> = new Map([
  ['main', { hasBottomBar: true }],
  ['day', { hasBottomBar: true }],
])

interface Props {
  /** The kind of the screen that shows, undefined for an empty back stack. */
  shownKind: string | undefined
  /** The tab the back stack's screens were opened from, undefined when they belong to none. */
  ownerTab: TabKey | undefined
  /** Pops the shared back stack until the main screen shows. */
  onPopToMain: () => void
  /** The screens of the back stack. */
  children: ReactNode
}

/*
 * Why: the main tabs come from the main screen's shared ViewModel, and the selected one is plain state. Both live here,
 * above the back stack's screens, so the frame stays in place while a day opens inside it, instead of each screen
 * drawing a frame of its own. Picking a tab from a screen pushed over the main one goes back to the main screen first.
 */
export function AppFrame({ shownKind, ownerTab, onPopToMain, children }: Props) {
  const presenter = usePresenter(() => new MainPresenter())
  const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
  const [currentKey, setCurrentKey] = useState<TabKey>('plans')
  /*
   * Why: a screen the stack brings back on its own (the browser's Forward after a tab switch left it) belongs to the
   * tab that opened it, so the tab follows it instead of the frame marking the tab that was picked meanwhile.
   */
  const [seenOwnerTab, setSeenOwnerTab] = useState(ownerTab)
  if (ownerTab !== seenOwnerTab) {
    setSeenOwnerTab(ownerTab)
    if (ownerTab !== undefined && ownerTab !== currentKey) setCurrentKey(ownerTab)
  }
  const [beforeTabSelect] = useState(() => new Set<() => void>())
  const onBeforeTabSelect = useCallback(
    (listener: () => void) => {
      beforeTabSelect.add(listener)
      return () => {
        beforeTabSelect.delete(listener)
      }
    },
    [beforeTabSelect],
  )
  const mainTabs = useMemo<MainTabs>(
    () => ({ currentKey, setCurrentKey, onBeforeTabSelect }),
    [currentKey, setCurrentKey, onBeforeTabSelect],
  )
  const frame = shownKind === undefined ? undefined : framedKinds.get(shownKind)
  return (
    <MainTabsContext value={mainTabs}>
      <MainNavigation
        // Why: a tab the shared ViewModel lists but the web doesn't draw yet would be an item that opens nothing.
        tabs={tabs?.flatMap(({ key, profileName }) => (isTabKey(key) ? [{ key, profileName }] : [])) ?? []}
        currentKey={currentKey}
        isTabShown={shownKind === 'main'}
        isFramed={frame !== undefined}
        hasBottomBar={frame?.hasBottomBar ?? false}
        onTabSelect={(key) => {
          for (const listener of beforeTabSelect) listener()
          onPopToMain()
          if (key === currentKey) return
          setCurrentKey(key)
          // Why: the new tab starts from its top; the tab a screen goes back to keeps where it was scrolled.
          window.scrollTo({ top: 0 })
        }}
      >
        {children}
      </MainNavigation>
    </MainTabsContext>
  )
}
