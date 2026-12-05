import { useEffect, useLayoutEffect, useRef, useState, type RefObject } from 'react'

import { useMediaQuery } from '@/lib/useMediaQuery'
import { verseElementId } from './format'
import type { ReadVerseFocus } from './model'

/*
 * The reader's scrolling: which chapter is at the top of the text, the ends of vertical reading, and the verses a link
 * focuses. They read the page's layout through IntersectionObserver, which jsdom lacks, so there they do nothing.
 */

/*
 * Why: the band a chapter must reach to count as the one at the top starts under what sticks there: the breadcrumb
 * and, from the tablet up, the row of actions under it. A root margin is in pixels, so it follows the breakpoint, and
 * the chapters are observed again when the window crosses it, rather than reading the CSS variable.
 */
const WIDE_QUERY = '(min-width: 768px)'

function stickyTopHeight(isWide: boolean): number {
  return isWide ? 140 : 80
}

function hasIntersectionObserver(): boolean {
  return typeof IntersectionObserver !== 'undefined'
}

/**
 * The key (see chapterKey) of the chapter at the top of the text: the last one whose section has reached the band
 * below the header. keys joins the shown chapters' keys, so the sections are observed again when they change. null
 * until the observer reports, when the route's chapter stands in.
 */
export function useVisibleChapterKey(rootRef: RefObject<HTMLElement | null>, keys: string): string | null {
  const [visibleKey, setVisibleKey] = useState<string | null>(null)
  const isWide = useMediaQuery(WIDE_QUERY)
  useEffect(() => {
    const root = rootRef.current
    if (!root || !hasIntersectionObserver() || keys === '') return
    const visible = new Set<string>()
    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          const key = (entry.target as HTMLElement).dataset.chapterKey
          if (key === undefined) continue
          if (entry.isIntersecting) visible.add(key)
          else visible.delete(key)
        }
        // Why: the first visible section in document order is the one at the top of the band.
        const sections = Array.from(root.querySelectorAll<HTMLElement>('[data-chapter-key]'))
        const top = sections.find((section) => visible.has(section.dataset.chapterKey ?? ''))
        if (top?.dataset.chapterKey !== undefined) setVisibleKey(top.dataset.chapterKey)
      },
      { rootMargin: `-${String(stickyTopHeight(isWide))}px 0px -65% 0px` },
    )
    root.querySelectorAll('[data-chapter-key]').forEach((section) => {
      observer.observe(section)
    })
    return () => {
      observer.disconnect()
    }
  }, [rootRef, keys, isWide])
  return visibleKey
}

/**
 * Calls onReached whenever the element comes into view while enabled, and again after each change of the chapters, so
 * a chapter too short to push it out still asks for the next one.
 */
export function useEdgeReached(
  ref: RefObject<HTMLElement | null>,
  isEnabled: boolean,
  chaptersKey: string,
  onReached: () => void,
): void {
  const onReachedRef = useRef(onReached)
  useEffect(() => {
    onReachedRef.current = onReached
  })
  useEffect(() => {
    const element = ref.current
    if (!element || !isEnabled || !hasIntersectionObserver()) return
    const observer = new IntersectionObserver((entries) => {
      if (entries.some((entry) => entry.isIntersecting)) onReachedRef.current()
    })
    observer.observe(element)
    return () => {
      observer.disconnect()
    }
  }, [ref, isEnabled, chaptersKey])
}

/**
 * Keeps the text in place when vertical reading adds the chapter before above it: remember() notes where the first
 * chapter is, and once another chapter becomes the first, the page scrolls by how far that one moved.
 */
export function usePrependAnchor(rootRef: RefObject<HTMLElement | null>, firstKey: string | null): () => void {
  /*
   * Why: the top is noted in page coordinates, which scrolling doesn't change, so the correction is only the height
   * added above and a scroll the user made while the chapter loaded is kept instead of undone.
   */
  const anchor = useRef<{ key: string; pageTop: number } | null>(null)
  useLayoutEffect(() => {
    const noted = anchor.current
    anchor.current = null
    if (!noted || noted.key === firstKey) return
    const element = rootRef.current?.querySelector(`[data-chapter-key="${noted.key}"]`)
    // Why: a covered screen is display: none, so it has no layout, and scrolling would move the screen on top.
    if (!element || element.getClientRects().length === 0) return
    const moved = element.getBoundingClientRect().top + window.scrollY - noted.pageTop
    if (moved !== 0) window.scrollBy(0, moved)
  }, [rootRef, firstKey])
  return () => {
    const element = firstKey ? rootRef.current?.querySelector(`[data-chapter-key="${firstKey}"]`) : null
    if (firstKey && element) {
      anchor.current = { key: firstKey, pageTop: element.getBoundingClientRect().top + window.scrollY }
    }
  }
}

const flashMillis = 1250

/**
 * Brings the verses a note or study link focused to the top and flashes them, once the chapters are there, then reports
 * the focus as shown. Only the screen on top scrolls the page. Returns the element ids of the flashing verses.
 */
export function useVerseFocus(
  focus: ReadVerseFocus | null | undefined,
  hasChapters: boolean,
  isTopScreen: boolean,
  onShown: () => void,
): ReadonlySet<string> {
  const [flashing, setFlashing] = useState<ReadonlySet<string>>(new Set())
  const onShownRef = useRef(onShown)
  const focusRef = useRef(focus)
  const scrollCount = useRef(0)
  useEffect(() => {
    onShownRef.current = onShown
    focusRef.current = focus
  })
  // Why: each state the presenter sends is a new object, so the focus is told apart by what it points at.
  const focusKey = focus ? `${verseElementId(focus, 0)}:${focus.verseNumbers.join(',')}` : null
  useEffect(() => {
    const current = focusRef.current
    if (focusKey === null || !current || !hasChapters || !isTopScreen) return
    const firstVerse = Math.min(...current.verseNumbers)
    const scrollToFocus = () => {
      document.getElementById(verseElementId(current, firstVerse))?.scrollIntoView({ block: 'start' })
    }
    scrollToFocus()
    /*
     * Why: the reader turns off the browser's scroll anchoring, so the text reflowing in the reader font once it loads
     * would move the verse away; the scroll is done again when the fonts the page is loading are ready. Reporting the
     * focus shown clears it, so only a newer focus or unmounting cancels that, not this effect's cleanup. Without
     * FontFace (tests) loadReaderFont loads nothing and document.fonts is missing too.
     */
    const scroll = ++scrollCount.current
    if (typeof FontFace !== 'undefined') {
      void document.fonts.ready.then(() => {
        if (scroll === scrollCount.current) scrollToFocus()
      })
    }
    setFlashing(new Set(current.verseNumbers.map((verseNumber) => verseElementId(current, verseNumber))))
    onShownRef.current()
  }, [focusKey, hasChapters, isTopScreen])
  useEffect(
    () => () => {
      scrollCount.current++
    },
    [],
  )
  useEffect(() => {
    if (flashing.size === 0) return
    const timeout = setTimeout(() => {
      setFlashing(new Set())
    }, flashMillis)
    return () => {
      clearTimeout(timeout)
    }
  }, [flashing])
  return flashing
}
