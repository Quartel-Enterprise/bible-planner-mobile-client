import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import type { RenameDeviceEvents } from './model'
import { RenameDeviceContent } from './RenameDeviceContent'

function fakeEvents() {
  return {
    handleConfirm: vi.fn<(newName: string) => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies RenameDeviceEvents
}

describe('RenameDeviceContent', () => {
  it('starts from the current name, focused, and saves what the user types with Enter', () => {
    const events = fakeEvents()
    render(<RenameDeviceContent currentName="Pixel 9" events={events} />)

    const field = screen.getByRole('textbox', { name: 'Device name' })
    expect((field as HTMLInputElement).value).toBe('Pixel 9')
    expect(document.activeElement).toBe(field)
    fireEvent.change(field, { target: { value: 'Work phone' } })
    fireEvent.submit(field)

    expect(events.handleConfirm).toHaveBeenCalledExactlyOnceWith('Work phone')
  })

  it('keeps Save off while the name is blank', () => {
    const events = fakeEvents()
    render(<RenameDeviceContent currentName="Pixel 9" events={events} />)

    fireEvent.change(screen.getByRole('textbox'), { target: { value: '   ' } })
    const save = screen.getByRole('button', { name: 'Save' })
    expect((save as HTMLButtonElement).disabled).toBe(true)
    fireEvent.submit(save)

    expect(events.handleConfirm).not.toHaveBeenCalled()
  })

  it('cancels once, from its button or Escape, after which Save does nothing', () => {
    const events = fakeEvents()
    render(<RenameDeviceContent currentName="Pixel 9" events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
    expect(events.handleConfirm).not.toHaveBeenCalled()
  })
})
