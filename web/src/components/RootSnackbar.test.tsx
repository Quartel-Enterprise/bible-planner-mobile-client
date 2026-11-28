import { act, fireEvent, render, screen } from '@testing-library/react'
import { useState } from 'react'
import { describe, expect, it } from 'vitest'

import { RootSnackbarHost, RootSnackbarProvider, useRootSnackbar } from './RootSnackbar'

function ShowButton({ text }: { text: string }) {
  const show = useRootSnackbar()
  return (
    <button
      type="button"
      onClick={() => {
        show(text)
      }}
    >
      Show
    </button>
  )
}

/** A route that hands its message over and leaves, as a dialog does when its ViewModel closes it. */
function LeavingRoute() {
  const [isOpen, setIsOpen] = useState(true)
  const show = useRootSnackbar()
  if (!isOpen) return null
  return (
    <button
      type="button"
      onClick={() => {
        show('Signed out')
        setIsOpen(false)
      }}
    >
      Leave
    </button>
  )
}

describe('RootSnackbar', () => {
  it('keeps the message of a route that left', () => {
    render(
      <RootSnackbarProvider>
        <LeavingRoute />
      </RootSnackbarProvider>,
    )

    fireEvent.click(screen.getByRole('button', { name: 'Leave' }))

    expect(screen.getByRole('status').textContent).toContain('Signed out')
    fireEvent.click(screen.getByRole('button', { name: 'OK' }))
    expect(screen.getByRole('status').textContent).toBe('')
  })

  it('shows the message inside the last host mounted, keeping the root region in the page, empty', () => {
    const view = render(
      <RootSnackbarProvider>
        <ShowButton text="Session ended" />
        <section aria-label="dialog">
          <RootSnackbarHost />
        </section>
      </RootSnackbarProvider>,
    )
    const [hostRegion, rootRegion] = screen.getAllByRole('status')

    fireEvent.click(screen.getByRole('button', { name: 'Show' }))

    expect(screen.getByRole('region', { name: 'dialog' }).contains(hostRegion ?? null)).toBe(true)
    expect(hostRegion?.textContent).toContain('Session ended')
    expect(rootRegion?.textContent).toBe('')
    act(() => {
      view.rerender(
        <RootSnackbarProvider>
          <ShowButton text="Session ended" />
        </RootSnackbarProvider>,
      )
    })
    expect(screen.getAllByRole('status')).toEqual([rootRegion])
    expect(rootRegion?.textContent).toContain('Session ended')
  })

  it('ignores messages outside the provider', () => {
    render(<ShowButton text="Nowhere" />)

    fireEvent.click(screen.getByRole('button', { name: 'Show' }))

    expect(screen.queryByRole('status')).toBeNull()
  })
})
