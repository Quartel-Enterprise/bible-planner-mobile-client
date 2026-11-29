import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ShareVerseImageContent } from './ShareVerseImageContent'
import type { CardContent } from './shareCard'
import { aState, fakeImageEvents } from './testData'

const renderCardPng = vi.hoisted(() => vi.fn<(content: CardContent) => Promise<Int8Array>>())

vi.mock('./shareCard', async (importOriginal) => ({
  ...(await importOriginal<typeof import('./shareCard')>()),
  renderCardPng,
  // Why: jsdom loads no images or fonts, so the preview's assets never arrive.
  cardAssets: () => new Promise(() => undefined),
}))

beforeEach(() => {
  renderCardPng.mockReset()
  // Why: jsdom has no canvas; the preview skips drawing without a context.
  vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue(null)
})

describe('ShareVerseImageContent', () => {
  it('previews the card with the passage', () => {
    render(<ShareVerseImageContent state={aState()} events={fakeImageEvents()} />)

    expect(screen.getByRole('img', { name: 'For God so loved the world — John 3:16 · KJV' })).toBeTruthy()
  })

  it('offers the streak only once there is one, and the mark with a lock for free users', () => {
    const events = fakeImageEvents()
    const { rerender } = render(<ShareVerseImageContent state={aState()} events={events} />)

    expect(screen.queryByRole('button', { name: 'Add streak' })).toBeNull()
    rerender(<ShareVerseImageContent state={aState({ streakDays: 4, isStreakShown: true })} events={events} />)
    fireEvent.click(screen.getByRole('button', { name: 'Remove streak' }))
    fireEvent.click(screen.getByRole('button', { name: 'Remove mark' }))

    expect(events.handleStreakToggleClick).toHaveBeenCalledOnce()
    expect(events.handleWatermarkToggleClick).toHaveBeenCalledOnce()
  })

  it('says the mark can come back once it is off', () => {
    render(
      <ShareVerseImageContent
        state={aState({ isProUser: true, isWatermarkShown: false })}
        events={fakeImageEvents()}
      />,
    )

    expect(screen.getByRole('button', { name: 'Show mark' })).toBeTruthy()
  })

  it('picks a font and a preset background, marking the selected ones', () => {
    const events = fakeImageEvents()
    render(<ShareVerseImageContent state={aState()} events={events} />)

    const fonts = screen.getByRole('group', { name: 'Typography' })
    expect(within(fonts).getByRole('button', { name: 'Lora' }).getAttribute('aria-pressed')).toBe('true')
    fireEvent.click(within(fonts).getByRole('button', { name: 'Caveat' }))
    const backgrounds = screen.getByRole('group', { name: 'Background' })
    expect(within(backgrounds).getByRole('button', { name: 'Violet' }).getAttribute('aria-pressed')).toBe('true')
    fireEvent.click(within(backgrounds).getByRole('button', { name: 'Parchment' }))

    expect(events.handleFontClick.mock.calls).toEqual([['CAVEAT']])
    expect(events.handleBackgroundClick.mock.calls).toEqual([['PARCHMENT']])
  })

  it('locks the custom color for free users, still sending the tap the ViewModel answers with the paywall', () => {
    const events = fakeImageEvents()
    const { rerender } = render(<ShareVerseImageContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Custom color, Pro only' }))
    rerender(<ShareVerseImageContent state={aState({ isProUser: true })} events={events} />)
    fireEvent.click(screen.getByRole('button', { name: 'Custom color' }))

    expect(events.handleCustomColorClick).toHaveBeenCalledTimes(2)
  })

  it('leaves out the photo background, which the web cannot open', () => {
    render(<ShareVerseImageContent state={aState({ isProUser: true })} events={fakeImageEvents()} />)

    expect(screen.queryByRole('button', { name: /Photo background/ })).toBeNull()
  })

  it('sends each step of the open color picker', () => {
    const events = fakeImageEvents()
    render(
      <ShareVerseImageContent
        state={aState({ isProUser: true, background: 'custom', isColorPickerOpen: true })}
        events={events}
      />,
    )

    fireEvent.change(screen.getByRole('slider', { name: 'Hue' }), { target: { value: '120' } })
    fireEvent.change(screen.getByRole('slider', { name: 'Lightness' }), { target: { value: '70' } })

    expect(events.handleCustomColorChange.mock.calls).toEqual([
      [120, 42],
      [120, 70],
    ])
    expect(screen.getByRole<HTMLInputElement>('slider', { name: 'Lightness' }).max).toBe('80')
  })

  it('draws the card and hands its PNG to the share or the download', async () => {
    const events = fakeImageEvents()
    const png = new Int8Array([1, 2, 3])
    renderCardPng.mockResolvedValue(png)
    render(<ShareVerseImageContent state={aState({ isStreakShown: true, streakDays: 3 })} events={events} />)

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: 'Share' }))
      await Promise.resolve()
    })
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: 'Save image' }))
      await Promise.resolve()
    })

    expect(events.handleShareImageReady.mock.calls).toEqual([[png]])
    expect(events.handleDownloadImageReady.mock.calls).toEqual([[png]])
    expect(renderCardPng.mock.calls[0]?.[0]).toMatchObject({
      quote: 'For God so loved the world',
      streakText: '3 days in a row',
      watermarkText: 'Bible Planner',
      font: 'LORA',
    })
  })

  it('keeps the share buttons off until the passage loads', () => {
    render(<ShareVerseImageContent state={aState({ isReady: false })} events={fakeImageEvents()} />)

    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Share' }).disabled).toBe(true)
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Save image' }).disabled).toBe(true)
  })

  it('dismisses once from Done', () => {
    const events = fakeImageEvents()
    render(<ShareVerseImageContent state={null} events={events} />)

    expect(screen.getByRole('status').textContent).toBe('Loading')
    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <ShareVerseImageContent state={aState({ streakDays: 1 })} events={fakeImageEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Compartilhar como imagem' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Adicionar sequência' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Cor personalizada, Só no Pro' })).toBeTruthy()
  })
})
