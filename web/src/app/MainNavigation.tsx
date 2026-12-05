import { BookOpen, CalendarDays, CircleUser } from 'lucide-react'
import type { ReactNode } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { useElementSizeVariable } from '@/lib/useElementSizeVariable'
import { cn } from '@/lib/utils'
import type { Messages } from '@/i18n/messages'
import type { TabKey } from './mainTabs'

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
  /** Whether the selected tab itself shows, rather than a screen pushed over it inside the frame. */
  isTabShown: boolean
  /** Whether the screen that shows is drawn inside the frame; the others fill the page on their own. */
  isFramed: boolean
  /** Whether the phone keeps the tabs under the screen; a screen with a bar of its own there (the reader) doesn't. */
  hasBottomBar: boolean
  onTabSelect: (key: TabKey) => void
  /** The screens, the one that shows in the column next to the rail. */
  children: ReactNode
}

interface TabButtonProps {
  /** "page" while the tab itself shows, "true" while a screen pushed over it does. */
  current: 'page' | 'true' | undefined
  label: string
  onClick: () => void
  className: string
  labelClassName?: string
  /** The tooltip of a tab drawn without its label. */
  title?: string
  /** The tab's icon, drawn before its label. */
  children: ReactNode
}

/** A tab of the rail or the bottom bar, marked as current while its tab, or a screen opened from it, shows. */
function TabButton({ current, label, onClick, className, labelClassName, title, children }: TabButtonProps) {
  return (
    <button
      type="button"
      aria-current={current}
      title={title}
      onClick={onClick}
      className={cn(
        'flex items-center justify-center outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
        className,
      )}
    >
      {children}
      <span className={cn('max-w-full truncate', labelClassName)}>{label}</span>
    </button>
  )
}

/**
 * The main screen's frame, as the v2 design system draws the web app: from the tablet up (768+) an icon rail on the
 * sidebar surface, which widens into a sidebar with the app's name on the desktop (1024+), with the tab in a panel
 * beside it; on a phone the tab fills the page over a bottom navigation. Both navigations list the same tabs, each
 * hidden where the other shows, so the focus and reading order follow what the screen shows. The frame stays around
 * the screens pushed over a tab that are drawn inside it (a day, the reader), with the tab they came from still marked,
 * and picking that tab goes back to it. A screen outside the frame fills the page: the navigations hide, and the
 * elements around the screens stay in place, so no screen is mounted again when the frame comes and goes.
 */
export function MainNavigation({
  tabs,
  currentKey,
  isTabShown,
  isFramed,
  hasBottomBar,
  onTabSelect,
  children,
}: Props) {
  const strings = useMessages()
  /*
   * Why: the snackbar stands on the phone's bottom navigation instead of covering it; hidden (a tablet, or a screen
   * pushed over the main one), the bar measures 0.
   */
  const bottomBarRef = useElementSizeVariable<HTMLElement>('--bottom-bar-height')
  // Why: the snackbar centers on the content beside the rail; hidden (a phone, or a screen pushed over), it measures 0.
  const railRef = useElementSizeVariable<HTMLElement>('--rail-width', 'width')
  const select = (key: TabKey) => {
    if (key !== currentKey || !isTabShown) onTabSelect(key)
  }
  const current = isTabShown ? 'page' : 'true'
  const items = tabs.map((tab) => ({
    key: tab.key,
    label: getTabLabel(tab, strings.tabs),
    Icon: tabIcons[tab.key],
    isCurrent: tab.key === currentKey,
  }))
  return (
    <div
      className={cn(
        'flex min-h-dvh',
        /*
         * Why: --frame-inset is what the panel takes of the window's height around a screen, its margins and border
         * (md:my-2 and md:border below), so a screen that fills the window's height (the chat) subtracts it instead of
         * repeating those numbers; none where the screen fills the page.
         */
        isFramed && 'md:bg-sidebar md:[--frame-inset:1.125rem]',
      )}
    >
      <aside
        ref={railRef}
        hidden={!isFramed}
        className="sticky top-0 hidden h-dvh w-20 shrink-0 flex-col items-center gap-3 py-3.5 md:flex lg:w-60 lg:items-stretch lg:gap-4 lg:px-3 lg:py-4"
      >
        <p className="flex items-center gap-2.5 text-[15px] font-semibold lg:px-2">
          <span
            aria-hidden
            className="flex size-7 shrink-0 items-center justify-center rounded-lg bg-primary text-primary-foreground"
          >
            <BookOpen className="size-4" />
          </span>
          <span className="hidden lg:inline">{strings.appName}</span>
        </p>
        {/* Why: no navigation landmark, empty, until the shared ViewModel lists the tabs. */}
        {items.length > 0 && (
          <nav aria-label={strings.mainNavigation} className="flex flex-col gap-1 lg:gap-0.5">
            {items.map(({ key, label, Icon, isCurrent }) => (
              <TabButton
                key={key}
                current={isCurrent ? current : undefined}
                label={label}
                onClick={() => {
                  select(key)
                }}
                className={cn(
                  'size-10 rounded-lg border border-transparent text-sm transition-colors lg:h-9 lg:w-full lg:justify-start lg:gap-2.5 lg:rounded-md lg:px-2.5',
                  // Why: the tablet's rail draws the icons alone, and the muted fill barely shows on the sidebar
                  // surface, so the icon's color tells the shown tab too, as the bottom bar's does, and so does the
                  // border, which the contrast levels strengthen.
                  isCurrent
                    ? 'border-border bg-muted font-medium text-foreground'
                    : 'text-muted-foreground hover:bg-muted/60 hover:text-foreground',
                )}
                // Why: the tablet's rail draws the icons alone, so the label stays for screen readers, and as a tooltip.
                labelClassName="md:max-lg:sr-only"
                title={label}
              >
                <Icon aria-hidden className="size-[18px] shrink-0" />
              </TabButton>
            ))}
          </nav>
        )}
      </aside>

      {/* Why: the panel clips its rounded corners itself, so a bar that sticks to its top needs none of its own; clip
          rather than hidden, which would make the panel the scroll container and stop the bar from sticking. */}
      <div
        className={cn(
          'flex min-w-0 flex-1 flex-col bg-background',
          isFramed && 'md:my-2 md:me-2 md:overflow-clip md:rounded-xl md:border md:shadow-sm',
        )}
      >
        <div className="flex min-w-0 flex-1 flex-col">{children}</div>
        {items.length > 0 && (
          <nav
            ref={bottomBarRef}
            hidden={!hasBottomBar}
            aria-label={strings.mainNavigation}
            className="sticky bottom-0 z-10 grid h-16 auto-cols-fr grid-flow-col border-t bg-background md:hidden"
          >
            {items.map(({ key, label, Icon, isCurrent }) => (
              <TabButton
                key={key}
                current={isCurrent ? current : undefined}
                label={label}
                onClick={() => {
                  select(key)
                }}
                className={cn(
                  'min-w-0 flex-col gap-0.5 px-1 text-xs font-medium focus-visible:ring-inset',
                  isCurrent ? 'text-primary' : 'text-muted-foreground',
                )}
              >
                <Icon aria-hidden className="size-5" />
              </TabButton>
            ))}
          </nav>
        )}
      </div>
    </div>
  )
}
