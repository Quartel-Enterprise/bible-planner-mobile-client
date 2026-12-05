import { useCallback, useLayoutEffect, useRef, type RefObject } from 'react'

import { useMediaQuery } from '@/lib/useMediaQuery'

/** What the main screen wires to its tab and to the panel, so the hook knows where each was. */
export interface PanelPlace {
  /** Called on a click in the tab, before what it opens: notes where the tab is scrolled and what was clicked. */
  noteTabClick: (target: EventTarget) => void
  /** Called as the panel scrolls: notes how far, for when a screen covers it. */
  notePanelScroll: () => void
  /** Called when the tab that opened the panel is left: there is no place to come back to. */
  forgetTabPlace: () => void
}

/** How long after a click in the tab a book that opens is taken to be what the click opened. */
const CLICK_TO_OPEN_MS = 1000

/*
 * Why: the host leaves the main screen showing while it draws a book, so the book's place on the page is kept here. On
 * the desktop the book opens beside the books, which stay where they were scrolled; narrower it takes the tab's place,
 * so the page starts from its top and comes back to where the books were when it closes. Either way the keyboard goes
 * to the book, and back to the row that opened it.
 */
export function usePanelPlace(
  panelId: string | undefined,
  panelRef: RefObject<HTMLElement | null>,
  /** Whether the main screen is the one that shows, rather than covered by a screen pushed over it. */
  isShown: boolean,
): PanelPlace {
  const isBeside = useMediaQuery('(min-width: 1024px)')
  const shownId = useRef<string | undefined>(undefined)
  const clicked = useRef<{ element: Element | null; at: number } | null>(null)
  const opener = useRef<Element | null>(null)
  const tabScrollY = useRef(0)
  const scrollToRestore = useRef<number | null>(null)
  const panelScrollTop = useRef(0)
  const isShownRef = useRef(isShown)
  // Why: stable, so the main screen registers it once with the frame, which calls it right before a tab switch.
  const forgetTabPlace = useCallback(() => {
    scrollToRestore.current = null
    opener.current = null
    clicked.current = null
  }, [])

  useLayoutEffect(() => {
    if (shownId.current === panelId) return
    const wasOpen = shownId.current !== undefined
    shownId.current = panelId
    panelScrollTop.current = 0
    if (panelId === undefined) {
      // Why: decided as the book closes, since the window may have been resized across the two layouts meanwhile.
      if (scrollToRestore.current !== null && !isBeside) window.scrollTo({ top: scrollToRestore.current })
      scrollToRestore.current = null
      const target = opener.current
      opener.current = null
      if (target instanceof HTMLElement && target.isConnected) target.focus({ preventScroll: true })
      return
    }
    /*
     * Why: the row that was clicked, not the focused element: a book picked beside the open one becomes what closing
     * goes back to even if a render came between the two, and Safari doesn't focus a button on a click.
     */
    const click = clicked.current
    clicked.current = null
    /*
     * Why: only a click that led straight to this book opened it. An older one is some other button, clicked before a
     * book the stack brought back on its own (the browser's Forward).
     */
    const isRecentClick = click !== null && performance.now() - click.at < CLICK_TO_OPEN_MS
    opener.current = isRecentClick ? (click.element ?? document.activeElement) : document.activeElement
    if (!wasOpen) {
      scrollToRestore.current = isRecentClick ? tabScrollY.current : window.scrollY
      if (!isBeside) window.scrollTo({ top: 0 })
    }
    // Why: the panel's element stays while another book replaces the open one, which starts from its top.
    if (panelRef.current) panelRef.current.scrollTop = 0
    panelRef.current?.focus({ preventScroll: true })
  }, [panelId, isBeside, panelRef])

  /*
   * Why: the panel scrolls on its own beside the books, and a hidden element forgets how far it was scrolled, so the
   * panel gets its place back when the screen that covered the main one (the reader) is popped.
   */
  useLayoutEffect(() => {
    isShownRef.current = isShown
    if (isShown && panelRef.current) panelRef.current.scrollTop = panelScrollTop.current
  }, [isShown, panelRef])

  return {
    /*
     * Why: by the time a book has taken the tab's place the page is shorter and the browser has already moved it up,
     * so where the tab was scrolled is noted on the click that opens the book, before anything changes.
     */
    noteTabClick: (target) => {
      tabScrollY.current = window.scrollY
      clicked.current = { element: target instanceof Element ? target.closest('button, a') : null, at: performance.now() }
    },
    notePanelScroll: () => {
      // Why: not while hidden, when the browser reports the forgotten position.
      if (isShownRef.current && panelRef.current) panelScrollTop.current = panelRef.current.scrollTop
    },
    forgetTabPlace,
  }
}
