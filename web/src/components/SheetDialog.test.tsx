import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { SheetDialog } from './SheetDialog'

function renderSheet(onDismiss = vi.fn<() => void>()) {
  render(
    <ScreenVisibilityContext value>
      <SheetDialog title="Theme" doneLabel="Done" onDismiss={onDismiss}>
        <p>Its content</p>
      </SheetDialog>
    </ScreenVisibilityContext>,
  )
  return onDismiss
}

describe('SheetDialog', () => {
  it('reads its title, then its content, then Done', () => {
    renderSheet()

    const dialog = screen.getByRole('dialog', { name: 'Theme' })
    expect(dialog.textContent).toBe('ThemeIts contentDone')
  })

  it('draws Done outlined, so the dialog keeps no filled button of its own', () => {
    renderSheet()

    const classes = screen.getByRole('button', { name: 'Done' }).className.split(' ')
    expect(classes).toContain('border')
    expect(classes).not.toContain('bg-primary')
  })

  it('only asks to be dismissed, from Done and from Escape', () => {
    const onDismiss = renderSheet()

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(onDismiss).toHaveBeenCalledTimes(2)
  })
})
