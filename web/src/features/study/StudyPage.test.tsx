import { render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ScreenIdContext, ScreenLabels, ScreenLabelsContext, ScreenPathContext } from '@/navigation/screenPath'
import { StudyPage } from './StudyPage'

/** A study over a day of the Plans tab on the back stack, as the app draws it. */
function renderOverDay(onBack = vi.fn<() => void>()) {
  const labels = new ScreenLabels()
  labels.set('main', 'Plans')
  labels.set('day', 'Day 87')
  const popTo = vi.fn<(id: string) => void>()
  render(
    <ScreenLabelsContext value={labels}>
      <ScreenPathContext value={{ ids: ['main', 'day', 'study'], labels, popTo }}>
        <ScreenIdContext value="study">
          <StudyPage title="Daily study" subtitle="Judges 4-5" onBack={onBack} action={<button type="button">Chat</button>}>
            <p>The study</p>
          </StudyPage>
        </ScreenIdContext>
      </ScreenPathContext>
    </ScreenLabelsContext>,
  )
  return { labels, popTo, onBack }
}

describe('StudyPage', () => {
  it('heads the study with its title, what it is about and its action', () => {
    renderOverDay()

    const main = screen.getByRole('main')
    expect(within(main).getByRole('heading', { level: 1 }).textContent).toBe('Daily study')
    expect(within(main).getByText('Judges 4-5')).toBeTruthy()
    expect(within(main).getByRole('button', { name: 'Chat' })).toBeTruthy()
    expect(within(main).getByText('The study')).toBeTruthy()
  })

  it('says where the study is, with the screens under it as ways back', () => {
    const { popTo } = renderOverDay()

    const breadcrumb = screen.getByRole('navigation', { name: 'You are here' })
    expect(breadcrumb.textContent).toBe('PlansDay 87Daily study')
    within(breadcrumb).getByRole('button', { name: 'Day 87' }).click()
    expect(popTo).toHaveBeenCalledWith('day')
  })

  it('names itself for the screens pushed over it and leaves them its own back event', () => {
    const { labels, onBack } = renderOverDay()

    expect(labels.snapshot().get('study')).toBe('Daily study')
    labels.back('study')?.()
    expect(onBack).toHaveBeenCalledOnce()
  })

  it('leaves out what the study is about until it is known', () => {
    render(
      <StudyPage title="Daily study" subtitle={null} onBack={vi.fn()}>
        <p>The study</p>
      </StudyPage>,
    )

    expect(screen.getByRole('main').querySelector('h1 + p')).toBeNull()
  })
})
