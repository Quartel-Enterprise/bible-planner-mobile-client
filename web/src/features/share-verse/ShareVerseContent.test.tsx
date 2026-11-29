import { fireEvent, render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { RootSnackbarProvider } from '@/components/RootSnackbar'
import { I18nProvider } from '@/i18n/I18nProvider'
import { ShareVerseContent } from './ShareVerseContent'
import type { ShareOutcome } from './sharing'
import { aState, fakeShareEvents } from './testData'

const shareText = vi.hoisted(() => vi.fn<(text: string) => Promise<ShareOutcome>>())

vi.mock('./sharing', () => ({ shareText }))

beforeEach(() => {
  shareText.mockReset().mockResolvedValue('shared')
})

describe('ShareVerseContent', () => {
  it('shows the reference and shares as text or opens the image composer', () => {
    const events = fakeShareEvents()
    render(<ShareVerseContent state={aState()} events={events} />)

    const dialog = screen.getByRole('dialog', { name: 'Share' })
    expect(dialog.textContent).toContain('John 3:16')
    fireEvent.click(screen.getByRole('button', { name: /As text/ }))
    fireEvent.click(screen.getByRole('button', { name: /As an image/ }))

    expect(events.handleShareAsTextClick).toHaveBeenCalledOnce()
    expect(events.handleShareAsImageClick).toHaveBeenCalledOnce()
  })

  it('shares the state text from the click itself, before telling the ViewModel', () => {
    const events = fakeShareEvents()
    events.handleShareAsTextClick.mockImplementation(() => {
      expect(shareText).toHaveBeenCalledWith('John 3:16 KJV\nFor God so loved the world')
    })
    render(<ShareVerseContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: /As text/ }))

    expect(shareText).toHaveBeenCalledOnce()
    expect(events.handleShareAsTextClick).toHaveBeenCalledOnce()
  })

  it('says the text was copied, or that it could not be shared at all', async () => {
    shareText.mockResolvedValueOnce('copied').mockResolvedValueOnce('failed')
    render(
      <RootSnackbarProvider>
        <ShareVerseContent state={aState()} events={fakeShareEvents()} />
      </RootSnackbarProvider>,
    )

    fireEvent.click(screen.getByRole('button', { name: /As text/ }))
    expect(await screen.findByText('Copied to the clipboard')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /As text/ }))
    expect(await screen.findByText("Couldn't share the text")).toBeTruthy()
  })

  it('opens the image composer once on a double click, and again once focus is back in the sheet', () => {
    const events = fakeShareEvents()
    render(<ShareVerseContent state={aState()} events={events} />)
    const asImage = screen.getByRole('button', { name: /As an image/ })

    fireEvent.click(asImage)
    fireEvent.click(asImage)
    expect(events.handleShareAsImageClick).toHaveBeenCalledOnce()

    // Why: the composer hands focus back to the sheet as it closes.
    fireEvent.focusIn(screen.getByRole('button', { name: 'Done' }))
    fireEvent.click(asImage)
    expect(events.handleShareAsImageClick).toHaveBeenCalledTimes(2)
  })

  it('keeps both options off until the passage loads', () => {
    const events = fakeShareEvents()
    const { rerender } = render(<ShareVerseContent state={null} events={events} />)

    expect(screen.getByRole<HTMLButtonElement>('button', { name: /As text/ }).disabled).toBe(true)
    rerender(<ShareVerseContent state={aState({ isReady: false, reference: '' })} events={events} />)
    expect(screen.getByRole<HTMLButtonElement>('button', { name: /As an image/ }).disabled).toBe(true)
    fireEvent.click(screen.getByRole('button', { name: /As text/ }))

    expect(events.handleShareAsTextClick).not.toHaveBeenCalled()
  })

  it('dismisses once from Done', () => {
    const events = fakeShareEvents()
    render(<ShareVerseContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <ShareVerseContent state={aState()} events={fakeShareEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Compartir' })).toBeTruthy()
    expect(screen.getByRole('button', { name: /Como imagen/ })).toBeTruthy()
  })
})
