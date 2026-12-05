import { ReleaseNotesPresenter, type JsReleaseNotesState } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { openExternalLink } from '@/lib/links'
import { ReleaseNotesContent } from './ReleaseNotesContent'

/** The release notes over the shared ReleaseNotesViewModel, through its presenter; GitHub pages open in a new tab. */
export function ReleaseNotesScreen() {
  const presenter = usePresenter(() => new ReleaseNotesPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsReleaseNotesState) => void) => p.observeState(onChange))
  useAction<ReleaseNotesPresenter, string>(presenter, (p, onOpenUrl) => p.observeOpenUrl(onOpenUrl), openExternalLink)
  return <ReleaseNotesContent state={presenter && state ? state : null} events={presenter} />
}
