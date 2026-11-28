import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { ExpandedPhotoContent } from './ExpandedPhotoContent'
import { PhotoSourceContent } from './PhotoSourceContent'
import { aPhotoState, fakePhotoEvents } from './testData'

describe('PhotoSourceContent', () => {
  it('offers the provider photo and removing the photo, once, and says new photos are app only', () => {
    const events = fakePhotoEvents()
    render(<PhotoSourceContent state={aPhotoState()} events={events} />)

    const dialog = screen.getByRole('dialog', { name: 'Profile photo' })
    expect(dialog.textContent).toContain('For now, choosing a new photo is only in the app.')
    expect(screen.queryByRole('button', { name: /gallery/ })).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Use photo from your Google account' }))
    fireEvent.click(screen.getByRole('button', { name: 'Remove current photo' }))

    expect(events.handleUseProviderPhotoClick).toHaveBeenCalledOnce()
    expect(events.handleRemovePhotoClick).not.toHaveBeenCalled()
  })

  it('shows only the rows that apply', () => {
    render(<PhotoSourceContent state={aPhotoState({ canUseProviderPhoto: false })} events={fakePhotoEvents()} />)

    expect(screen.queryByRole('button', { name: 'Use photo from your Google account' })).toBeNull()
    expect(screen.getByRole('button', { name: 'Remove current photo' })).toBeTruthy()
  })

  it('closes from Done', () => {
    const events = fakePhotoEvents()
    render(<PhotoSourceContent state={null} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })
})

describe('ExpandedPhotoContent', () => {
  it('shows the photo with its shortcuts, staying open as they are used', () => {
    const events = fakePhotoEvents()
    render(<ExpandedPhotoContent state={aPhotoState({ photoUrl: 'https://example.com/a.png' })} events={events} />)

    expect(screen.getByRole('dialog', { name: 'Profile photo' }).querySelector('img')?.getAttribute('src')).toBe(
      'https://example.com/a.png',
    )
    fireEvent.click(screen.getByRole('button', { name: 'Google' }))
    fireEvent.click(screen.getByRole('button', { name: 'Remove' }))

    expect(events.handleUseProviderPhotoClick).toHaveBeenCalledOnce()
    expect(events.handleRemovePhotoClick).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('shows the initials without a photo, and closes once from Close or Escape', () => {
    const events = fakePhotoEvents()
    render(<ExpandedPhotoContent state={aPhotoState({ canUseProviderPhoto: false, canRemovePhoto: false })} events={events} />)

    expect(screen.getByText('AS')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Remove' })).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })
})
