import { NavigationPresenter, type JsRoute } from 'bibleplanner-shared'
import { useCallback } from 'react'

import { AppPreferencesProvider } from '@/app/AppPreferencesProvider'
import { MainScreen } from '@/app/MainScreen'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { LoadingState } from '@/components/LoadingState'
import { AnnotationsScreen } from '@/features/annotations/AnnotationsScreen'
import { BibleVersionDialog } from '@/features/bible-version/BibleVersionDialog'
import { CongratsDialog } from '@/features/congrats/CongratsDialog'
import { ContactSupportDialog } from '@/features/contact-support/ContactSupportDialog'
import { DayScreen } from '@/features/day/DayScreen'
import { DeleteNotesDialog } from '@/features/delete-notes/DeleteNotesDialog'
import { EditPlanStartDateDialog } from '@/features/edit-plan-start-date/EditPlanStartDateDialog'
import { LoginDialog } from '@/features/login/LoginDialog'
import { LoginSyncNudgeDialog } from '@/features/login-sync-nudge/LoginSyncNudgeDialog'
import { LoginWarningDialog } from '@/features/login-warning/LoginWarningDialog'
import { PaywallScreen } from '@/features/paywall/PaywallScreen'
import { PaywallTeaserDialog } from '@/features/paywall-teaser/PaywallTeaserDialog'
import { AppLanguageDialog } from '@/features/preferences/AppLanguageDialog'
import { ThemeSelectionDialog } from '@/features/preferences/ThemeSelectionDialog'
import { ReadScreen } from '@/features/read/ReadScreen'
import { ReaderAppearanceDialog } from '@/features/reader-appearance/ReaderAppearanceDialog'
import { ReleaseNotesScreen } from '@/features/release-notes/ReleaseNotesScreen'
import { StudySuggestionDialog } from '@/features/study-suggestion/StudySuggestionDialog'
import { SubscriptionDetailsDialog } from '@/features/subscription-details/SubscriptionDetailsDialog'
import { NavigationHost, type ScreenControls } from '@/navigation/NavigationHost'
import { UnsupportedRouteScreen } from '@/navigation/UnsupportedRouteScreen'
import { useHistorySync } from '@/navigation/useHistorySync'

function renderScreen(route: JsRoute, controls: ScreenControls) {
  if (route.kind === 'main') return <MainScreen />
  if (route.kind === 'day' && route.day) return <DayScreen route={route.day} />
  if (route.kind === 'read' && route.read) return <ReadScreen route={route.read} />
  if (route.kind === 'release_notes') return <ReleaseNotesScreen />
  if (route.kind === 'annotations') return <AnnotationsScreen />
  if (route.kind === 'paywall' && route.paywall) return <PaywallScreen route={route.paywall} />
  return <UnsupportedRouteScreen onBack={controls.onBack} />
}

function renderDialog(route: JsRoute) {
  if (route.kind === 'delete_notes' && route.deleteNotes) return <DeleteNotesDialog route={route.deleteNotes} />
  if (route.kind === 'theme') return <ThemeSelectionDialog />
  if (route.kind === 'app_language') return <AppLanguageDialog />
  if (route.kind === 'contact_support') return <ContactSupportDialog />
  if (route.kind === 'bible_version') return <BibleVersionDialog />
  if (route.kind === 'edit_plan_start_date') return <EditPlanStartDateDialog />
  if (route.kind === 'study_suggestion') return <StudySuggestionDialog />
  if (route.kind === 'reader_appearance') return <ReaderAppearanceDialog />
  if (route.kind === 'login') return <LoginDialog />
  if (route.kind === 'login_warning' && route.loginWarning) return <LoginWarningDialog route={route.loginWarning} />
  if (route.kind === 'login_sync_nudge') return <LoginSyncNudgeDialog />
  if (route.kind === 'paywall_teaser' && route.paywallTeaser) return <PaywallTeaserDialog route={route.paywallTeaser} />
  if (route.kind === 'congrats') return <CongratsDialog />
  if (route.kind === 'subscription_details') return <SubscriptionDetailsDialog />
  return null
}

/**
 * The app: the screens of the shared back stack, which the presenters' ViewModels push and pop as on the other
 * platforms, with the browser's back and forward buttons moving through them, in the stored theme and language.
 */
export function App() {
  const navigation = usePresenter(() => new NavigationPresenter())
  const stack = useWatch(navigation, (p, onChange: (stack: JsRoute[]) => void) => p.observeStack(onChange))
  useHistorySync(navigation, stack?.length ?? null)
  // Why: stable, so the screens NavigationHost keeps mounted don't re-render on every change of the stack.
  const onBack = useCallback(() => {
    navigation?.navigateBack()
  }, [navigation])
  return (
    <AppPreferencesProvider>
      <div className="min-h-svh bg-background text-foreground">
        {navigation && stack ? (
          <NavigationHost stack={stack} renderScreen={renderScreen} renderDialog={renderDialog} onBack={onBack} />
        ) : (
          <LoadingState />
        )}
      </div>
    </AppPreferencesProvider>
  )
}
