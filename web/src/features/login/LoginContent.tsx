import { Loader2 } from 'lucide-react'

import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { LoginMessages, LoginProviderKey } from '@/i18n/messages'
import { useOnce } from '@/lib/useOnce'
import { loginErrorText } from './format'
import type { LoginEvents, LoginLinks, LoginState } from './model'
import { ProviderLogo } from './ProviderLogo'

/** A provider's button label; a key Kotlin adds later shows as it is. */
function providerLabel(provider: string, strings: LoginMessages): string {
  return Object.hasOwn(strings.continueWith, provider)
    ? strings.continueWith[provider as LoginProviderKey]
    : provider
}

function LegalLink({ href, children }: { href: string; children: string }) {
  const { login: strings } = useMessages()
  return (
    <a href={href} target="_blank" rel="noopener noreferrer" className="underline underline-offset-2 hover:text-foreground">
      {children}
      <span className="sr-only"> {strings.opensInNewTab}</span>
    </a>
  )
}

/*
 * Why: every provider button is off while one starts, since starting a sign-in sends the page to the provider's OAuth
 * page and a second start would race it.
 */
function ProviderButtons({ state, events }: { state: LoginState; events: LoginEvents }) {
  const { login: strings } = useMessages()
  const isStarting = state.loadingProvider != null
  return (
    <div className="flex flex-col gap-3">
      {state.providers.map((provider) => {
        const isLoading = provider === state.loadingProvider
        return (
          <Button
            key={provider}
            variant="outline"
            className="h-12 w-full gap-3 rounded-xl text-base"
            disabled={isStarting}
            aria-busy={isLoading}
            onClick={() => {
              events.handleProviderClick(provider)
            }}
          >
            {isLoading ? <Loader2 aria-hidden className="size-5 animate-spin" /> : <ProviderLogo provider={provider} />}
            {providerLabel(provider, strings)}
          </Button>
        )
      })}
    </div>
  )
}

/**
 * The login sheet: a button per sign-in provider, the error of the last try, the terms it accepts and a way out. It
 * stays open until the ViewModel pops it (Not now, Done, Escape), and a sign-in leaves the page for the provider's.
 */
export function LoginContent({
  state,
  links,
  events,
}: {
  state: LoginState | null
  links: LoginLinks
  events: LoginEvents
}) {
  const { login: strings, preferences } = useMessages()
  // Why: each way out pops the back stack once it lands, so a second one would pop the screen below too.
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.title}
      doneLabel={preferences.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      {state ? <ProviderButtons state={state} events={events} /> : <LoadingState />}
      {state?.error && (
        <p role="alert" className="text-center text-sm text-destructive">
          {loginErrorText(state.error, strings)}
        </p>
      )}
      <p className="text-center text-xs text-muted-foreground">
        {strings.termsBefore}
        <LegalLink href={links.termsOfServiceUrl}>{strings.termsOfService}</LegalLink>
        {strings.termsBetween}
        <LegalLink href={links.privacyPolicyUrl}>{strings.privacyPolicy}</LegalLink>
        {strings.termsAfter}
      </p>
      <Button
        variant="ghost"
        className="self-center text-muted-foreground"
        onClick={() => {
          once(() => {
            events.handleNotNow()
          })
        }}
      >
        {strings.notNow}
      </Button>
    </SheetDialog>
  )
}
