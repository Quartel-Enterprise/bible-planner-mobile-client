import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import {
  PendingBibleUpdatesContent,
  type PendingBibleUpdate,
  type PendingBibleUpdatesEvents,
} from './PendingBibleUpdatesContent'

function fakeEvents() {
  return {
    handleToggle: vi.fn<(versionId: string) => void>(),
    handleUpdate: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies PendingBibleUpdatesEvents
}

const updates: PendingBibleUpdate[] = [
  { id: 'KJV', name: 'King James', sizeInBytes: 4_560_000, isSelected: true },
  { id: 'WEB', name: 'World English', sizeInBytes: null, isSelected: true },
]

describe('PendingBibleUpdatesContent', () => {
  it('shows a loading status until the updates load', () => {
    render(<PendingBibleUpdatesContent updates={null} events={fakeEvents()} />)

    expect(screen.getByRole('dialog', { name: 'Update available' })).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('lists the updates, each checked, with its size when known', () => {
    render(<PendingBibleUpdatesContent updates={updates} events={fakeEvents()} />)

    expect(screen.getByRole('dialog', { name: 'Updates available' })).toBeTruthy()
    expect(screen.getByRole('checkbox', { name: /King James/ }).getAttribute('aria-checked')).toBe('true')
    expect(screen.getByText('4.5 MB')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Update (2)' })).toBeTruthy()
  })

  it('toggles a version', () => {
    const events = fakeEvents()
    render(<PendingBibleUpdatesContent updates={updates} events={events} />)

    fireEvent.click(screen.getByRole('checkbox', { name: /World English/ }))

    expect(events.handleToggle).toHaveBeenCalledWith('WEB')
  })

  it('updates once, then takes no dismissal', () => {
    const events = fakeEvents()
    render(<PendingBibleUpdatesContent updates={updates.slice(0, 1)} events={events} />)

    const update = screen.getByRole<HTMLButtonElement>('button', { name: 'Update' })
    fireEvent.click(update)
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleUpdate).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
    expect(update.disabled).toBe(true)
  })

  it('can’t update with nothing selected', () => {
    render(
      <PendingBibleUpdatesContent
        updates={updates.map((update) => ({ ...update, isSelected: false }))}
        events={fakeEvents()}
      />,
    )

    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Update' }).disabled).toBe(true)
  })

  it('dismisses once, from Cancel or Escape', () => {
    const events = fakeEvents()
    render(<PendingBibleUpdatesContent updates={updates} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <PendingBibleUpdatesContent updates={updates} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Atualizações disponíveis' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Atualizar (2)' })).toBeTruthy()
  })
})
