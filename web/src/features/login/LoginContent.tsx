import { Loader2 } from 'lucide-react'
import { useEffect, useState } from 'react'

import { LegalLink } from '@/components/LegalLink'
import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { LoginMessages } from '@/i18n/messages'
import { keyedLookup } from '@/lib/keyed'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { loginErrorText } from './format'
import type { LoginEvents, LoginLinks, LoginState } from './model'
import { ProviderLogo } from './ProviderLogo'

/** A provider's button label; a key Kotlin adds later shows as it is. */
function providerLabel(provider: string, strings: LoginMessages): string {
  return keyedLookup(strings.continueWith, provider, provider)
}

/*
 * Why: the browser's back button can bring the page back from the back-forward cache as it left for the provider's
 * OAuth page, with a provider still starting that no result will ever clear. True from then until the next click.
 */
function useIsRestoredFromCache(): [boolean, () => void] {
  const [isRestored, setIsRestored] = useState(false)
  useEffect(() => {
    const onPageShow = (event: PageTransitionEvent) => {
      if (event.persisted) setIsRestored(true)
    }
    window.addEventListener('pageshow', onPageShow)
    return () => {
      window.removeEventListener('pageshow', onPageShow)
    }
  }, [])
  return [
    isRestored,
    () => {
      setIsRestored(false)
    },
  ]
}

/*
 * Why: every provider button is off while one starts, since starting a sign-in sends the page to the provider's OAuth
 * page and a second start would race it.
 */
function ProviderButtons({ state, events }: { state: LoginState; events: LoginEvents }) {
  const { login: strings } = useMessages()
  const [isRestoredFromCache, clearRestoredFromCache] = useIsRestoredFromCache()
  const loadingProvider = isRestoredFromCache ? null : state.loadingProvider
  const isStarting = loadingProvider != null
  return (
    <div className="flex flex-col gap-3">
      {state.providers.map((provider) => {
        const isLoading = provider === loadingProvider
        return (
          <Button
            key={provider}
            variant="outline"
            /*
             * Why: each provider's own button, as its brand asks: Google's on a neutral surface with the colored G,
             * Apple's black on the light theme and white on the dark one (the foreground, with the page behind as its
             * text), so neither is the app's primary.
             */
            className={cn(
              'h-10 w-full gap-2.5',
              provider === 'apple' &&
                'border-transparent bg-foreground text-background hover:bg-foreground/90 hover:text-background dark:border-transparent dark:bg-foreground dark:hover:bg-foreground/90',
            )}
            disabled={isStarting}
            aria-busy={isLoading}
            onClick={() => {
              clearRestoredFromCache()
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
