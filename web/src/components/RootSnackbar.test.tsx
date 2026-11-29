import { act, fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { RootSnackbarProvider, useRootSnackbar } from './RootSnackbar'

function ShowButton({ text }: { text: string }) {
  const show = useRootSnackbar()
  return (
    <button
      type="button"
      onClick={() => {
        show(text, 'OK')
      }}
    >
      Show
    </button>
  )
}

describe('RootSnackbarProvider', () => {
  it('shows a message a screen sends, until it is dismissed', () => {
    const { rerender } = render(
      <RootSnackbarProvider>
        <ShowButton text="Turned off" />
      </RootSnackbarProvider>,
    )
    expect(screen.getByRole('status').textContent).toBe('')

    fireEvent.click(screen.getByRole('button', { name: 'Show' }))
    // Why: the message outlives the screen that sent it, as a dialog route that closes with it does.
    rerender(<RootSnackbarProvider>{null}</RootSnackbarProvider>)
    expect(screen.getByRole('status').textContent).toContain('Turned off')

    act(() => {
      fireEvent.click(screen.getByRole('button', { name: 'OK' }))
    })
    expect(screen.getByRole('status').textContent).toBe('')
  })
})
