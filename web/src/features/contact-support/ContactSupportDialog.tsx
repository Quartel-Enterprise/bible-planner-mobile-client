import { ContactSupportPresenter, type JsContactSupportState } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { openExternalLink } from '@/lib/links'
import { ContactSupportContent } from './ContactSupportContent'
import { useCopyWithNotice } from './useCopyWithNotice'

/** How long the sheet says the address was copied, as the SwiftUI sheet's notice. */
const EMAIL_COPIED_DURATION_MS = 2000

/*
 * Why: the contact support sheet over the shared ContactSupportViewModel, through its presenter. The ViewModel's
 * NotifyEmailCopied follows its Copy at once, before the browser's copy settles, so the notice waits for the copy's
 * own result instead.
 */
export function ContactSupportDialog() {
  const presenter = usePresenter(() => new ContactSupportPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsContactSupportState) => void) => p.observeState(onChange))
  const [isEmailCopied, copyEmail] = useCopyWithNotice(EMAIL_COPIED_DURATION_MS)
  useAction<ContactSupportPresenter, string>(presenter, (p, onOpenLink) => p.observeOpenLink(onOpenLink), openExternalLink)
  useAction<ContactSupportPresenter, string>(presenter, (p, onCopy) => p.observeCopy(onCopy), copyEmail)
  if (!presenter) return null
  return <ContactSupportContent state={state} events={presenter} isEmailCopied={isEmailCopied} />
}
