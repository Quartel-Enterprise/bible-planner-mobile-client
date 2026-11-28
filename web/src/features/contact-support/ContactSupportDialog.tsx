import { ContactSupportPresenter, type JsContactSupportState } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { copyText, openExternalLink } from '@/lib/links'
import { useTransientFlag } from '@/lib/useTransientFlag'
import { ContactSupportContent } from './ContactSupportContent'

/** How long the sheet says the address was copied, as the SwiftUI sheet's notice. */
const EMAIL_COPIED_DURATION_MS = 2000

/** The contact support sheet over the shared ContactSupportViewModel, through its presenter. */
export function ContactSupportDialog() {
  const presenter = usePresenter(() => new ContactSupportPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsContactSupportState) => void) => p.observeState(onChange))
  const [isEmailCopied, showEmailCopied] = useTransientFlag(EMAIL_COPIED_DURATION_MS)
  useAction<ContactSupportPresenter, string>(presenter, (p, onOpenLink) => p.observeOpenLink(onOpenLink), openExternalLink)
  useAction<ContactSupportPresenter, string>(presenter, (p, onCopy) => p.observeCopy(onCopy), copyText)
  useAction(presenter, (p, onEmailCopied) => p.observeEmailCopied(onEmailCopied), showEmailCopied)
  if (!presenter) return null
  return <ContactSupportContent state={state} events={presenter} isEmailCopied={isEmailCopied} />
}
