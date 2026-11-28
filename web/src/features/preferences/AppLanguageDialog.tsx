import { AppLanguagePresenter, type JsAppLanguageState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { AppLanguageContent } from './AppLanguageContent'

/** The app language sheet over the shared AppLanguageViewModel, through its presenter. */
export function AppLanguageDialog() {
  const presenter = usePresenter(() => new AppLanguagePresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsAppLanguageState) => void) => p.observeState(onChange))
  if (!presenter) return null
  return <AppLanguageContent state={state} events={presenter} />
}
