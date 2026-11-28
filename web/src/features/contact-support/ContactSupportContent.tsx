import { Copy, Mail } from 'lucide-react'
import { useId } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { diagnosticsRows } from './format'
import type { ContactSupport, ContactSupportEvents } from './model'

function Diagnostics({ state }: { state: ContactSupport }) {
  const messages = useMessages()
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h3 id={titleId} className="px-1 text-sm font-semibold text-muted-foreground">
        {messages.contactSupport.diagnosticsHeader}
      </h3>
      <dl className="divide-y rounded-xl border bg-card text-sm text-card-foreground">
        {diagnosticsRows(state, messages).map((row) => (
          <div key={row.label} className="flex justify-between gap-4 px-4 py-2.5">
            <dt>{row.label}</dt>
            <dd className="min-w-0 truncate text-right text-muted-foreground">{row.value}</dd>
          </div>
        ))}
      </dl>
    </section>
  )
}

interface Props {
  state: ContactSupport | null
  events: ContactSupportEvents
  /** Whether the address was just copied, which the sheet says in a status line. */
  isEmailCopied: boolean
}

/**
 * The contact support sheet: the support address, what the email will include, and the buttons to open the email or
 * copy the address. The ViewModel builds the email; the screen opens and copies what it hands over.
 */
export function ContactSupportContent({ state, events, isEmailCopied }: Props) {
  const { contactSupport: strings } = useMessages()
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.title}
      doneLabel={strings.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      <p className="flex gap-3 text-sm text-muted-foreground">
        <Mail aria-hidden className="size-5 shrink-0 text-primary" />
        {strings.description}
      </p>
      {state ? (
        <>
          <p className="flex items-center justify-between gap-2 rounded-xl border bg-card px-4 py-2 text-sm text-card-foreground">
            <span>
              {strings.emailTo} <span className="font-medium break-all">{state.supportEmail}</span>
            </span>
            <Button
              variant="ghost"
              size="icon"
              aria-label={strings.copyEmail}
              onClick={() => {
                events.handleCopyEmailClick()
              }}
            >
              <Copy aria-hidden />
            </Button>
          </p>
          <Diagnostics state={state} />
          <div className="flex flex-col gap-2 sm:flex-row">
            <Button
              className="flex-1"
              onClick={() => {
                events.handleSendEmailClick()
              }}
            >
              <Mail aria-hidden />
              {strings.openEmail}
            </Button>
            <Button
              variant="outline"
              className="flex-1"
              onClick={() => {
                events.handleCopyEmailClick()
              }}
            >
              <Copy aria-hidden />
              {strings.copyEmail}
            </Button>
          </div>
        </>
      ) : (
        <LoadingState />
      )}
      <p role="status" className="min-h-5 text-center text-sm font-medium text-primary">
        {isEmailCopied ? strings.emailCopied : ''}
      </p>
    </SheetDialog>
  )
}
