import { render } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'

import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { useHeaderHeightVariable } from './useHeaderHeightVariable'

function Header({ height }: { height: number }) {
  const headerRef = useHeaderHeightVariable()
  return (
    <header
      ref={(element) => {
        // Why: jsdom lays nothing out, so the test gives the header the height a browser would measure.
        if (element) Object.defineProperty(element, 'offsetHeight', { configurable: true, value: height })
        headerRef.current = element
      }}
    />
  )
}

function headerHeight(): string {
  return document.documentElement.style.getPropertyValue('--header-height')
}

describe('useHeaderHeightVariable', () => {
  afterEach(() => {
    document.documentElement.style.removeProperty('--header-height')
  })

  it("sets the variable to the top screen's header height", () => {
    render(<Header height={56} />)

    expect(headerHeight()).toBe('56px')
  })

  it('sets it to 0 for a header its own screen hides', () => {
    document.documentElement.style.setProperty('--header-height', '53px')

    render(<Header height={0} />)

    expect(headerHeight()).toBe('0px')
  })

  it('leaves it to the top screen while its own is covered, and takes it back on top', () => {
    document.documentElement.style.setProperty('--header-height', '53px')
    const { rerender } = render(
      <ScreenVisibilityContext value={false}>
        <Header height={56} />
      </ScreenVisibilityContext>,
    )

    expect(headerHeight()).toBe('53px')

    rerender(
      <ScreenVisibilityContext value={true}>
        <Header height={56} />
      </ScreenVisibilityContext>,
    )

    expect(headerHeight()).toBe('56px')
  })
})
