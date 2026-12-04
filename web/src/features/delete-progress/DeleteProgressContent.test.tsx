import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { DeleteProgressContent, type DeleteProgressEvents } from './DeleteProgressContent'

function fakeEvents() {
  return { handleConfirm: vi.fn<() => void>(), handleCancel: vi.fn<() => void>() } satisfies DeleteProgressEvents
}

function renderContent(status: string | null, errorCount = 0, events = fakeEvents(), isSignedIn = true) {
  const view = render(
    <DeleteProgressContent status={status} isSignedIn={isSignedIn} errorCount={errorCount} events={events} />,
  )
  const rerender = (next: string, nextErrorCount = errorCount) => {
    view.rerender(
      <DeleteProgressContent status={next} isSignedIn={isSignedIn} errorCount={nextErrorCount} events={events} />,
    )
  }
  return { events, rerender }
}

describe('DeleteProgressContent', () => {
  it('lists what goes and what stays, and confirms once', () => {
    const { events } = renderContent('idle')

    const dialog = screen.getByRole('alertdialog', { name: 'Delete all progress?' })
    expect(dialog.textContent).toContain('Chapters you have read and your reading streak')
    expect(dialog.textContent).toContain('Your account, subscription and preferences are kept')
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleConfirm).toHaveBeenCalledOnce()
    expect(events.handleCancel).not.toHaveBeenCalled()
  })

  it('mentions neither the cloud nor an account when nobody is signed in', () => {
    renderContent('idle', 0, fakeEvents(), false)

    const dialog = screen.getByRole('alertdialog', { name: 'Delete all progress?' })
    expect(dialog.textContent).toContain('This removes from this device:')
    expect(dialog.textContent).toContain('Your subscription and preferences are kept')
    expect(dialog.textContent).not.toContain('cloud')
    expect(dialog.textContent).not.toContain('account')
  })

  it('cancels from Escape', () => {
    const { events } = renderContent('idle')

    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(events.handleCancel).toHaveBeenCalledOnce()
  })

  it('shows the reset and its end, without actions', () => {
    const { rerender } = renderContent('loading')

    expect(screen.getByRole('status').textContent).toBe('Deleting your progress…')
    expect(screen.queryByRole('button')).toBeNull()
    rerender('success')
    expect(screen.getByRole('status').textContent).toBe('Progress deleted')
  })

  it('asks again after a failed reset, even one that never reported loading', () => {
    const { events, rerender } = renderContent('idle')
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))
    rerender('idle', 1)

    expect(screen.getByRole('alert').textContent).toBe('Something went wrong. Please try again.')
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))

    expect(events.handleConfirm).toHaveBeenCalledTimes(2)
  })

  it('draws nothing until the first state', () => {
    renderContent(null)

    expect(screen.queryByRole('alertdialog')).toBeNull()
  })
})
