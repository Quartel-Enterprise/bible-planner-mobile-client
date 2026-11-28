import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ChoiceList } from './ChoiceList'

const choices = [
  { value: 'en', label: 'English' },
  { value: 'pt-BR', label: 'Portuguese (Brazil)' },
  { value: 'es', label: 'Spanish' },
]

function renderList(value = 'en') {
  const onSelect = vi.fn<(value: string) => void>()
  render(<ChoiceList label="Language" value={value} choices={choices} onSelect={onSelect} />)
  return onSelect
}

function option(name: string): HTMLElement {
  return screen.getByRole('option', { name })
}

describe('ChoiceList', () => {
  it('marks the selected choice and makes it the one tab stop', () => {
    renderList('pt-BR')

    expect(screen.getByRole('listbox', { name: 'Language' })).toBeTruthy()
    expect(option('Portuguese (Brazil)').getAttribute('aria-selected')).toBe('true')
    expect(option('English').getAttribute('aria-selected')).toBe('false')
    expect(screen.getAllByRole('option').map((element) => element.tabIndex)).toEqual([-1, 0, -1])
  })

  it('moves the focus with the arrow keys, Home and End without selecting', () => {
    const onSelect = renderList('en')
    option('English').focus()

    fireEvent.keyDown(option('English'), { key: 'ArrowDown' })
    expect(document.activeElement).toBe(option('Portuguese (Brazil)'))
    fireEvent.keyDown(option('Portuguese (Brazil)'), { key: 'ArrowDown' })
    expect(document.activeElement).toBe(option('Spanish'))
    fireEvent.keyDown(option('Spanish'), { key: 'ArrowDown' })
    expect(document.activeElement).toBe(option('English'))
    fireEvent.keyDown(option('English'), { key: 'ArrowUp' })
    expect(document.activeElement).toBe(option('Spanish'))
    fireEvent.keyDown(option('Spanish'), { key: 'Home' })
    expect(document.activeElement).toBe(option('English'))
    fireEvent.keyDown(option('English'), { key: 'End' })
    expect(document.activeElement).toBe(option('Spanish'))

    expect(onSelect).not.toHaveBeenCalled()
    expect(option('Spanish').tabIndex).toBe(0)
  })

  it('selects with Enter, Space or a click', () => {
    const onSelect = renderList('en')

    fireEvent.keyDown(option('Spanish'), { key: 'Enter' })
    fireEvent.keyDown(option('Portuguese (Brazil)'), { key: ' ' })
    fireEvent.click(option('Spanish'))

    expect(onSelect.mock.calls).toEqual([['es'], ['pt-BR'], ['es']])
  })

  it('ignores the choice already selected', () => {
    const onSelect = renderList('en')

    fireEvent.click(option('English'))
    fireEvent.keyDown(option('English'), { key: 'Enter' })

    expect(onSelect).not.toHaveBeenCalled()
  })
})
