import { useMessages } from '@/i18n/I18nProvider'

/** Where the legal texts are, as the presenters that show them (LoginPresenter, PaywallPresenter) give them. */
export interface LegalLinks {
  readonly termsOfServiceUrl: string
  readonly privacyPolicyUrl: string
}

/**
 * A link to a legal text (the terms, the privacy policy), which opens in a new tab and says so to screen readers. With
 * onOpen a click is handed over instead of followed, for a screen whose ViewModel tracks it and opens the page itself;
 * the address stays on the link, so it can still be copied, or opened by the browser itself from its menu or with a
 * modifier key.
 */
export function LegalLink({ href, onOpen, children }: { href: string; onOpen?: () => void; children: string }) {
  const strings = useMessages()
  return (
    <a
      href={href}
      target="_blank"
      rel="noopener noreferrer"
      onClick={
        onOpen &&
        ((event) => {
          // Why: a click with a modifier key asks the browser for another window, a background tab or a download.
          if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return
          event.preventDefault()
          onOpen()
        })
      }
      className="rounded-sm underline underline-offset-2 outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      {children}
      <span className="sr-only"> {strings.opensInNewTab}</span>
    </a>
  )
}
