import { isLocale, type Messages, type PlatformKey } from '@/i18n/messages'
import type { ContactSupport } from './model'

export interface DiagnosticsRow {
  readonly label: string
  readonly value: string
}

const platformKeys: readonly PlatformKey[] = ['android', 'ios', 'desktop', 'web']

function isPlatformKey(key: string): key is PlatformKey {
  return (platformKeys as readonly string[]).includes(key)
}

/*
 * Why: what the support email will include, as the SwiftUI sheet lists it: the language and the subscription stay
 * empty while they load (and the subscription where the platform has none), and the account says it isn't connected
 * when nobody is signed in.
 */
export function diagnosticsRows(state: ContactSupport, messages: Messages): DiagnosticsRow[] {
  const strings = messages.contactSupport
  const language = state.language
  const subscription = state.subscription
  return [
    { label: strings.appVersionLabel, value: state.appVersion },
    {
      label: strings.platformLabel,
      value: isPlatformKey(state.platform) ? strings.platforms[state.platform] : state.platform,
    },
    { label: strings.languageLabel, value: isLocale(language) ? messages.languageNames[language] : '' },
    { label: strings.accountLabel, value: state.accountEmail ?? strings.accountNotConnected },
    {
      label: strings.subscriptionLabel,
      value: subscription === 'free' || subscription === 'pro' ? strings.subscriptions[subscription] : '',
    },
  ]
}
