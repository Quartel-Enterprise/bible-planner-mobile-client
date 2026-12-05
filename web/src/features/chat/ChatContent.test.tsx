import { fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ScreenIdContext, ScreenLabels, ScreenLabelsContext } from '@/navigation/screenPath'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { ChatContent } from './ChatContent'
import type { ChatState } from './model'
import { aHistory, aMessage, aState, fakeEvents } from './testData'

function renderContent(state: ChatState | null, events = fakeEvents()) {
  const onBack = vi.fn<() => void>()
  const tree = (next: ChatState | null, scrollRequests = 0) => (
    <ScreenVisibilityContext value>
      <ChatContent state={next} events={events} scrollRequests={scrollRequests} onBack={onBack} />
    </ScreenVisibilityContext>
  )
  const view = render(tree(state))
  const rerender = (next: ChatState | null, scrollRequests = 0) => {
    view.rerender(tree(next, scrollRequests))
  }
  return { events, onBack, ...view, rerender }
}

/** Has the window match the wide layout's media query. */
function stubWideWindow() {
  vi.spyOn(window, 'matchMedia').mockImplementation(
    (query: string) =>
      ({
        matches: query.includes('min-width'),
        media: query,
        addEventListener: () => undefined,
        removeEventListener: () => undefined,
      }) as unknown as MediaQueryList,
  )
}

describe('ChatContent', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('shows a loading status under its breadcrumb until the first state', () => {
    render(<ChatContent state={null} events={null} scrollRequests={0} onBack={vi.fn()} />)

    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.getByRole('navigation', { name: 'You are here' }).textContent).toBe('Assistant')
  })

  it('names itself for the screens it opens and leaves them its own back event', () => {
    const labels = new ScreenLabels()
    const onBack = vi.fn<() => void>()
    render(
      <ScreenLabelsContext value={labels}>
        <ScreenIdContext value="chat">
          <ChatContent state={aState()} events={fakeEvents()} scrollRequests={0} onBack={onBack} />
        </ScreenIdContext>
      </ScreenLabelsContext>,
    )

    labels.back('chat')?.()

    expect(labels.snapshot().get('chat')).toBe('Assistant')
    expect(onBack).toHaveBeenCalledOnce()
  })

  describe('thread', () => {
    it('welcomes with the reading it knows about, in the context pill too', () => {
      renderContent(aState())

      expect(screen.getByText(/I can help you understand today's reading \(Genesis 4\)/)).toBeTruthy()
      expect(screen.getByText('Chatting with the context of Genesis 4 loaded')).toBeTruthy()
    })

    it('welcomes generically without a reading', () => {
      renderContent(aState({ contextLabel: null }))

      expect(screen.getByText(/I'm your study assistant/)).toBeTruthy()
      expect(screen.getByText('Ask about any reading in your plan or about the Bible')).toBeTruthy()
    })

    it('shows the messages, with a caret on the answer that streams', () => {
      renderContent(
        aState({
          messages: [aMessage(), aMessage({ id: 'm2', text: 'Out of envy', isFromUser: false, isStreaming: true })],
          isAnswering: true,
        }),
      )

      expect(screen.getByText('Why did Cain kill Abel?')).toBeTruthy()
      expect(screen.getByText('Out of envy')).toBeTruthy()
      expect(screen.getAllByTestId('streaming-caret')).toHaveLength(1)
    })

    it('shows the pending question and that the assistant is thinking', () => {
      renderContent(aState({ pendingQuestion: 'Who was Seth?', isThinking: true, isAnswering: true }))

      expect(screen.getByText('Who was Seth?')).toBeTruthy()
      expect(screen.getByRole('status').textContent).toBe('Thinking…')
    })

    it('offers the initial suggestions, sending the one clicked', () => {
      const { events } = renderContent(aState({ suggestions: ['Summarise this reading'], showInitialSuggestions: true }))

      fireEvent.click(screen.getByRole('button', { name: 'Summarise this reading' }))

      expect(events.handleSuggestionClick).toHaveBeenCalledWith('Summarise this reading')
    })
  })

  describe('failures', () => {
    it('offers a retry when offline, for a failed message too', () => {
      const { events } = renderContent(
        aState({ messages: [aMessage({ id: 'f', isFailed: true })], failure: 'offline' }),
      )

      const retries = screen.getAllByRole('button', { name: 'Try again' })
      expect(retries).toHaveLength(2)
      fireEvent.click(retries[0] as HTMLElement)
      expect(events.handleRetryClick).toHaveBeenCalledOnce()
    })

    it('counts down the rate limit instead of offering a retry', () => {
      renderContent(aState({ failure: 'rate_limited', cooldownSeconds: 12, inputMode: 'cooldown' }))

      const card = screen.getByRole('region', { name: 'Hold on a moment' })
      expect(within(card).getByText('Available in 12s')).toBeTruthy()
      expect(within(card).queryByRole('button')).toBeNull()
      expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Wait 12s to send again' }).disabled).toBe(true)
      expect(screen.queryByRole('textbox')).toBeNull()
    })

    it('offers the retry once the countdown ends', () => {
      renderContent(aState({ failure: 'rate_limited', cooldownSeconds: 0 }))

      expect(screen.getByRole('button', { name: 'Try again' })).toBeTruthy()
    })
  })

  describe('composer', () => {
    it('sends what was typed, keeping it over the echoes', () => {
      const { events, rerender } = renderContent(aState())
      const field = screen.getByRole<HTMLTextAreaElement>('textbox', { name: 'Ask about Genesis 4…' })
      const send = screen.getByRole<HTMLButtonElement>('button', { name: 'Send' })
      expect(send.disabled).toBe(true)

      fireEvent.change(field, { target: { value: 'Wh' } })
      fireEvent.change(field, { target: { value: 'Why?' } })
      rerender(aState({ input: 'Wh' }))

      expect(field.value).toBe('Why?')
      expect(events.handleInputChange).toHaveBeenLastCalledWith('Why?')
      fireEvent.keyDown(field, { key: 'Enter' })
      expect(events.handleSendClick).toHaveBeenCalledOnce()
    })

    it('takes the input the ViewModel clears after a send', () => {
      const { rerender } = renderContent(aState({ input: 'Why?' }))
      const field = screen.getByRole<HTMLTextAreaElement>('textbox')
      expect(field.value).toBe('Why?')

      rerender(aState({ input: '' }))

      expect(field.value).toBe('')
    })

    it('starts a new line on Shift+Enter, and never sends while an answer streams', () => {
      const { events } = renderContent(aState({ input: 'Why?', isAnswering: true }))
      const field = screen.getByRole('textbox')

      fireEvent.keyDown(field, { key: 'Enter', shiftKey: true })
      fireEvent.keyDown(field, { key: 'Enter' })

      expect(events.handleSendClick).not.toHaveBeenCalled()
      expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Send' }).disabled).toBe(true)
    })

    it('shows the free questions left', () => {
      renderContent(aState({ remainingFreeQuestions: 1 }))

      expect(screen.getByText('1 free question left')).toBeTruthy()
    })

    it('offers the subscription once the free questions run out', () => {
      const { events } = renderContent(aState({ inputMode: 'locked', remainingFreeQuestions: 0 }))

      fireEvent.click(screen.getByRole('button', { name: 'Subscribe to keep asking' }))

      expect(events.handleSubscribeClick).toHaveBeenCalledOnce()
      expect(screen.queryByRole('textbox')).toBeNull()
      expect(screen.queryByText('0 free questions left')).toBeNull()
    })

    it('folds the suggestions left into a bar that opens on a click', () => {
      const suggestions = ['Summarise this reading', 'What is the historical context?']
      const state = aState({ messages: [aMessage()], suggestions, showSuggestionBar: true })
      const { events, rerender } = renderContent(state)
      const toggle = screen.getByRole('button', { name: 'Suggestions (2)' })
      expect(toggle.getAttribute('aria-expanded')).toBe('false')
      expect(screen.queryByRole('button', { name: 'Summarise this reading' })).toBeNull()

      fireEvent.click(toggle)
      expect(events.handleSuggestionBarToggle).toHaveBeenCalledOnce()
      rerender({ ...state, isSuggestionBarExpanded: true })
      fireEvent.click(screen.getByRole('button', { name: 'What is the historical context?' }))

      expect(events.handleSuggestionClick).toHaveBeenCalledWith('What is the historical context?')
    })
  })

  describe('layout', () => {
    it('opens the history as a sheet on a narrow window', () => {
      const { events, rerender } = renderContent(aState())
      expect(screen.queryByRole('dialog')).toBeNull()

      fireEvent.click(screen.getByRole('button', { name: 'Conversations' }))
      expect(events.handleHistoryClick).toHaveBeenCalledOnce()
      rerender(aState({ history: aHistory({ isOpen: true }) }))
      const sheet = screen.getByRole('dialog', { name: 'Conversations' })
      fireEvent.click(within(sheet).getByRole('button', { name: 'Close' }))

      expect(events.handleHistoryDismiss).toHaveBeenCalledOnce()
    })

    it('cancels a rename in the sheet on Escape, keeping the sheet open', () => {
      const { events } = renderContent(
        aState({ history: aHistory({ isOpen: true, renamingId: 'c1', renameDraft: 'Cain and Abel' }) }),
      )

      fireEvent.keyDown(screen.getByRole('textbox', { name: 'Rename' }), { key: 'Escape' })

      expect(events.handleRenameCancel).toHaveBeenCalledOnce()
      expect(events.handleHistoryDismiss).not.toHaveBeenCalled()
    })

    it('starts a new conversation from the heading', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByRole('button', { name: 'New conversation' }))

      expect(events.handleNewConversationClick).toHaveBeenCalledOnce()
    })

    it('shows the history beside the thread on a wide window, with the context in the header', () => {
      stubWideWindow()
      const { events } = renderContent(aState())

      const panel = screen.getByRole('complementary', { name: 'Conversations' })
      expect(within(panel).getByText('Cain and Abel')).toBeTruthy()
      expect(screen.queryByRole('button', { name: 'Conversations' })).toBeNull()
      expect(screen.getByText('Context of Genesis 4')).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: 'New conversation' }))
      expect(events.handleNewConversationClick).toHaveBeenCalledOnce()
    })
  })
})
