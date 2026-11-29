import { useState } from 'react'

/**
 * Where a text field stands after a state arrives: the text it shows and the texts sent to the ViewModel whose state
 * hasn't come back yet.
 */
export interface EchoedText {
  readonly text: string
  readonly pendingEchoes: readonly string[]
}

/*
 * Why: the field keeps what the user types, so a state that arrives late never overwrites newer keystrokes, as on the
 * SwiftUI screens. Texts the ViewModel echoes back are skipped, with the older echoes a conflated state skipped; any
 * other value (the day's notes deleted from the dialog, the chat's input cleared by a send or a draft restored from
 * another device) replaces the field's text.
 */
export function syncEchoedText(field: EchoedText, stateText: string): EchoedText {
  const echoIndex = field.pendingEchoes.indexOf(stateText)
  if (echoIndex >= 0) return { text: field.text, pendingEchoes: field.pendingEchoes.slice(echoIndex + 1) }
  if (stateText !== field.text) return { text: stateText, pendingEchoes: [] }
  return field
}

/**
 * A text field's text over a ViewModel's state: the text it shows, and the change handler that shows a keystroke at
 * once and sends it to the ViewModel. state is the latest state, null while it loads; each new state is synced with
 * the text textOf reads from it.
 */
export function useEchoedText<S>(
  state: S | null,
  textOf: (state: S) => string,
  onTextChange: (text: string) => void,
): [string, (text: string) => void] {
  const [field, setField] = useState<EchoedText>(() => ({ text: state ? textOf(state) : '', pendingEchoes: [] }))
  const [syncedState, setSyncedState] = useState(state)
  // Why: synced while rendering, as React suggests for state that follows a prop, so no frame shows the stale text.
  if (state !== syncedState) {
    setSyncedState(state)
    if (state) {
      const stateText = textOf(state)
      setField((current) => syncEchoedText(current, stateText))
    }
  }

  const change = (next: string) => {
    if (next === field.text) return
    setField((current) => ({ text: next, pendingEchoes: [...current.pendingEchoes, next] }))
    onTextChange(next)
  }
  return [field.text, change]
}
