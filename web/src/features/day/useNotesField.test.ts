import { describe, expect, it } from 'vitest'

import { syncNotes } from './useNotesField'

describe('syncNotes', () => {
  it('keeps the typed text when the ViewModel echoes an older keystroke', () => {
    expect(syncNotes({ text: 'abc', pendingEchoes: ['a', 'ab', 'abc'] }, 'ab')).toEqual({
      text: 'abc',
      pendingEchoes: ['abc'],
    })
  })

  it('drops every echo once the latest comes back', () => {
    expect(syncNotes({ text: 'abc', pendingEchoes: ['a', 'abc'] }, 'abc')).toEqual({ text: 'abc', pendingEchoes: [] })
  })

  it('takes notes the user didn\'t type, forgetting the echoes still pending', () => {
    expect(syncNotes({ text: 'abc', pendingEchoes: ['abc'] }, '')).toEqual({ text: '', pendingEchoes: [] })
  })

  it('changes nothing when the state already shows the text', () => {
    const field = { text: 'abc', pendingEchoes: [] }

    expect(syncNotes(field, 'abc')).toBe(field)
  })
})
