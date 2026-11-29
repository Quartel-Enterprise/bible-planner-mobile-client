import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { DeleteHighlightColorContent, type DeleteHighlightColorEvents } from './DeleteHighlightColorContent'

function fakeEvents() {
  return {
    handleConfirm: vi.fn<(shouldKeepHighlights: boolean) => void>(),
    handleCancel: vi.fn<() => void>(),
  } satisfies DeleteHighlightColorEvents
}

describe('DeleteHighlightColorContent', () => {
  it('asks whether to keep the highlights made with the color', () => {
    render(<DeleteHighlightColorContent events={fakeEvents()} />)

    const dialog = screen.getByRole('alertdialog', { name: 'Delete this color?' })
    expect(dialog.textContent).toContain('keep the highlights already made with it')
  })

  it('removes the color keeping its highlights, once', () => {
    const events = fakeEvents()
    render(<DeleteHighlightColorContent events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Delete color, keep highlights' }))
    fireEvent.click(screen.getByRole('button', { name: 'Delete color and highlights' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(events.handleConfirm).toHaveBeenCalledExactlyOnceWith(true)
    expect(events.handleCancel).not.toHaveBeenCalled()
  })

  it('removes the color with its highlights', () => {
    const events = fakeEvents()
    render(<DeleteHighlightColorContent events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Delete color and highlights' }))

    expect(events.handleConfirm).toHaveBeenCalledExactlyOnceWith(false)
  })

  it('cancels from its button or Escape, once', () => {
    const events = fakeEvents()
    render(<DeleteHighlightColorContent events={events} />)

    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleCancel).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <DeleteHighlightColorContent events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('alertdialog', { name: 'Excluir esta cor?' })).toBeTruthy()
  })
})
