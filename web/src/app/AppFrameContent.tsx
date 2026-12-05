import { useCallback, useLayoutEffect, useMemo, useRef, useState, type ReactNode } from 'react'

import { MainNavigation, type MainTab } from '@/app/MainNavigation'
import { MainTabsContext, type MainTabs, type TabKey } from '@/app/mainTabs'

/*
 * The kinds of screen drawn inside the frame, with the main tabs around them: the main screen and the screens of the
 * reading flow pushed over it. The others still fill the page, as they did before the frame.
 */
const framedKinds: ReadonlyMap<string, { hasBottomBar: boolean }> = new Map([
  ['main', { hasBottomBar: true }],
  ['day', { hasBottomBar: true }],
])

interface Props {
  /** The main tabs the web draws, empty until the shared ViewModel lists them. */
  tabs: readonly MainTab[]
  /** The kind of the screen that shows, undefined for an empty back stack. */
  shownKind: string | undefined
  /** The tab the back stack's screens were opened from, undefined when they belong to none. */
  ownerTab: TabKey | undefined
  /** Goes back on the shared back stack until the main screen shows. */
  onPopToMain: () => void
  /** The screens of the back stack. */
  children: ReactNode
}

/*
 * Why: the selected main tab is plain state, kept here, above the back stack's screens, so the frame stays in place
 * while a day opens inside it, instead of each screen drawing a frame of its own. Picking a tab from a screen pushed
 * over the main one goes back to the main screen first.
 */
export function AppFrameContent({ tabs, shownKind, ownerTab, onPopToMain, children }: Props) {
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
  const mainTabs = useMemo<MainTabs>(() => ({ currentKey, onBeforeTabSelect }), [currentKey, onBeforeTabSelect])
  /*
   * Why: a tab picked from a screen pushed over another tab starts from its top, but the back stack's host first gives
   * the main screen back where the tab that was left was scrolled. This runs after the host's own effect, being above
   * it, once the main screen shows again.
   */
  const startsFromTop = useRef(false)
  const isMainShown = shownKind === 'main'
  useLayoutEffect(() => {
    if (!isMainShown || !startsFromTop.current) return
    startsFromTop.current = false
    window.scrollTo({ top: 0 })
  }, [isMainShown])
  const frame = shownKind === undefined ? undefined : framedKinds.get(shownKind)
  return (
    <MainTabsContext value={mainTabs}>
      <MainNavigation
        tabs={tabs}
        currentKey={currentKey}
        isTabShown={shownKind === 'main'}
        isFramed={frame !== undefined}
        hasBottomBar={frame?.hasBottomBar ?? false}
        onTabSelect={(key) => {
          for (const listener of beforeTabSelect) listener()
          onPopToMain()
          // Why: the tab a screen goes back to keeps where it was scrolled; another tab starts from its top.
          if (key === currentKey) return
          setCurrentKey(key)
          if (isMainShown) window.scrollTo({ top: 0 })
          else startsFromTop.current = true
        }}
      >
        {children}
      </MainNavigation>
    </MainTabsContext>
  )
}
