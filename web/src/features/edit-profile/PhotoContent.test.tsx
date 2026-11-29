import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ExpandedPhotoContent } from './ExpandedPhotoContent'
import { PhotoSourceContent } from './PhotoSourceContent'
import { aPhotoState, fakePhotoEvents } from './testData'

describe('PhotoSourceContent', () => {
  it('offers the provider photo and removing the photo, once, and never the camera', () => {
    const events = fakePhotoEvents()
    render(<PhotoSourceContent state={aPhotoState()} events={events} />)

    expect(screen.getByRole('dialog', { name: 'Profile photo' })).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Take a photo' })).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Use photo from your Google account' }))
    fireEvent.click(screen.getByRole('button', { name: 'Remove current photo' }))

    expect(events.handleUseProviderPhotoClick).toHaveBeenCalledOnce()
    expect(events.handleRemovePhotoClick).not.toHaveBeenCalled()
  })

  it('shows only the rows that apply', () => {
    render(<PhotoSourceContent state={aPhotoState({ canUseProviderPhoto: false })} events={fakePhotoEvents()} />)

    expect(screen.queryByRole('button', { name: 'Use photo from your Google account' })).toBeNull()
    expect(screen.getByRole('button', { name: 'Remove current photo' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Choose from gallery' })).toBeTruthy()
  })

  it('opens the file chooser from the gallery row, tracks it, and hands over the picked photo', () => {
    const events = fakePhotoEvents()
    render(<PhotoSourceContent state={aPhotoState()} events={events} />)
    const input = fileInput()
    const click = vi.spyOn(input, 'click').mockImplementation(() => undefined)

    fireEvent.click(screen.getByRole('button', { name: 'Choose from gallery' }))
    const photo = new File(['photo'], 'photo.jpg', { type: 'image/jpeg' })
    fireEvent.change(input, { target: { files: [photo] } })

    expect(input.accept).toBe('image/*')
    expect(click).toHaveBeenCalledOnce()
    expect(events.handlePickFromGalleryClick).toHaveBeenCalledOnce()
    expect(events.handleImagePicked).toHaveBeenCalledExactlyOnceWith(photo)
  })

  it('lets the gallery be picked again after a photo, and ignores a chooser closed without one', () => {
    const events = fakePhotoEvents()
    render(<PhotoSourceContent state={aPhotoState()} events={events} />)
    const input = fileInput()
    vi.spyOn(input, 'click').mockImplementation(() => undefined)

    fireEvent.change(input, { target: { files: [] } })
    fireEvent.click(screen.getByRole('button', { name: 'Choose from gallery' }))
    fireEvent.click(screen.getByRole('button', { name: 'Choose from gallery' }))

    expect(events.handleImagePicked).not.toHaveBeenCalled()
    expect(events.handlePickFromGalleryClick).toHaveBeenCalledTimes(2)
  })

  it('closes from Done', () => {
    const events = fakePhotoEvents()
    render(<PhotoSourceContent state={null} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('still closes, once, from Done and Escape after a row whose change never came', () => {
    const events = fakePhotoEvents()
    render(<PhotoSourceContent state={aPhotoState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Remove current photo' }))
    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleRemovePhotoClick).toHaveBeenCalledOnce()
    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })
})

describe('ExpandedPhotoContent', () => {
  it('offers the gallery, never the camera, and hands over the picked photo', () => {
    const events = fakePhotoEvents()
    render(<ExpandedPhotoContent state={aPhotoState()} messageCount={0} events={events} />)
    const input = fileInput()
    const click = vi.spyOn(input, 'click').mockImplementation(() => undefined)

    expect(screen.queryByRole('button', { name: 'Camera' })).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Gallery' }))
    const photo = new File(['photo'], 'photo.png', { type: 'image/png' })
    fireEvent.change(input, { target: { files: [photo] } })

    expect(click).toHaveBeenCalledOnce()
    expect(events.handlePickFromGalleryClick).toHaveBeenCalledOnce()
    expect(events.handleImagePicked).toHaveBeenCalledExactlyOnceWith(photo)
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('shows the photo with its shortcuts, staying open as they are used', () => {
    const events = fakePhotoEvents()
    render(
      <ExpandedPhotoContent
        state={aPhotoState({ photoUrl: 'https://example.com/a.png' })}
        messageCount={0}
        events={events}
      />,
    )

    expect(screen.getByRole('dialog', { name: 'Profile photo' }).querySelector('img')?.getAttribute('src')).toBe(
      'https://example.com/a.png',
    )
    fireEvent.click(screen.getByRole('button', { name: 'Remove' }))

    expect(events.handleRemovePhotoClick).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('ignores the shortcuts while a change is in progress, until its message arrives', () => {
    const events = fakePhotoEvents()
    const state = aPhotoState()
    const view = render(<ExpandedPhotoContent state={state} messageCount={0} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Remove' }))
    fireEvent.click(screen.getByRole('button', { name: 'Remove' }))
    fireEvent.click(screen.getByRole('button', { name: 'Google' }))
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Google' }).disabled).toBe(true)
    view.rerender(<ExpandedPhotoContent state={state} messageCount={1} events={events} />)
    fireEvent.click(screen.getByRole('button', { name: 'Google' }))

    expect(events.handleRemovePhotoClick).toHaveBeenCalledOnce()
    expect(events.handleUseProviderPhotoClick).toHaveBeenCalledOnce()
  })

  it('lets the shortcuts through again once a new state arrives', () => {
    const events = fakePhotoEvents()
    const view = render(<ExpandedPhotoContent state={aPhotoState()} messageCount={0} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Google' }))
    view.rerender(
      <ExpandedPhotoContent state={aPhotoState({ canUseProviderPhoto: false })} messageCount={0} events={events} />,
    )
    fireEvent.click(screen.getByRole('button', { name: 'Remove' }))

    expect(events.handleUseProviderPhotoClick).toHaveBeenCalledOnce()
    expect(events.handleRemovePhotoClick).toHaveBeenCalledOnce()
  })

  it('shows the initials without a photo, and closes once from Close or Escape', () => {
    const events = fakePhotoEvents()
    render(
      <ExpandedPhotoContent
        state={aPhotoState({ canUseProviderPhoto: false, canRemovePhoto: false })}
        messageCount={0}
        events={events}
      />,
    )

    expect(screen.getByText('AS')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Remove' })).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })
})

function fileInput(): HTMLInputElement {
  const input = document.querySelector<HTMLInputElement>('input[type="file"]')
  if (!input) throw new Error('No file input')
  return input
}
