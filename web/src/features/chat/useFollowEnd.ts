import { useCallback, useEffect, useLayoutEffect, useRef, type RefObject } from 'react'

import { scrollBehavior } from '@/lib/utils'

/** How far from the end still counts as the end, so a rounding gap doesn't release the thread. */
const END_TOLERANCE_PX = 24

/** Whether a scroll container shows its end. */
export function isAtEnd(element: Pick<HTMLElement, 'scrollTop' | 'scrollHeight' | 'clientHeight'>): boolean {
  return element.scrollHeight - element.clientHeight - element.scrollTop <= END_TOLERANCE_PX
}

function scrollToEnd(element: HTMLElement, smooth: boolean) {
  if (smooth && typeof element.scrollTo === 'function') {
    element.scrollTo({ top: element.scrollHeight, behavior: scrollBehavior() })
  } else {
    element.scrollTop = element.scrollHeight
  }
}

interface Options {
  /** The thread's scroll container. */
  viewportRef: RefObject<HTMLElement | null>
  /** The thread's content inside it, which grows as an answer streams. */
  contentRef: RefObject<HTMLElement | null>
  isAnswering: boolean
  /** The id of the thread's first message, which changes when another conversation opens. */
  firstMessageId: string | undefined
}

/*
 * Why: the thread follows its end while an answer streams, until the user scrolls it (a wheel, a touch, a key or the
 * scroll bar): reaching the end again takes hold again, so an answer being written never pulls the thread from under
 * someone reading above, as Android's ChatScrollEffect does. A thread starts at its end, as does
 * another conversation once it opens. Returns what ChatUiAction.ScrollToBottom runs, which scrolls only while the
 * thread follows its end.
 */
export function useFollowEnd({ viewportRef, contentRef, isAnswering, firstMessageId }: Options): () => void {
  const isFollowing = useRef(true)
  const isUserScrolling = useRef(false)
  const isAnsweringRef = useRef(isAnswering)
  const shownFirstMessageId = useRef<string | undefined>(undefined)
  const hasLanded = useRef(false)

  useEffect(() => {
    isAnsweringRef.current = isAnswering
    if (isAnswering) isFollowing.current = true
  }, [isAnswering])

  useEffect(() => {
    const viewport = viewportRef.current
    if (!viewport) return
    const onUserInput = () => {
      isUserScrolling.current = true
    }
    const onScroll = () => {
      if (isAtEnd(viewport)) isFollowing.current = true
      else if (isUserScrolling.current) isFollowing.current = false
    }
    const inputs = ['wheel', 'touchstart', 'keydown', 'pointerdown'] as const
    inputs.forEach((type) => {
      viewport.addEventListener(type, onUserInput, { passive: true })
    })
    viewport.addEventListener('scroll', onScroll, { passive: true })
    return () => {
      inputs.forEach((type) => {
        viewport.removeEventListener(type, onUserInput)
      })
      viewport.removeEventListener('scroll', onScroll)
    }
  }, [viewportRef])

  // Why: an answer's tokens make the content taller; the thread keeps up while it follows.
  useEffect(() => {
    const viewport = viewportRef.current
    const content = contentRef.current
    if (!viewport || !content || typeof ResizeObserver !== 'function') return
    const observer = new ResizeObserver(() => {
      if (isFollowing.current && isAnsweringRef.current) {
        isUserScrolling.current = false
        scrollToEnd(viewport, false)
      }
    })
    observer.observe(content)
    return () => {
      observer.disconnect()
    }
  }, [viewportRef, contentRef])

  useLayoutEffect(() => {
    const previous = shownFirstMessageId.current
    shownFirstMessageId.current = firstMessageId
    const viewport = viewportRef.current
    if (!viewport || firstMessageId === undefined || firstMessageId === previous) return
    // Why: past the first landing, the server's echo of a new conversation's first question opens no other
    // conversation, and must not pull back to the end a user who scrolled up while it is answered.
    if (hasLanded.current && previous === undefined && isAnsweringRef.current) return
    hasLanded.current = true
    isFollowing.current = true
    isUserScrolling.current = false
    scrollToEnd(viewport, false)
  }, [firstMessageId, viewportRef])

  return useCallback(() => {
    const viewport = viewportRef.current
    if (!viewport || !isFollowing.current) return
    isUserScrolling.current = false
    scrollToEnd(viewport, true)
  }, [viewportRef])
}
