import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { useMessages } from '@/i18n/I18nProvider'
import { isLocale } from '@/i18n/messages'
import { useOnce } from '@/lib/useOnce'
import { ChoiceList } from './ChoiceList'
import { SyncToggle } from './SyncToggle'
import type { AppLanguageEvents, AppLanguageSelection } from './model'

/*
 * Why: the app language sheet: the languages the app has, and saving the choice to the account. Picking a language
 * stores it and closes the sheet through the ViewModel, so the pick shares the once guard with Done and Escape.
 * Each language is named in the page's language, as on the other platforms.
 */
export function AppLanguageContent({
  state,
  events,
}: {
  state: AppLanguageSelection | null
  events: AppLanguageEvents
}) {
  const { preferences: strings, languageNames } = useMessages()
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.languageTitle}
      doneLabel={strings.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      {state ? (
        <>
          <ChoiceList
            label={strings.languageTitle}
            value={state.selectedLanguage}
            choices={state.languages.filter(isLocale).map((locale) => ({ value: locale, label: languageNames[locale] }))}
            onSelect={(locale) => {
              once(() => {
                events.handleLanguageSelect(locale)
              })
            }}
          />
          <SyncToggle
            isOn={state.isSyncEnabled}
            isLoggedIn={state.isLoggedIn}
            description={strings.languageSyncDescription}
            events={events}
          />
        </>
      ) : (
        <LoadingState />
      )}
    </SheetDialog>
  )
}
