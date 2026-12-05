import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ChatHistoryPane } from './ChatHistory'
import type { ChatHistory } from './model'
import { aConversation, aGroup, aHistory, fakeEvents } from './testData'

function renderPane(history: ChatHistory, onClose?: () => void, events = fakeEvents()) {
  const view = render(<ChatHistoryPane history={history} events={events} onClose={onClose} />)
  const rerender = (next: ChatHistory) => {
    view.rerender(<ChatHistoryPane history={next} events={events} onClose={onClose} />)
  }
  return { events, ...view, rerender }
}

describe('ChatHistoryPane', () => {
  it('groups the conversations under their sections, marking the open one', () => {
    const history = aHistory({
      groups: [
        aGroup({ conversations: [aConversation({ isActive: true })] }),
        aGroup({
          bucket: 'last_7_days',
          conversations: [
            aConversation({
              id: 'c2',
              title: 'Seth',
              preview: null,
              relativeTime: { kind: 'older', count: null, date: { kind: 'days_ago', count: 3, date: null } },
            }),
          ],
        }),
      ],
    })
    const { events } = renderPane(history)

    const today = screen.getByRole('region', { name: 'Today' })
    expect(within(today).getByText('5 min ago')).toBeTruthy()
    expect(within(today).getByRole('button', { name: /Cain and Abel/ }).getAttribute('aria-current')).toBe('true')
    const lastWeek = screen.getByRole('region', { name: 'Last 7 days' })
    expect(within(lastWeek).getByText('3 days ago')).toBeTruthy()
    fireEvent.click(within(lastWeek).getByRole('button', { name: 'Seth' }))
    expect(events.handleConversationClick).toHaveBeenCalledWith('c2')
  })

  it('searches the conversations, and clears the search', () => {
    const { events } = renderPane(aHistory())
    const search = screen.getByRole('searchbox', { name: 'Search conversations' })

    fireEvent.change(search, { target: { value: 'cain' } })
    fireEvent.click(screen.getByRole('button', { name: 'Clear search' }))

    expect(events.handleHistoryQueryChange).toHaveBeenNthCalledWith(1, 'cain')
    expect(events.handleHistoryQueryChange).toHaveBeenNthCalledWith(2, '')
  })

  it('tells an empty search from an empty history', () => {
    const { rerender } = renderPane(aHistory({ groups: [], hasConversations: true }))
    expect(screen.getByText('No conversations found')).toBeTruthy()

    rerender(aHistory({ groups: [], hasConversations: false }))

    expect(screen.getByRole('heading', { name: 'No conversations yet' })).toBeTruthy()
  })

  it('leaves a new conversation to the heading beside the thread', () => {
    renderPane(aHistory())

    expect(screen.queryByRole('button', { name: 'New conversation' })).toBeNull()
  })

  it('starts a new conversation from the sheet', () => {
    const { events } = renderPane(aHistory(), vi.fn())

    fireEvent.click(screen.getByRole('button', { name: 'New conversation' }))

    expect(events.handleNewConversationClick).toHaveBeenCalledOnce()
  })

  it('opens a conversation\'s actions from its options button', () => {
    const { events, rerender } = renderPane(aHistory())
    const options = screen.getByRole('button', { name: 'Conversation options' })
    expect(screen.queryByRole('button', { name: 'Rename' })).toBeNull()

    fireEvent.click(options)
    expect(events.handleConversationActionsToggle).toHaveBeenCalledWith('c1')
    rerender(aHistory({ expandedActionsId: 'c1' }))
    fireEvent.click(screen.getByRole('button', { name: 'Rename' }))
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))

    expect(events.handleRenameClick).toHaveBeenCalledWith('c1')
    expect(events.handleDeleteClick).toHaveBeenCalledWith('c1')
  })

  it('renames in place, keeping what is typed, confirming on Enter and cancelling on Escape', () => {
    const { events, rerender } = renderPane(aHistory({ renamingId: 'c1', renameDraft: 'Cain and Abel' }))
    const field = screen.getByRole<HTMLInputElement>('textbox', { name: 'Rename' })
    expect(field.value).toBe('Cain and Abel')

    fireEvent.change(field, { target: { value: 'En' } })
    fireEvent.change(field, { target: { value: 'Envy' } })
    rerender(aHistory({ renamingId: 'c1', renameDraft: 'En' }))
    expect(field.value).toBe('Envy')
    expect(events.handleRenameDraftChange).toHaveBeenCalledWith('Envy')

    fireEvent.submit(field)
    expect(events.handleRenameConfirm).toHaveBeenCalledOnce()
    fireEvent.keyDown(field, { key: 'Escape' })
    expect(events.handleRenameCancel).toHaveBeenCalledOnce()
  })

  it('asks before deleting', () => {
    const { events } = renderPane(aHistory({ deletingId: 'c1', expandedActionsId: 'c1' }))
    const confirmation = screen.getByRole('group', { name: 'Delete this conversation?' })

    fireEvent.click(within(confirmation).getByRole('button', { name: 'Cancel' }))
    fireEvent.click(within(confirmation).getByRole('button', { name: 'Delete' }))

    expect(events.handleDeleteCancel).toHaveBeenCalledOnce()
    expect(events.handleDeleteConfirm).toHaveBeenCalledOnce()
    expect(screen.queryByRole('button', { name: 'Rename' })).toBeNull()
  })
})
