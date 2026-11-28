import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { BibleVersionContent } from './BibleVersionContent'
import { aState, aVersion, fakeEvents } from './testData'

function sheet(): HTMLElement {
  return screen.getByRole('dialog', { name: 'Bible Version' })
}

function rowOf(name: string): HTMLElement {
  const radio = screen.getByRole('radio', { name: new RegExp(name) })
  const row = radio.closest('label')?.parentElement
  if (!row) throw new Error(`No row for ${name}`)
  return row
}

describe('BibleVersionContent', () => {
  it('shows a loading status until the versions load', () => {
    render(<BibleVersionContent state={null} events={fakeEvents()} />)

    expect(within(sheet()).getByRole('status').textContent).toBe('Loading')
  })

  it('offers a retry when the versions fail to load', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState({ status: 'error', groups: [] })} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Try Again' }))

    expect(events.handleRetry).toHaveBeenCalledOnce()
  })

  it('groups the versions by language, with the selected one checked', () => {
    render(<BibleVersionContent state={aState()} events={fakeEvents()} />)

    expect(screen.getAllByRole('heading', { level: 3 }).map((heading) => heading.textContent)).toEqual([
      'Portuguese (Brazil)',
      'English',
    ])
    expect(screen.getByRole('radio', { name: /Almeida Corrigida Fiel/ }).getAttribute('aria-checked')).toBe('true')
    expect(screen.getByRole('radio', { name: /King James Version/ }).getAttribute('aria-checked')).toBe('false')
  })

  it('selects another version, but not the selected one again', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('radio', { name: /Almeida Corrigida Fiel/ }))
    fireEvent.click(screen.getByRole('radio', { name: /King James Version/ }))

    expect(events.handleSelect.mock.calls).toEqual([['KJV']])
  })

  it('offers the actions each download state allows', () => {
    const events = fakeEvents()
    const state = aState({
      groups: [
        {
          language: 'ENGLISH',
          versions: [
            aVersion({ id: 'KJV', name: 'King James Version' }),
            aVersion({ id: 'ASV', name: 'American Standard', downloadStatus: 'downloading', progress: 0.5 }),
            aVersion({ id: 'WEB', name: 'World English', downloadStatus: 'paused', progress: 0.2 }),
            aVersion({ id: 'BSB', name: 'Berean Standard', downloadStatus: 'downloaded', hasPendingUpdate: true }),
            aVersion({ id: 'YLT', name: 'Young Literal', downloadStatus: 'downloaded' }),
          ],
        },
      ],
    })
    render(<BibleVersionContent state={state} events={events} />)

    fireEvent.click(within(rowOf('King James Version')).getByRole('button', { name: 'Download' }))
    fireEvent.click(within(rowOf('American Standard')).getByRole('button', { name: 'Pause' }))
    fireEvent.click(within(rowOf('World English')).getByRole('button', { name: 'Resume' }))
    fireEvent.click(within(rowOf('World English')).getByRole('button', { name: 'Delete' }))
    fireEvent.click(within(rowOf('Berean Standard')).getByRole('button', { name: 'Update' }))
    fireEvent.click(within(rowOf('Young Literal')).getByRole('button', { name: 'Delete' }))

    expect(events.handleDownload.mock.calls).toEqual([['KJV']])
    expect(events.handlePause.mock.calls).toEqual([['ASV']])
    expect(events.handleResume.mock.calls).toEqual([['WEB']])
    expect(events.handleUpdate.mock.calls).toEqual([['BSB']])
    expect(events.handleDelete.mock.calls).toEqual([['WEB'], ['YLT']])
    expect(events.handleSelect).not.toHaveBeenCalled()
    expect(within(rowOf('American Standard')).getByRole('progressbar')).toBeTruthy()
    expect(within(rowOf('Berean Standard')).queryByRole('button', { name: 'Delete' })).toBeNull()
  })

  it('dismisses once from Done, ignoring Escape while the ViewModel pops it', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.keyDown(sheet(), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <BibleVersionContent state={aState()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Versión de la Biblia' })).toBeTruthy()
    expect(screen.getByRole('heading', { name: 'Portugués (Brasil)' })).toBeTruthy()
  })
})
