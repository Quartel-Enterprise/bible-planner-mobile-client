import { act, fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { AppSnackbarProvider, useShowAppSnackbar } from './AppSnackbar'

function Sender({ text }: { text: string }) {
  const show = useShowAppSnackbar()
  return (
    <button
      type="button"
      onClick={() => {
        show(text)
      }}
    >
      Send
    </button>
  )
}

describe('AppSnackbarProvider', () => {
  it('shows the message a descendant sends until it is dismissed', () => {
    render(
      <AppSnackbarProvider>
        <Sender text="Custom color removed" />
      </AppSnackbarProvider>,
    )

    expect(screen.getByRole('status').textContent).toBe('')
    fireEvent.click(screen.getByRole('button', { name: 'Send' }))
    expect(screen.getByRole('status').textContent).toContain('Custom color removed')
    act(() => {
      fireEvent.click(screen.getByRole('button', { name: 'OK' }))
    })
    expect(screen.getByRole('status').textContent).toBe('')
  })

  it('does nothing outside a provider', () => {
    render(<Sender text="Lost" />)

    fireEvent.click(screen.getByRole('button', { name: 'Send' }))

    expect(screen.queryByRole('status')).toBeNull()
  })
})
