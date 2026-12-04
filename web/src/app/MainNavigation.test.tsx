import { fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { MainNavigation, type MainTab, type TabKey } from './MainNavigation'

const allTabs: MainTab[] = [
  { key: 'plans', profileName: null },
  { key: 'books', profileName: null },
  { key: 'profile', profileName: null },
]

function renderNavigation({
  tabs = allTabs,
  currentKey = 'plans',
  onTabSelect = vi.fn<(key: TabKey) => void>(),
}: { tabs?: MainTab[]; currentKey?: TabKey; onTabSelect?: (key: TabKey) => void } = {}) {
  return render(
    <MainNavigation tabs={tabs} currentKey={currentKey} onTabSelect={onTabSelect} header={<header>Header</header>}>
      <p>Tab content</p>
    </MainNavigation>,
  )
}

/** The rail comes first in the page, the bottom bar after the tab. */
function navigations(): { rail: HTMLElement; bottomBar: HTMLElement } {
  const [rail, bottomBar] = screen.getAllByRole('navigation', { name: 'Main navigation' })
  if (!rail || !bottomBar) throw new Error('Expected the rail and the bottom bar')
  return { rail, bottomBar }
}

function buttonTexts(navigation: HTMLElement): (string | null)[] {
  return within(navigation).getAllByRole('button').map((button) => button.textContent)
}

describe('MainNavigation', () => {
  afterEach(() => {
    document.documentElement.style.removeProperty('--bottom-bar-height')
    document.documentElement.style.removeProperty('--rail-width')
  })

  it('lists every tab in both the rail and the bottom bar, around the header and the tab', () => {
    renderNavigation()

    const { rail, bottomBar } = navigations()
    expect(buttonTexts(rail)).toEqual(['Plans', 'Books', 'Profile'])
    expect(buttonTexts(bottomBar)).toEqual(['Plans', 'Books', 'Profile'])
    expect(screen.getByText('Header')).toBeTruthy()
    expect(screen.getByText('Tab content')).toBeTruthy()
  })

  /*
   * Why: jsdom applies no CSS, so which navigation a width shows can only be read from its breakpoint classes here; the
   * web has no browser or screenshot tests yet to check the layout itself.
   */
  it('shows the rail from the tablet up and the bottom bar on a phone only', () => {
    renderNavigation()

    const { rail, bottomBar } = navigations()
    const aside = rail.closest('aside')
    expect(aside?.className.split(' ')).toEqual(expect.arrayContaining(['hidden', 'md:flex']))
    expect(bottomBar.className.split(' ')).toContain('md:hidden')
  })

  it('names the desktop sidebar after the app, hidden on the tablet rail', () => {
    renderNavigation()

    const name = screen.getByText('Bible Planner')
    expect(name.className.split(' ')).toEqual(expect.arrayContaining(['hidden', 'lg:inline']))
  })

  it("keeps the labels of the tablet's icon rail for screen readers only, and shows the bottom bar's", () => {
    renderNavigation()

    const { rail, bottomBar } = navigations()
    const railLabel = within(rail).getByText('Books')
    const bottomBarLabel = within(bottomBar).getByText('Books')
    expect(railLabel.className.split(' ')).toContain('md:max-lg:sr-only')
    expect(bottomBarLabel.className).not.toContain('sr-only')
  })

  it('marks the shown tab as the current page in both navigations', () => {
    renderNavigation({ currentKey: 'books' })

    for (const navigation of Object.values(navigations())) {
      const current = within(navigation)
        .getAllByRole('button')
        .filter((button) => button.getAttribute('aria-current') === 'page')
      expect(current.map((button) => button.textContent)).toEqual(['Books'])
    }
  })

  it('switches to another tab from either navigation, and ignores a click on the shown one', () => {
    const onTabSelect = vi.fn<(key: TabKey) => void>()
    renderNavigation({ onTabSelect })

    const { rail, bottomBar } = navigations()
    fireEvent.click(within(rail).getByRole('button', { name: 'Books' }))
    fireEvent.click(within(bottomBar).getByRole('button', { name: 'Profile' }))
    fireEvent.click(within(rail).getByRole('button', { name: 'Plans' }))
    fireEvent.click(within(bottomBar).getByRole('button', { name: 'Plans' }))

    expect(onTabSelect.mock.calls).toEqual([['books'], ['profile']])
  })

  it('labels the profile tab with the signed in name', () => {
    renderNavigation({ tabs: [{ key: 'plans', profileName: null }, { key: 'profile', profileName: 'Ana' }] })

    expect(buttonTexts(navigations().rail)).toEqual(['Plans', 'Ana'])
  })

  it('labels the profile tab Profile when the signed in name is blank', () => {
    renderNavigation({ tabs: [{ key: 'profile', profileName: '  ' }], currentKey: 'profile' })

    expect(buttonTexts(navigations().bottomBar)).toEqual(['Profile'])
  })

  it('labels the tabs and the navigations in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <MainNavigation tabs={allTabs} currentKey="plans" onTabSelect={vi.fn()} header={null}>
          <p>Tab content</p>
        </MainNavigation>
      </I18nProvider>,
    )

    const navigationsInPortuguese = screen.getAllByRole('navigation', { name: 'Navegação principal' })
    expect(navigationsInPortuguese).toHaveLength(2)
    for (const navigation of navigationsInPortuguese) {
      expect(buttonTexts(navigation)).toEqual(['Planos', 'Livros', 'Perfil'])
    }
  })

  it('draws no navigation, nor its empty landmarks, until the tabs load', () => {
    const onTabSelect = vi.fn<(key: TabKey) => void>()
    const { rerender } = render(
      <MainNavigation tabs={[]} currentKey="plans" onTabSelect={onTabSelect} header={null}>
        <p>Tab content</p>
      </MainNavigation>,
    )

    expect(screen.queryAllByRole('navigation')).toEqual([])
    expect(screen.queryAllByRole('button')).toEqual([])
    expect(document.documentElement.style.getPropertyValue('--bottom-bar-height')).toBe('')

    rerender(
      <MainNavigation tabs={allTabs} currentKey="plans" onTabSelect={onTabSelect} header={null}>
        <p>Tab content</p>
      </MainNavigation>,
    )

    expect(screen.getAllByRole('navigation', { name: 'Main navigation' })).toHaveLength(2)
    expect(document.documentElement.style.getPropertyValue('--bottom-bar-height')).toBe('0px')
  })

  it('reserves the bottom bar height and the rail width for the snackbar while mounted', () => {
    const { unmount } = renderNavigation()

    expect(document.documentElement.style.getPropertyValue('--bottom-bar-height')).toBe('0px')
    expect(document.documentElement.style.getPropertyValue('--rail-width')).toBe('0px')
    unmount()
    expect(document.documentElement.style.getPropertyValue('--bottom-bar-height')).toBe('')
    expect(document.documentElement.style.getPropertyValue('--rail-width')).toBe('')
  })
})
