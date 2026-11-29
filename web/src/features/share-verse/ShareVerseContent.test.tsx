import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ShareVerseContent } from './ShareVerseContent'
import { aState, fakeShareEvents } from './testData'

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
