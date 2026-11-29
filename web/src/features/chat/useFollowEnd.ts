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
  /** The conversation the thread shows, null for a new one the server hasn't created yet. */
  conversationId: string | null | undefined
  /** Whether a question sent shows before the server echoes it. */
  hasPendingQuestion: boolean
  /** The id of the thread's first message, which tells a conversation's messages have arrived. */
  firstMessageId: string | undefined
}

/** Keys that scroll the page or a scroll container, unless typed into a field. */
const SCROLLING_KEYS = new Set(['PageUp', 'PageDown', 'Home', 'End', 'ArrowUp', 'ArrowDown', ' ', 'Spacebar'])

function isTypingTarget(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) return false
  return (
    target instanceof HTMLInputElement ||
    target instanceof HTMLTextAreaElement ||
    target instanceof HTMLSelectElement ||
    target.isContentEditable
  )
}

/*
 * Why: the thread follows its end while an answer streams, until the user scrolls it (a wheel, a touch, a key or the
 * scroll bar): reaching the end again takes hold again, so an answer being written never pulls the thread from under
 * someone reading above, as Android's ChatScrollEffect does. A thread starts at its end, as does another conversation
 * once its messages arrive; the server naming the new conversation being written opens no other one, so its echo
 * doesn't land. Returns what ChatUiAction.ScrollToBottom runs, which scrolls only while the thread follows its end.
 */
export function useFollowEnd({
  viewportRef,
  contentRef,
  isAnswering,
  conversationId,
  hasPendingQuestion,
  firstMessageId,
}: Options): () => void {
  const isFollowing = useRef(true)
  const isUserScrolling = useRef(false)
  const isAnsweringRef = useRef(isAnswering)
  const shownConversationId = useRef(conversationId)
  const shownFirstMessageId = useRef<string | undefined>(undefined)
  // Why: the first message the thread showed when it had to land, so the previous conversation's doesn't count.
  const landing = useRef<{ staleFirstMessageId: string | undefined } | null>({ staleFirstMessageId: undefined })
  const isWritingNewConversation = useRef(false)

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
    // Why: the thread can't take focus, so its scrolling keys reach the document.
    const onKeyDown = (event: KeyboardEvent) => {
      if (SCROLLING_KEYS.has(event.key) && !isTypingTarget(event.target)) onUserInput()
    }
    const onScroll = () => {
      if (isAtEnd(viewport)) isFollowing.current = true
      else if (isUserScrolling.current) isFollowing.current = false
    }
    const inputs = ['wheel', 'touchstart', 'pointerdown'] as const
    inputs.forEach((type) => {
      viewport.addEventListener(type, onUserInput, { passive: true })
    })
    viewport.addEventListener('scroll', onScroll, { passive: true })
    document.addEventListener('keydown', onKeyDown)
    return () => {
      inputs.forEach((type) => {
        viewport.removeEventListener(type, onUserInput)
      })
      viewport.removeEventListener('scroll', onScroll)
      document.removeEventListener('keydown', onKeyDown)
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
    const previousConversationId = shownConversationId.current
    const previousFirstMessageId = shownFirstMessageId.current
    shownConversationId.current = conversationId
    shownFirstMessageId.current = firstMessageId
    if (conversationId !== previousConversationId) {
      const isEcho = previousConversationId == null && isWritingNewConversation.current
      landing.current = isEcho ? null : { staleFirstMessageId: previousFirstMessageId }
    }
    // Why: a question sent from a new conversation marks it as being written until its answer ends or fails.
    isWritingNewConversation.current =
      conversationId == null && (hasPendingQuestion || (isWritingNewConversation.current && isAnswering))
    const viewport = viewportRef.current
    const pending = landing.current
    if (!viewport || !pending || firstMessageId === undefined || firstMessageId === pending.staleFirstMessageId) return
    landing.current = null
    isFollowing.current = true
    isUserScrolling.current = false
    scrollToEnd(viewport, false)
  }, [conversationId, firstMessageId, hasPendingQuestion, isAnswering, viewportRef])

  return useCallback(() => {
    const viewport = viewportRef.current
    if (!viewport || !isFollowing.current) return
    isUserScrolling.current = false
    scrollToEnd(viewport, true)
  }, [viewportRef])
}
