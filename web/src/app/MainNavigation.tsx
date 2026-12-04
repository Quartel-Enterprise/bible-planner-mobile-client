import { BookOpen, CalendarDays, CircleUser } from 'lucide-react'
import type { ReactNode } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { useElementSizeVariable } from '@/lib/useElementSizeVariable'
import { cn } from '@/lib/utils'
import type { Messages } from '@/i18n/messages'

/** A main tab the web draws. */
export type TabKey = keyof Messages['tabs']

/** The shape of the shared library's JsMainTab that the navigation reads, once the web knows it draws its tab. */
export interface MainTab {
  readonly key: TabKey
  readonly profileName: string | null | undefined
}

const tabIcons: Record<TabKey, typeof CircleUser> = {
  plans: CalendarDays,
  books: BookOpen,
  profile: CircleUser,
}

/** A blank display name (a user without one) falls back to the tab's own label instead of an empty item. */
function getTabLabel(tab: MainTab, labels: Messages['tabs']): string {
  return tab.profileName?.trim() || labels[tab.key]
}

interface Props {
  tabs: readonly MainTab[]
  currentKey: TabKey
  onTabSelect: (key: TabKey) => void
  /** The bar over the selected tab, in the column next to the rail. */
  header: ReactNode
  children: ReactNode
}

interface TabButtonProps {
  isCurrent: boolean
  label: string
  onClick: () => void
  className: string
  /** The tab's icon, drawn before its label. */
  children: ReactNode
}

/** A tab of the rail or the bottom bar, marked as the current page while its tab shows. */
function TabButton({ isCurrent, label, onClick, className, children }: TabButtonProps) {
  return (
    <button
      type="button"
      aria-current={isCurrent ? 'page' : undefined}
      onClick={onClick}
      className={cn(
        'flex flex-col items-center justify-center gap-1 px-1 text-[11px] font-medium outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
        className,
      )}
    >
      {children}
      <span className="max-w-full truncate">{label}</span>
    </button>
  )
}

/**
 * The main screen's frame, as Blitz Split's home draws it: from the tablet up (768+) an icon rail on the left, which
 * widens into a sidebar with the app's name on the desktop (1024+), and on a phone a bottom navigation under the tab.
 * Both list the same tabs, each hidden where the other shows, so the focus and reading order follow what the screen
 * shows.
 */
export function MainNavigation({ tabs, currentKey, onTabSelect, header, children }: Props) {
  const strings = useMessages()
  /*
   * Why: the snackbar stands on the phone's bottom navigation instead of covering it; hidden (a tablet, or a screen
   * pushed over the main one), the bar measures 0.
   */
  const bottomBarRef = useElementSizeVariable<HTMLElement>('--bottom-bar-height')
  // Why: the snackbar centers on the content beside the rail; hidden (a phone, or a screen pushed over), it measures 0.
  const railRef = useElementSizeVariable<HTMLElement>('--rail-width', 'width')
  const select = (key: TabKey) => {
    if (key !== currentKey) onTabSelect(key)
  }
  const items = tabs.map((tab) => ({
    key: tab.key,
    label: getTabLabel(tab, strings.tabs),
    Icon: tabIcons[tab.key],
    isCurrent: tab.key === currentKey,
  }))
  return (
    <div className="flex min-h-dvh">
      <aside
        ref={railRef}
        className="sticky top-0 hidden h-dvh w-20 shrink-0 flex-col border-e bg-sidebar p-2 md:flex lg:w-60 lg:p-3"
      >
        <p className="hidden h-10 items-center px-2.5 text-lg font-semibold lg:flex">{strings.appName}</p>
        {/* Why: no navigation landmark, empty, until the shared ViewModel lists the tabs. */}
        {items.length > 0 && (
          <nav aria-label={strings.mainNavigation} className="mt-3 flex flex-col gap-0.5">
            {items.map(({ key, label, Icon, isCurrent }) => (
              <TabButton
                key={key}
                isCurrent={isCurrent}
                label={label}
                onClick={() => {
                  select(key)
                }}
                className={cn(
                  'rounded-md py-1.5 transition-colors lg:h-9 lg:flex-row lg:justify-start lg:gap-2.5 lg:px-2.5 lg:py-0 lg:text-sm',
                  isCurrent ? 'bg-secondary text-secondary-foreground' : 'text-muted-foreground hover:bg-muted',
                )}
              >
                <Icon aria-hidden className="size-4 shrink-0" />
              </TabButton>
            ))}
          </nav>
        )}
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        {header}
        <div className="flex min-w-0 flex-1 flex-col">{children}</div>
        {items.length > 0 && (
          <nav
            ref={bottomBarRef}
            aria-label={strings.mainNavigation}
            className="sticky bottom-0 z-10 grid h-16 auto-cols-fr grid-flow-col border-t bg-card md:hidden"
          >
            {items.map(({ key, label, Icon, isCurrent }) => (
              <TabButton
                key={key}
                isCurrent={isCurrent}
                label={label}
                onClick={() => {
                  select(key)
                }}
                className={cn(
                  'min-w-0 focus-visible:ring-inset',
                  isCurrent ? 'text-foreground' : 'text-muted-foreground',
                )}
              >
                {/* Why: Material's indicator behind the selected icon, as the Android bar draws it. */}
                <span
                  className={cn(
                    'flex h-6 w-12 items-center justify-center rounded-full',
                    isCurrent && 'bg-secondary text-secondary-foreground',
                  )}
                >
                  <Icon aria-hidden className="size-4" />
                </span>
              </TabButton>
            ))}
          </nav>
        )}
      </div>
    </div>
  )
}
