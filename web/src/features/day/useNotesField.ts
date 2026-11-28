import { useState } from 'react'

/**
 * Where the notes field stands after a state arrives: the text it shows and the notes sent to the ViewModel whose state
 * hasn't come back yet.
 */
export interface NotesSync {
  readonly text: string
  readonly pendingEchoes: readonly string[]
}

/*
 * Why: the field keeps what the user types, so a state that arrives late never overwrites newer keystrokes, as on the
 * SwiftUI screen. Notes the ViewModel echoes back are skipped, with the older echoes a conflated state skipped; any
 * other value (deleted from the dialog, or removed by the free notes limit) replaces the field's text.
 */
export function syncNotes(field: NotesSync, stateNotes: string): NotesSync {
  const echoIndex = field.pendingEchoes.indexOf(stateNotes)
  if (echoIndex >= 0) return { text: field.text, pendingEchoes: field.pendingEchoes.slice(echoIndex + 1) }
  if (stateNotes !== field.text) return { text: stateNotes, pendingEchoes: [] }
  return field
}

/**
 * The notes field's text over the day's state: the text it shows, and the change handler that shows a keystroke at
 * once and sends it to the ViewModel. state is the latest state, null while the day loads; each new state is synced.
 */
export function useNotesField(
  state: { readonly notes: string } | null,
  onNotesChange: (notes: string) => void,
): [string, (text: string) => void] {
  const [field, setField] = useState<NotesSync>(() => ({ text: state?.notes ?? '', pendingEchoes: [] }))
  const [syncedState, setSyncedState] = useState(state)
  // Why: synced while rendering, as React suggests for state that follows a prop, so no frame shows the stale text.
  if (state !== syncedState) {
    setSyncedState(state)
    if (state) setField((current) => syncNotes(current, state.notes))
  }

  const change = (next: string) => {
    if (next === field.text) return
    setField((current) => ({ text: next, pendingEchoes: [...current.pendingEchoes, next] }))
    onNotesChange(next)
  }
  return [field.text, change]
}
