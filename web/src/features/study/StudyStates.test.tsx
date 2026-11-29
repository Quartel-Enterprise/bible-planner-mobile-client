import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { messages } from '@/i18n/messages'
import { StudyErrorState, StudyGeneratingState, StudyHeroState } from './StudyStates'
import { aHero } from './testData'

const hints = messages.en.study.chapterHints

describe('StudyHeroState', () => {
  it('shows the title, the free quota and what generating costs', () => {
    const onClick = vi.fn<() => void>()
    render(<StudyHeroState hero={aHero()} title="Chapter study" hints={hints} onClick={onClick} />)

    expect(screen.getByRole('heading').textContent).toBe('Chapter study')
    expect(screen.getByText('2 free')).toBeTruthy()
    expect(screen.getByText('Generating uses 1 free analysis')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Generate' }))
    expect(onClick).toHaveBeenCalledOnce()
  })

  it('offers the unlock once the free analyses ran out', () => {
    render(
      <StudyHeroState
        hero={aHero({ isLocked: true, badge: 'pro', subtitle: 'locked', button: 'unlock' })}
        title="Chapter study"
        hints={hints}
        onClick={vi.fn()}
      />,
    )

    expect(screen.getByText('PRO')).toBeTruthy()
    expect(screen.getByText('You have used your 3 free analyses')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Unlock' })).toBeTruthy()
  })

  it('keeps the button busy while the study opens', () => {
    render(<StudyHeroState hero={aHero({ isStarting: true })} title="Chapter study" hints={hints} onClick={vi.fn()} />)

    const button = screen.getByRole('button', { name: 'Generate' })
    expect(button.hasAttribute('disabled')).toBe(true)
    expect(button.getAttribute('aria-busy')).toBe('true')
  })

  it('shows a placeholder badge while the quota loads', () => {
    render(<StudyHeroState hero={aHero({ badge: 'loading' })} title="Daily study" hints={hints} onClick={vi.fn()} />)

    expect(screen.getByRole('status', { name: 'Loading' })).toBeTruthy()
  })
})

describe('StudyGeneratingState', () => {
  it('marks the phase in progress', () => {
    render(<StudyGeneratingState subtitle="Reading" phases={['One', 'Two', 'Three']} currentPhaseIndex={1} />)

    const phases = screen.getAllByRole('listitem')
    expect(phases.map((phase) => phase.getAttribute('aria-current'))).toEqual([null, 'step', null])
    expect(screen.getByText('Preparing your study')).toBeTruthy()
  })
})

describe('StudyErrorState', () => {
  it('says the connection was lost and retries', () => {
    const onRetry = vi.fn<() => void>()
    render(<StudyErrorState isOffline onRetry={onRetry} />)

    expect(screen.getByText(/The connection was lost/)).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))
    expect(onRetry).toHaveBeenCalledOnce()
  })

  it('says the study could not load for another reason', () => {
    render(<StudyErrorState isOffline={false} onRetry={vi.fn()} />)

    expect(screen.getByText('Could not load the study. Try again.')).toBeTruthy()
  })
})
