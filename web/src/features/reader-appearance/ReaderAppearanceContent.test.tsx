import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ReaderAppearanceContent } from './ReaderAppearanceContent'
import type { ReaderAppearance, ReaderAppearanceEvents } from './model'

function fakeEvents() {
  return {
    handleFontSizeChange: vi.fn<(fontSize: number) => void>(),
    handleFontSizeChangeFinished: vi.fn<(fontSize: number) => void>(),
    handleFontClick: vi.fn<(font: string) => void>(),
    handleFontMenuToggle: vi.fn<(isExpanded: boolean) => void>(),
    handleNoteIconChange: vi.fn<(isEnabled: boolean) => void>(),
    handleVerticalReadingChange: vi.fn<(isEnabled: boolean) => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies ReaderAppearanceEvents
}

function anAppearance(overrides: Partial<ReaderAppearance> = {}): ReaderAppearance {
  return {
    fontSize: 17.5,
    minFontSize: 14,
    maxFontSize: 24,
    fontSizeStep: 0.5,
    font: 'LORA',
    fonts: ['LORA', 'GARAMOND', 'SYSTEM', 'DYSLEXIC'],
    isFontMenuExpanded: false,
    isNoteIconEnabled: true,
    isVerticalReadingEnabled: false,
    ...overrides,
  }
}

function slider(): HTMLInputElement {
  return screen.getByRole<HTMLInputElement>('slider', { name: 'Text size' })
}

describe('ReaderAppearanceContent', () => {
  it('shows a loading status until the settings arrive', () => {
    render(<ReaderAppearanceContent appearance={null} events={fakeEvents()} />)

    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('sends each size while the slider moves and the last one once it is let go', () => {
    const events = fakeEvents()
    render(<ReaderAppearanceContent appearance={anAppearance()} events={events} />)

    expect(slider().value).toBe('17.5')
    expect(slider().getAttribute('aria-valuetext')).toBe('17.5 px')
    fireEvent.input(slider(), { target: { value: '18' } })
    fireEvent.input(slider(), { target: { value: '19.5' } })
    expect(slider().value).toBe('19.5')
    fireEvent.change(slider())

    expect(events.handleFontSizeChange.mock.calls).toEqual([[18], [19.5]])
    expect(events.handleFontSizeChangeFinished.mock.calls).toEqual([[19.5]])
  })

  it('keeps the size it is let go at until the saved size arrives, then follows the saved one', () => {
    const events = fakeEvents()
    const { rerender } = render(<ReaderAppearanceContent appearance={anAppearance()} events={events} />)

    fireEvent.input(slider(), { target: { value: '19.5' } })
    fireEvent.change(slider())
    expect(slider().value).toBe('19.5')

    rerender(<ReaderAppearanceContent appearance={anAppearance({ fontSize: 19.5 })} events={events} />)
    rerender(<ReaderAppearanceContent appearance={anAppearance({ fontSize: 20 })} events={events} />)

    expect(slider().value).toBe('20')
  })

  it('opens the font list through the ViewModel, which keeps it open', () => {
    const events = fakeEvents()
    const { rerender } = render(<ReaderAppearanceContent appearance={anAppearance()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: /Font/ }))
    expect(events.handleFontMenuToggle.mock.calls).toEqual([[true]])
    expect(screen.queryByRole('radio')).toBeNull()

    rerender(<ReaderAppearanceContent appearance={anAppearance({ isFontMenuExpanded: true })} events={events} />)

    expect(screen.getAllByRole('radio').map((radio) => radio.closest('label')?.textContent)).toEqual([
      'AaLora',
      'AaGaramond',
      'AaSystem',
      'AaDyslexic',
    ])
  })

  it('picks another font, but not the selected one again', () => {
    const events = fakeEvents()
    render(<ReaderAppearanceContent appearance={anAppearance({ isFontMenuExpanded: true })} events={events} />)

    fireEvent.click(screen.getByRole('radio', { name: /Lora/ }))
    fireEvent.click(screen.getByRole('radio', { name: /Garamond/ }))

    expect(events.handleFontClick.mock.calls).toEqual([['GARAMOND']])
  })

  it('switches the note icons and vertical reading', () => {
    const events = fakeEvents()
    render(<ReaderAppearanceContent appearance={anAppearance()} events={events} />)

    fireEvent.click(screen.getByRole('switch', { name: 'Note icon' }))
    fireEvent.click(screen.getByRole('switch', { name: 'Vertical reading' }))

    expect(events.handleNoteIconChange.mock.calls).toEqual([[false]])
    expect(events.handleVerticalReadingChange.mock.calls).toEqual([[true]])
  })

  it('dismisses once from Done', () => {
    const events = fakeEvents()
    render(<ReaderAppearanceContent appearance={anAppearance()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <ReaderAppearanceContent appearance={anAppearance({ font: 'DYSLEXIC' })} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Aparência da leitura' })).toBeTruthy()
    expect(screen.getByRole('button', { name: /Dislexia/ })).toBeTruthy()
  })
})
