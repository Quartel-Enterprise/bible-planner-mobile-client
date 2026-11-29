import { memo, useLayoutEffect, useMemo, useRef, type FocusEvent, type ReactNode } from 'react'

import type { Route } from './model'
import { ScreenVisibilityContext } from './screenVisibility'

/*
 * The kinds drawn as a dialog over the screen below them instead of in its place: the alert dialogs, the routes the
 * other UIs draw as a sheet or a picker dialog, and the verse selection panel, which floats over the reader without
 * covering it.
 */
const dialogKinds: ReadonlySet<string> = new Set([
  'delete_notes',
  'theme',
  'app_language',
  'contact_support',
  'bible_version',
  'edit_plan_start_date',
  'study_suggestion',
  'reader_appearance',
  'verse_selection',
  'verse_note',
  'delete_highlight_color',
  'add_notes_free_warning',
  'day_reading_complete',
  'pending_bible_updates',
  'delete_version',
  'donation',
  'pix_qr',
  'login',
  'login_warning',
  'login_sync_nudge',
  'paywall_teaser',
  'congrats',
  'subscription_details',
  'account_details',
  'rename_device',
  'edit_profile',
  'edit_name',
  'edit_photo_source',
  'expanded_photo',
  'logout',
  'delete_account',
  'delete_all_progress',
  'share_verse',
  'share_verse_image',
])

function isDialogRoute(route: Route): boolean {
  return dialogKinds.has(route.kind)
}

/** The index of the screen that shows: the last entry that isn't a dialog. */
function topScreenIndex(stack: readonly Route[]): number {
  for (let index = stack.length - 1; index >= 0; index--) {
    const route = stack[index]
    if (route && !isDialogRoute(route)) return index
  }
  return -1
}

/** What the host gives each screen it draws. */
export interface ScreenControls {
  /** Pops the shared back stack. */
  onBack: () => void
}

interface Props<R extends Route> {
  stack: readonly R[]
  renderScreen: (route: R, controls: ScreenControls) => ReactNode
  renderDialog: (route: R) => ReactNode
  /** Pops the shared back stack. */
  onBack: () => void
}

function entryId(element: Element | null): string | undefined {
  const entry = element?.closest<HTMLElement>('[data-route-id]')
  return entry?.dataset.routeId
}

/** Scrolls and focuses the screen that comes on top, where it was when it was covered, or its top the first time. */
function useScreenRestoration(visibleId: string | undefined, stack: readonly Route[]) {
  const rootRef = useRef<HTMLDivElement>(null)
  const scrolls = useRef(new Map<string, number>())
  const focuses = useRef(new Map<string, HTMLElement>())
  const shownId = useRef(visibleId)

  useLayoutEffect(() => {
    const record = () => {
      if (shownId.current !== undefined) scrolls.current.set(shownId.current, window.scrollY)
    }
    window.addEventListener('scroll', record, { passive: true })
    return () => {
      window.removeEventListener('scroll', record)
    }
  }, [])

  useLayoutEffect(() => {
    const ids = new Set(stack.map((route) => route.id))
    for (const map of [scrolls.current, focuses.current]) {
      for (const id of map.keys()) if (!ids.has(id)) map.delete(id)
    }
    if (visibleId === undefined || shownId.current === visibleId) return
    shownId.current = visibleId
    window.scrollTo({ top: scrolls.current.get(visibleId) ?? 0 })
    const focused = focuses.current.get(visibleId)
    const container = Array.from(rootRef.current?.children ?? []).find((child) => entryId(child) === visibleId)
    const target = focused?.isConnected ? focused : container
    if (target instanceof HTMLElement) target.focus({ preventScroll: true })
  }, [visibleId, stack])

  const onFocus = (event: FocusEvent<HTMLElement>) => {
    const id = entryId(event.target)
    if (id !== undefined) focuses.current.set(id, event.target)
  }
  return { rootRef, onFocus }
}

interface ScreenEntryProps<R extends Route> {
  route: R
  controls: ScreenControls
  renderScreen: (route: R, controls: ScreenControls) => ReactNode
}

function ScreenEntryContent<R extends Route>({ route, controls, renderScreen }: ScreenEntryProps<R>) {
  return renderScreen(route, controls)
}

/*
 * Why: each stack change brings new route objects, but an entry keeps its id while it stays on the stack, so the screens
 * kept mounted below (the main screen's whole plan, say) don't re-render on every push and pop.
 */
const ScreenEntry = memo(
  ScreenEntryContent,
  (previous, next) =>
    previous.route.id === next.route.id &&
    previous.controls === next.controls &&
    previous.renderScreen === next.renderScreen,
) as typeof ScreenEntryContent

/*
 * Why: the web's NavDisplay over the shared back stack. Every entry stays mounted, as each keeps its ViewModel on the
 * other platforms, so a screen comes back as it was left; only the top screen shows, with the dialogs above it. A dialog
 * entry under the top screen stays mounted too, told through useIsTopScreen that it is covered, so it closes until the
 * screen above it pops (a sheet under a screen it opened). A dialog under another dialog stays open beneath it (a theme
 * sheet under its login warning). An entry leaves (and disposes its presenter) when the stack pops it.
 */
export function NavigationHost<R extends Route>({ stack, renderScreen, renderDialog, onBack }: Props<R>) {
  const screenIndex = topScreenIndex(stack)
  const visibleId = stack[screenIndex]?.id
  const { rootRef, onFocus } = useScreenRestoration(visibleId, stack)
  const controls = useMemo<ScreenControls>(() => ({ onBack }), [onBack])

  return (
    <div ref={rootRef} onFocus={onFocus}>
      {stack.map((route, index) => {
        if (isDialogRoute(route)) {
          // Why: a dialog a pushed screen covers stays mounted, keeping its ViewModel, and closes while it is covered.
          return (
            <ScreenVisibilityContext key={route.id} value={index > screenIndex}>
              {renderDialog(route)}
            </ScreenVisibilityContext>
          )
        }
        return (
          <div key={route.id} data-route-id={route.id} hidden={index !== screenIndex} tabIndex={-1} className="outline-none">
            <ScreenVisibilityContext value={index === screenIndex}>
              <ScreenEntry route={route} controls={controls} renderScreen={renderScreen} />
            </ScreenVisibilityContext>
          </div>
        )
      })}
    </div>
  )
}
