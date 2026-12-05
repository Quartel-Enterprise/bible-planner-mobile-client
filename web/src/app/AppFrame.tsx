import { MainPresenter, type JsMainTab } from 'bibleplanner-shared'
import type { ReactNode } from 'react'

import { AppFrameContent } from '@/app/AppFrameContent'
import { isTabKey, type TabKey } from '@/app/mainTabs'
import { usePresenter, useWatch } from '@/bridge/usePresenter'

interface Props {
  /** The kind of the screen that shows, undefined for an empty back stack. */
  shownKind: string | undefined
  /** How many entries the back stack holds. */
  stackSize: number
  /** The tab the back stack's screens were opened from, undefined when they belong to none. */
  ownerTab: TabKey | undefined
  /** Goes back on the shared back stack until the main screen shows. */
  onPopToMain: () => void
  /** The screens of the back stack. */
  children: ReactNode
}

/** The app's frame over the shared MainViewModel, which lists the main tabs, through its presenter. */
export function AppFrame({ shownKind, stackSize, ownerTab, onPopToMain, children }: Props) {
  const presenter = usePresenter(() => new MainPresenter())
  const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
  return (
    <AppFrameContent
      // Why: a tab the shared ViewModel lists but the web doesn't draw yet would be an item that opens nothing.
      tabs={tabs?.flatMap(({ key, profileName }) => (isTabKey(key) ? [{ key, profileName }] : [])) ?? []}
      shownKind={shownKind}
      stackSize={stackSize}
      ownerTab={ownerTab}
      onPopToMain={onPopToMain}
    >
      {children}
    </AppFrameContent>
  )
}
