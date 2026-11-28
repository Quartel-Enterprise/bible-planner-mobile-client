import { cleanup } from '@testing-library/react'
import { afterEach, vi } from 'vitest'

// Why: jsdom has no layout, so it leaves out the scrolling and media query APIs the screens call.
Element.prototype.scrollIntoView = vi.fn()
window.matchMedia = (query: string) =>
  ({
    matches: false,
    media: query,
    onchange: null,
    addEventListener: () => undefined,
    removeEventListener: () => undefined,
    dispatchEvent: () => false,
  }) as unknown as MediaQueryList

afterEach(() => {
  cleanup()
})
