import { fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { VerseSelectionContent } from './VerseSelectionContent'
import type { VerseSelectionState } from './model'
import { aSelection, bookNames, fakeEvents } from './testData'

function renderPanel(state: VerseSelectionState, events = fakeEvents()) {
  const view = render(<VerseSelectionContent state={state} bookNames={bookNames} events={events} />)
  return { events, ...view }
}

function palette(): HTMLElement {
  return screen.getByRole('group', { name: 'Highlight color' })
}

const custom = { key: 'c:200:60', hue: 200, lightness: 60 }

describe('VerseSelectionContent', () => {
  afterEach(() => {
    document.documentElement.style.removeProperty('--bottom-overlay-height')
  })

  it('names the panel by the selected verses and closes it once, from its button or Escape', () => {
    const { events } = renderPanel(aSelection())

    const panel = screen.getByRole('region', { name: 'Genesis 3:1-2, 5' })
    expect(within(panel).getByRole('heading', { level: 2 }).textContent).toBe('Genesis 3:1-2, 5')
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('button', { name: 'Copy' }), { key: 'Escape' })

    expect(events.handleClose).toHaveBeenCalledOnce()
  })

  it('closes on Escape from inside the panel', () => {
    const { events } = renderPanel(aSelection())

    fireEvent.keyDown(screen.getByRole('button', { name: 'Teal' }), { key: 'Escape' })

    expect(events.handleClose).toHaveBeenCalledOnce()
  })

  it('closes on Escape with the focus outside the panel, on the verse just clicked', () => {
    const verse = document.body.appendChild(document.createElement('span'))
    verse.tabIndex = 0
    const { events } = renderPanel(aSelection())

    verse.focus()
    fireEvent.keyDown(verse, { key: 'Escape' })

    expect(events.handleClose).toHaveBeenCalledOnce()
    verse.remove()
  })

  it('leaves an Escape that a menu or dialog over the page already handled', () => {
    const dialog = document.body.appendChild(document.createElement('div'))
    dialog.addEventListener('keydown', (event) => {
      event.preventDefault()
    })
    const { events, unmount } = renderPanel(aSelection())

    fireEvent.keyDown(dialog, { key: 'Escape' })
    unmount()
    fireEvent.keyDown(document.body, { key: 'Escape' })

    expect(events.handleClose).not.toHaveBeenCalled()
    dialog.remove()
  })

  it('runs the copy click handler before sending the copy, inside the click', () => {
    const calls: string[] = []
    const events = fakeEvents()
    events.handleCopyClick.mockImplementation(() => {
      calls.push('event')
    })
    render(
      <VerseSelectionContent
        state={aSelection()}
        bookNames={bookNames}
        events={events}
        onCopyClick={() => {
          calls.push('copy started')
        }}
      />,
    )

    fireEvent.click(screen.getByRole('button', { name: 'Copy' }))

    expect(calls).toEqual(['copy started', 'event'])
  })

  it('reserves its height at the page bottom while it shows', () => {
    const { unmount } = renderPanel(aSelection())

    expect(document.documentElement.style.getPropertyValue('--bottom-overlay-height')).toBe('0px')
    unmount()
    expect(document.documentElement.style.getPropertyValue('--bottom-overlay-height')).toBe('')
  })

  it('applies a preset, pressing the one the selection has, and sends a locked one to the paywall', () => {
    const { events } = renderPanel(aSelection({ activeColorKey: 'green' }))

    expect(within(palette()).getByRole('button', { name: 'Green', pressed: true })).toBeTruthy()
    fireEvent.click(within(palette()).getByRole('button', { name: 'Teal', pressed: false }))
    fireEvent.click(within(palette()).getByRole('button', { name: 'Pink, Pro only' }))

    expect(events.handleColorClick).toHaveBeenCalledExactlyOnceWith('teal')
    expect(events.handleLockedColorClick).toHaveBeenCalledOnce()
  })

  it('opens the custom color picker from its button, which says when it needs Pro', () => {
    const { events, rerender } = renderPanel(aSelection())

    fireEvent.click(within(palette()).getByRole('button', { name: 'Add custom color, Pro only' }))
    expect(events.handleCustomColorPickerOpen).toHaveBeenCalledOnce()

    rerender(<VerseSelectionContent state={aSelection({ isProUser: true })} bookNames={bookNames} events={events} />)
    expect(within(palette()).getByRole('button', { name: 'Add custom color' })).toBeTruthy()
  })

  it('names each custom color apart from the others and from the picker button', () => {
    const other = { key: 'c:20:50', hue: 20, lightness: 50 }
    renderPanel(aSelection({ customColors: [custom, other], isProUser: true }))

    const names = within(palette())
      .getAllByRole('button')
      .slice(-3)
      .map((button) => button.getAttribute('aria-label'))
    expect(names).toEqual(['Custom color 1', 'Custom color 2', 'Add custom color'])
  })

  it('applies a custom color on a click and asks to remove it from its context menu or the Delete key', () => {
    const { events } = renderPanel(aSelection({ customColors: [custom], activeColorKey: custom.key }))

    const swatch = within(palette()).getByRole('button', { name: 'Custom color 1', pressed: true })
    fireEvent.click(swatch)
    fireEvent.keyDown(swatch, { key: 'Delete' })
    fireEvent.contextMenu(swatch)
    fireEvent.click(screen.getByRole('menuitem', { name: 'Remove from the palette' }))

    expect(events.handleColorClick).toHaveBeenCalledExactlyOnceWith(custom.key)
    expect(events.handleCustomColorRemoveClick.mock.calls).toEqual([[custom.key], [custom.key]])
    expect(screen.getByText('Right-click or press and hold a custom color to remove it from the palette')).toBeTruthy()
  })

  it('skips the click that ends a long press opening the context menu', () => {
    const { events } = renderPanel(aSelection({ customColors: [custom] }))

    const swatch = within(palette()).getByRole('button', { name: 'Custom color 1' })
    fireEvent.contextMenu(swatch)
    fireEvent.click(swatch)

    expect(events.handleColorClick).not.toHaveBeenCalled()
  })

  it('mixes a custom color from the picker and applies or cancels it', () => {
    const { events } = renderPanel(aSelection({ customColorPicker: { hue: 265, lightness: 62 } }))

    const hue = screen.getByRole('slider', { name: 'Hue' })
    const lightness = screen.getByRole('slider', { name: 'Lightness' })
    expect((hue as HTMLInputElement).value).toBe('265')
    expect(lightness.getAttribute('min')).toBe('30')
    expect(lightness.getAttribute('max')).toBe('85')
    fireEvent.change(hue, { target: { value: '120' } })
    fireEvent.change(lightness, { target: { value: '40' } })
    fireEvent.click(screen.getByRole('button', { name: 'Apply color' }))
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleCustomColorChange.mock.calls).toEqual([
      [120, 62],
      [120, 40],
    ])
    expect(events.handleCustomColorApply).toHaveBeenCalledOnce()
    expect(events.handleCustomColorCancel).toHaveBeenCalledOnce()
  })

  it('saves, opens the note, shares and copies, showing when saved or noted', () => {
    const { events, rerender } = renderPanel(aSelection())

    fireEvent.click(screen.getByRole('button', { name: 'Save', pressed: false }))
    fireEvent.click(screen.getByRole('button', { name: 'Note', pressed: false }))
    fireEvent.click(screen.getByRole('button', { name: 'Share' }))
    fireEvent.click(screen.getByRole('button', { name: 'Copy' }))
    rerender(
      <VerseSelectionContent
        state={aSelection({ isSelectionSaved: true, hasNote: true })}
        bookNames={bookNames}
        events={events}
      />,
    )

    expect(events.handleToggleSavedClick).toHaveBeenCalledOnce()
    expect(events.handleNoteClick).toHaveBeenCalledOnce()
    expect(events.handleShareClick).toHaveBeenCalledOnce()
    expect(events.handleCopyClick).toHaveBeenCalledOnce()
    expect(screen.getByRole('button', { name: 'Saved', pressed: true })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'View note', pressed: true })).toBeTruthy()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <VerseSelectionContent state={aSelection()} bookNames={bookNames} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('button', { name: 'Fechar' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Rosa, Só no Pro' })).toBeTruthy()
  })
})
