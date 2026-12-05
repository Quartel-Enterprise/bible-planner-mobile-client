import { useMessages } from '@/i18n/I18nProvider'

/** Where the legal texts are, as the presenters that show them (LoginPresenter, PaywallPresenter) give them. */
export interface LegalLinks {
  readonly termsOfServiceUrl: string
  readonly privacyPolicyUrl: string
}

/** A link to a legal text (the terms, the privacy policy), which opens in a new tab and says so to screen readers. */
export function LegalLink({ href, children }: { href: string; children: string }) {
  const strings = useMessages()
  return (
    <a
      href={href}
      target="_blank"
      rel="noopener noreferrer"
      className="rounded-sm underline underline-offset-2 outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      {children}
      <span className="sr-only"> {strings.opensInNewTab}</span>
    </a>
  )
}
