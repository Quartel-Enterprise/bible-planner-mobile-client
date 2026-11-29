import { fireEvent, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ExpandableText, StudyTopicCard } from './StudyParts'

describe('ExpandableText', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('offers no toggle for a text that fits', () => {
    render(<ExpandableText text="Short" />)

    expect(screen.queryByRole('button')).toBeNull()
  })

  it('opens and closes a text longer than three lines', () => {
    vi.spyOn(HTMLElement.prototype, 'scrollHeight', 'get').mockReturnValue(120)
    vi.spyOn(HTMLElement.prototype, 'clientHeight', 'get').mockReturnValue(60)
    render(<ExpandableText text="A long text" />)

    const toggle = screen.getByRole('button', { name: 'Show more' })
    expect(screen.getByText('A long text').className).toContain('line-clamp-3')
    fireEvent.click(toggle)
    expect(screen.getByRole('button', { name: 'Show less' }).getAttribute('aria-expanded')).toBe('true')
    expect(screen.getByText('A long text').className).not.toContain('line-clamp-3')
  })
})

describe('StudyTopicCard', () => {
  it('opens to its body', () => {
    render(<StudyTopicCard topic={{ title: 'Question', body: 'Answer' }} />)

    expect(screen.queryByText('Answer')).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Question' }))
    expect(screen.getByText('Answer')).toBeTruthy()
  })
})
