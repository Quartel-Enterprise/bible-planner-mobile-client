import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenIdContext, ScreenLabels, ScreenPathContext } from '@/navigation/screenPath'
import { ScreenBreadcrumb } from './ScreenBreadcrumb'

function renderOver(parents: [id: string, label: string][], breadcrumb: React.ReactNode) {
  const labels = new ScreenLabels()
  for (const [id, label] of parents) labels.set(id, label)
  const popTo = vi.fn<(id: string) => void>()
  render(
    <ScreenPathContext value={{ ids: [...parents.map(([id]) => id), 'own'], labels, popTo }}>
      <ScreenIdContext value="own">{breadcrumb}</ScreenIdContext>
    </ScreenPathContext>,
  )
  return { popTo }
}

function items(): HTMLElement[] {
  return within(screen.getByRole('navigation', { name: 'You are here' })).getAllByRole('listitem')
}

describe('ScreenBreadcrumb', () => {
  it('names the screens under it, its groups and itself, the last as the current page', () => {
    renderOver(
      [
        ['main', 'Plans'],
        ['day', 'Day 12'],
      ],
      <ScreenBreadcrumb groups={['Chapter']} current="Judges 4" />,
    )

    expect(items().map((item) => item.textContent)).toEqual(['Plans', 'Day 12', 'Chapter', 'Judges 4'])
    expect(screen.getByText('Judges 4').getAttribute('aria-current')).toBe('page')
    expect(screen.queryByRole('button', { name: 'Chapter' })).toBeNull()
  })

  it('goes back to a screen under it', () => {
    const { popTo } = renderOver(
      [
        ['main', 'Plans'],
        ['day', 'Day 12'],
      ],
      <ScreenBreadcrumb current="Judges 4" />,
    )

    fireEvent.click(screen.getByRole('button', { name: 'Plans' }))
    fireEvent.click(screen.getByRole('button', { name: 'Day 12' }))

    expect(popTo.mock.calls).toEqual([['main'], ['day']])
  })

  it('keeps only the last two names on a phone', () => {
    renderOver(
      [
        ['main', 'Plans'],
        ['day', 'Day 12'],
      ],
      <ScreenBreadcrumb current="Judges 4" />,
    )

    const hiddenOnPhone = items().map((item) => item.className.split(' ').includes('max-md:hidden'))
    expect(hiddenOnPhone).toEqual([true, false, false])
  })

  it('shows the screen alone outside the app, named in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <ScreenBreadcrumb current="Dia 12" />
      </I18nProvider>,
    )

    const breadcrumb = screen.getByRole('navigation', { name: 'Você está em' })
    expect(within(breadcrumb).getAllByRole('listitem').map((item) => item.textContent)).toEqual(['Dia 12'])
  })
})
