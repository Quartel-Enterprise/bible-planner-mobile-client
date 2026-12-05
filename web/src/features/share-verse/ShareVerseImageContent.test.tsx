import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { RootSnackbarProvider } from '@/components/RootSnackbar'
import { I18nProvider } from '@/i18n/I18nProvider'
import { ShareVerseImageContent } from './ShareVerseImageContent'
import type { CardContent } from './shareCard'
import type { ShareOutcome } from './sharing'
import { aState, fakeImageEvents } from './testData'

const renderCardPng = vi.hoisted(() => vi.fn<(content: CardContent) => Promise<Int8Array>>())
const shareImage = vi.hoisted(() =>
  vi.fn<(imageBytes: Int8Array, text: string, fileName: string) => Promise<ShareOutcome>>(),
)

vi.mock('./sharing', () => ({ shareImage }))

vi.mock('./shareCard', async (importOriginal) => ({
  ...(await importOriginal<typeof import('./shareCard')>()),
  renderCardPng,
  // Why: jsdom loads no images or fonts, so the preview's assets never arrive.
  cardAssets: () => new Promise(() => undefined),
}))

// Why: lets the PNG drawn ahead of the click resolve.
async function flush() {
  await act(async () => {
    await Promise.resolve()
    await Promise.resolve()
  })
}

beforeEach(() => {
  renderCardPng.mockReset().mockReturnValue(new Promise(() => undefined))
  shareImage.mockReset().mockResolvedValue('shared')
  vi.spyOn(console, 'error').mockImplementation(() => undefined)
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

  it('keeps Share the only filled button, with Save outlined and the chosen font on a neutral surface', () => {
    render(<ShareVerseImageContent state={aState()} events={fakeImageEvents()} />)

    const classesOf = (name: string) => screen.getByRole('button', { name }).className.split(' ')
    expect(classesOf('Share')).toContain('bg-primary')
    expect(classesOf('Save image')).toContain('border')
    expect(classesOf('Save image')).not.toContain('bg-primary')
    expect(classesOf('Lora')).toEqual(expect.arrayContaining(['bg-muted', 'border-foreground']))
    expect(classesOf('Lora').some((name) => name.startsWith('bg-primary'))).toBe(false)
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

  it('draws the card ahead and, on Share, shares that PNG from the click before handing it to the ViewModel', async () => {
    const events = fakeImageEvents()
    const png = new Int8Array([1, 2, 3])
    renderCardPng.mockResolvedValue(png)
    events.handleShareImageReady.mockImplementation(() => {
      expect(shareImage).toHaveBeenCalledOnce()
    })
    render(<ShareVerseImageContent state={aState({ isStreakShown: true, streakDays: 3 })} events={events} />)
    await flush()

    fireEvent.click(screen.getByRole('button', { name: 'Share' }))

    expect(shareImage.mock.calls).toEqual([
      [png, 'John 3:16 KJV\nFor God so loved the world', 'bible_planner_john_3_16.png'],
    ])
    expect(events.handleShareImageReady.mock.calls).toEqual([[png]])
    expect(renderCardPng).toHaveBeenCalledOnce()
    expect(renderCardPng.mock.calls[0]?.[0]).toMatchObject({
      quote: 'For God so loved the world',
      streakText: '3 days in a row',
      watermarkText: 'Bible Planner',
      font: 'LORA',
    })
  })

  it('hands the drawn PNG to the ViewModel on Save, without sharing it', async () => {
    const events = fakeImageEvents()
    const png = new Int8Array([4])
    renderCardPng.mockResolvedValue(png)
    render(<ShareVerseImageContent state={aState()} events={events} />)
    await flush()

    fireEvent.click(screen.getByRole('button', { name: 'Save image' }))

    expect(events.handleDownloadImageReady.mock.calls).toEqual([[png]])
    expect(shareImage).not.toHaveBeenCalled()
  })

  it('draws the card again when the state changes, sharing only the PNG of the card shown', async () => {
    const events = fakeImageEvents()
    const first = new Int8Array([1])
    const second = new Int8Array([2])
    renderCardPng.mockResolvedValueOnce(first).mockResolvedValueOnce(second)
    const { rerender } = render(<ShareVerseImageContent state={aState()} events={events} />)
    await flush()

    rerender(<ShareVerseImageContent state={aState({ font: 'CAVEAT' })} events={events} />)
    await flush()
    fireEvent.click(screen.getByRole('button', { name: 'Share' }))

    expect(renderCardPng.mock.calls.map(([content]) => content.font)).toEqual(['LORA', 'CAVEAT'])
    expect(events.handleShareImageReady.mock.calls).toEqual([[second]])
  })

  it('says the image was saved when the share fell back to the download', async () => {
    renderCardPng.mockResolvedValue(new Int8Array([1]))
    shareImage.mockResolvedValue('downloaded')
    render(
      <RootSnackbarProvider>
        <ShareVerseImageContent state={aState()} events={fakeImageEvents()} />
      </RootSnackbarProvider>,
    )
    await flush()

    fireEvent.click(screen.getByRole('button', { name: 'Share' }))

    expect(await screen.findByText('Image saved')).toBeTruthy()
  })

  it('says the image could not be created when the card fails to draw, even on a retry', async () => {
    const events = fakeImageEvents()
    renderCardPng.mockRejectedValue(new Error('The canvas gave no PNG'))
    render(
      <RootSnackbarProvider>
        <ShareVerseImageContent state={aState()} events={events} />
      </RootSnackbarProvider>,
    )
    await flush()

    fireEvent.click(screen.getByRole('button', { name: 'Share' }))

    expect(await screen.findByText("Couldn't create the image")).toBeTruthy()
    expect(renderCardPng).toHaveBeenCalledTimes(2)
    expect(events.handleShareImageReady).not.toHaveBeenCalled()
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Share' }).disabled).toBe(false)
  })

  it('waits for a PNG still being drawn when clicked early, then shares it', async () => {
    const events = fakeImageEvents()
    const png = new Int8Array([7])
    let finish: (imageBytes: Int8Array) => void = () => undefined
    renderCardPng.mockReturnValue(
      new Promise((resolve) => {
        finish = resolve
      }),
    )
    render(<ShareVerseImageContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Share' }))
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Share' }).disabled).toBe(true)
    finish(png)
    await flush()

    expect(events.handleShareImageReady.mock.calls).toEqual([[png]])
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Share' }).disabled).toBe(false)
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
