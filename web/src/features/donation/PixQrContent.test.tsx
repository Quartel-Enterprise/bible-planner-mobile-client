import { fireEvent, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { PixQrContent, type PixQrEvents } from './PixQrContent'

function fakeEvents() {
  return {
    handleShare: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies PixQrEvents
}

const image = new Uint8Array([137, 80, 78, 71])

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('PixQrContent', () => {
  it('shows a loading status until the code loads', () => {
    render(<PixQrContent shareMessage="Support us" image={undefined} canShare events={fakeEvents()} />)

    expect(screen.getByRole('dialog', { name: 'PIX QR Code' })).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('shows the code with how to use it', () => {
    render(<PixQrContent shareMessage="Support us" image={image} canShare events={fakeEvents()} />)

    const code = screen.getByRole('img', { name: 'PIX QR Code' })
    expect(code.getAttribute('src')).toBe('data:image/png;base64,iVBORw==')
    expect(screen.getByRole('dialog').textContent).toContain('Scan this QR code with your banking app')
  })

  it('stops waiting when the code failed to load', () => {
    render(<PixQrContent shareMessage="Support us" image={null} canShare events={fakeEvents()} />)

    expect(screen.queryByRole('status')).toBeNull()
    expect(screen.queryByRole('img')).toBeNull()
  })

  it('opens the share sheet within the click, with the message read beforehand, and tells the ViewModel', () => {
    const share = vi.fn<(data: ShareData) => Promise<void>>(() => Promise.resolve())
    vi.stubGlobal('navigator', { share })
    const events = fakeEvents()
    render(<PixQrContent shareMessage="Support us" image={image} canShare events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Share' }))

    // Why: checked with no await in between, as the browser needs the call within the click.
    expect(share).toHaveBeenCalledOnce()
    expect(share.mock.calls[0]?.[0].text).toBe('Support us')
    expect(events.handleShare).toHaveBeenCalledOnce()
  })

  it('offers no share until the message is read, or when it failed to be', () => {
    const { rerender } = render(<PixQrContent shareMessage={undefined} image={image} canShare events={fakeEvents()} />)
    expect(screen.queryByRole('button', { name: 'Share' })).toBeNull()

    rerender(<PixQrContent shareMessage={null} image={image} canShare events={fakeEvents()} />)
    expect(screen.queryByRole('button', { name: 'Share' })).toBeNull()
  })

  it('offers no share where the browser can’t share', () => {
    render(<PixQrContent shareMessage="Support us" image={image} canShare={false} events={fakeEvents()} />)

    expect(screen.queryByRole('button', { name: 'Share' })).toBeNull()
  })

  it('closes once, from its button or Escape', () => {
    const events = fakeEvents()
    render(<PixQrContent shareMessage="Support us" image={image} canShare events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <PixQrContent shareMessage="Support us" image={image} canShare events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Código QR PIX' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Cerrar' })).toBeTruthy()
  })
})
