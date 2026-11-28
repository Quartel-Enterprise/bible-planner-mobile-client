import { ThemeSelectionPresenter, type JsThemeSelectionState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { ThemeSelectionContent } from './ThemeSelectionContent'

/** The theme sheet over the shared ThemeSelectionViewModel, through its presenter. */
export function ThemeSelectionDialog() {
  const presenter = usePresenter(() => new ThemeSelectionPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsThemeSelectionState | null | undefined) => void) =>
    p.observeState(onChange),
  )
  if (!presenter) return null
  return <ThemeSelectionContent state={state ?? null} events={presenter} />
}
