import { describe, expect, it } from 'vitest'

import { syncEchoedText } from './useEchoedText'

describe('syncEchoedText', () => {
  it('keeps the typed text when the ViewModel echoes an older keystroke', () => {
    expect(syncEchoedText({ text: 'abc', pendingEchoes: ['a', 'ab', 'abc'] }, 'ab')).toEqual({
      text: 'abc',
      pendingEchoes: ['abc'],
    })
  })

  it('drops every echo once the latest comes back', () => {
    expect(syncEchoedText({ text: 'abc', pendingEchoes: ['a', 'abc'] }, 'abc')).toEqual({ text: 'abc', pendingEchoes: [] })
  })

  it('takes notes the user didn\'t type, forgetting the echoes still pending', () => {
    expect(syncEchoedText({ text: 'abc', pendingEchoes: ['abc'] }, '')).toEqual({ text: '', pendingEchoes: [] })
  })

  it('changes nothing when the state already shows the text', () => {
    const field = { text: 'abc', pendingEchoes: [] }

    expect(syncEchoedText(field, 'abc')).toBe(field)
  })
})
