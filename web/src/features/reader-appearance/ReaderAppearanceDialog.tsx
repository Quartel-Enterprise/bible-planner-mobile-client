import { ReaderAppearancePresenter, type JsReaderAppearance } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { ReaderAppearanceContent } from './ReaderAppearanceContent'

/** The reader's appearance sheet over the shared ReaderAppearanceViewModel, through its presenter. */
export function ReaderAppearanceDialog() {
  const presenter = usePresenter(() => new ReaderAppearancePresenter())
  const appearance = useWatch(presenter, (p, onChange: (appearance: JsReaderAppearance) => void) =>
    p.observeState(onChange),
  )
  if (!presenter) return null
  return <ReaderAppearanceContent appearance={appearance} events={presenter} />
}
