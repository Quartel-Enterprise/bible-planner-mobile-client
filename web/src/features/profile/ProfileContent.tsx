import {
  BookOpen,
  Bookmark,
  CalendarDays,
  Camera,
  CircleArrowDown,
  Crown,
  FileText,
  Heart,
  Languages,
  LogOut,
  Mail,
  Palette,
  Sparkles,
  ThumbsUp,
  Trash2,
  UserX,
} from 'lucide-react'

import { LoadingState } from '@/components/LoadingState'
import { Button } from '@/components/ui/button'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import {
  annotationsSummaryText,
  bibleVersionSubtitle,
  languageSubtitle,
  otherVersionsText,
  planStartDateSubtitle,
  studySuggestionSubtitle,
  themeSubtitle,
} from './format'
import type { ProfileEvents, ProfileItemType, ProfileState } from './model'
import { ProfileAccountCard } from './ProfileAccountCard'
import { ProfileRow, ProfileSection } from './ProfileRow'

interface SectionProps {
  state: ProfileState
  events: ProfileEvents
}

function itemClick(events: ProfileEvents, type: ProfileItemType) {
  return () => {
    events.handleItemClick(type)
  }
}

/** The annotations of the selected Bible version, and what the other versions hold, in a section of its own. */
function AnnotationsSection({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  const summary = state.annotations
  return (
    <ProfileSection>
      <ProfileRow
        icon={<Bookmark />}
        title={strings.annotationsOption}
        subtitle={summary ? annotationsSummaryText(summary, strings) : null}
        note={summary ? otherVersionsText(summary, strings) : null}
        isSubtitleLoading={!summary}
        onClick={itemClick(events, 'ANNOTATIONS')}
      />
    </ProfileSection>
  )
}

/** Pro and donating, under one header, each where the shared state offers it. */
function ProSection({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  const subscription = state.subscription
  const showsProRow = state.isProCardVisible && subscription !== 'none'
  if (!showsProRow && !state.shouldShowDonateOption) return null
  return (
    <ProfileSection title={state.shouldShowDonateOption ? strings.proAndSupport : strings.proSection}>
      {showsProRow &&
        (subscription === 'pro' ? (
          <ProfileRow
            icon={<Crown />}
            title={strings.youArePro}
            subtitle={strings.proDescription}
            onClick={() => {
              events.handleProCardClick()
            }}
          />
        ) : (
          <ProfileRow
            icon={<Crown />}
            title={strings.becomePro}
            subtitle={strings.becomeProSubtitle}
            isSubtitleLoading={subscription === 'loading'}
            onClick={itemClick(events, 'BECOME_PRO')}
          />
        ))}
      {state.shouldShowDonateOption && (
        <ProfileRow
          icon={<Heart />}
          title={strings.donateOption}
          subtitle={strings.donateSubtitle}
          onClick={itemClick(events, 'DONATE')}
        />
      )}
    </ProfileSection>
  )
}

function PreferencesSection({ state, events }: SectionProps) {
  const messages = useMessages()
  const strings = messages.profile
  const locale = useLocale()
  return (
    <ProfileSection title={strings.preferences}>
      <ProfileRow
        icon={<Palette />}
        title={strings.themeOption}
        subtitle={themeSubtitle(state, strings)}
        isSubtitleLoading={state.theme == null}
        onClick={itemClick(events, 'THEME')}
      />
      <ProfileRow
        icon={<Languages />}
        title={strings.appLanguageOption}
        subtitle={languageSubtitle(state, messages)}
        isSubtitleLoading={state.language == null}
        onClick={itemClick(events, 'APP_LANGUAGE')}
      />
      <ProfileRow
        icon={<BookOpen />}
        title={strings.bibleVersionOption}
        subtitle={bibleVersionSubtitle(state, locale)}
        isSubtitleLoading={state.isBibleVersionLoading}
        onClick={itemClick(events, 'BIBLE_VERSION')}
      />
      <ProfileRow
        icon={<CalendarDays />}
        title={strings.startDate}
        subtitle={planStartDateSubtitle(state, locale, strings)}
        isSubtitleLoading={state.isPlanStartDateLoading}
        onClick={itemClick(events, 'EDIT_PLAN_START_DAY')}
      />
      <ProfileRow
        icon={<Sparkles />}
        title={strings.studySuggestionOption}
        subtitle={studySuggestionSubtitle(state, strings)}
        isSubtitleLoading={state.studySuggestion == null}
        onClick={itemClick(events, 'STUDY_SUGGESTION')}
      />
    </ProfileSection>
  )
}

function SupportAndAppSections({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  return (
    <>
      <ProfileSection title={strings.supportSection}>
        <ProfileRow icon={<Mail />} title={strings.contactSupportOption} onClick={itemClick(events, 'CONTACT_SUPPORT')} />
        <ProfileRow
          icon={<ThumbsUp />}
          title={strings.rateAppOption}
          accessory="external"
          onClick={itemClick(events, 'RATE_APP')}
        />
      </ProfileSection>
      <ProfileSection title={strings.appSection}>
        {state.isUpdateRowVisible && (
          <ProfileRow
            icon={<CircleArrowDown />}
            title={strings.checkForUpdatesOption}
            subtitle={
              state.isCheckingForUpdate
                ? strings.checkForUpdatesChecking
                : strings.checkForUpdatesSubtitle(state.appVersion)
            }
            accessory={state.isCheckingForUpdate ? 'progress' : 'chevron'}
            onClick={itemClick(events, 'CHECK_FOR_UPDATE')}
          />
        )}
        <ProfileRow
          icon={<FileText />}
          title={strings.releaseNotesOption}
          subtitle={strings.releaseNotesSubtitle}
          onClick={itemClick(events, 'RELEASE_NOTES')}
        />
      </ProfileSection>
      {state.isInstagramLinkVisible && (
        <ProfileSection title={strings.socialSection}>
          <ProfileRow
            icon={<Camera />}
            title={strings.instagram}
            accessory="external"
            onClick={itemClick(events, 'INSTAGRAM')}
          />
        </ProfileSection>
      )}
    </>
  )
}

function AccountDataSection({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  const isLoggedIn = state.account.status === 'logged_in'
  return (
    <>
      <ProfileSection title={strings.accountDataSection}>
        <ProfileRow
          icon={<Trash2 />}
          title={strings.deleteProgressOption}
          subtitle={strings.deleteProgressSubtitle}
          onClick={itemClick(events, 'DELETE_PROGRESS')}
        />
        {isLoggedIn && (
          <ProfileRow
            icon={<UserX />}
            title={strings.deleteAccountOption}
            subtitle={strings.deleteAccountSubtitle}
            onClick={itemClick(events, 'DELETE_ACCOUNT')}
          />
        )}
      </ProfileSection>
      {isLoggedIn && (
        <Button
          variant="outline"
          className="self-start"
          onClick={() => {
            events.handleLogoutClick()
          }}
        >
          <LogOut aria-hidden />
          {strings.logout}
        </Button>
      )}
    </>
  )
}

/** The legal links and the app version under the last section, like a site's footer. */
function LegalFooter({ state, events }: SectionProps) {
  const { profile: strings } = useMessages()
  const links: { type: ProfileItemType; label: string }[] = [
    { type: 'PRIVACY_POLICY', label: strings.privacyPolicy },
    { type: 'TERMS', label: strings.termsOfService },
  ]
  if (state.isPrivacyOptionsVisible) links.push({ type: 'PRIVACY_OPTIONS', label: strings.privacyOptions })
  return (
    <footer className="flex flex-col items-center gap-2 pb-4 text-xs text-muted-foreground">
      <ul className="flex flex-wrap justify-center gap-x-4 gap-y-1">
        {links.map((link) => (
          <li key={link.type}>
            <Button
              variant="link"
              size="sm"
              className="h-auto p-0 text-xs font-semibold text-primary"
              onClick={itemClick(events, link.type)}
            >
              {link.label}
            </Button>
          </li>
        ))}
      </ul>
      <p>{strings.appVersion(state.appVersion)}</p>
    </footer>
  )
}

/**
 * The Profile tab: the account, the annotations, Pro, the preferences, support, the app and the account's data. Every
 * row sends its event to the ViewModel, which opens the screen or the link through the shared back stack.
 */
export function ProfileContent({ state, events }: { state: ProfileState | null; events: ProfileEvents }) {
  if (!state) return <LoadingState />
  return (
    <div className="mx-auto flex max-w-2xl flex-col gap-5">
      <ProfileAccountCard account={state.account} events={events} />
      <AnnotationsSection state={state} events={events} />
      <ProSection state={state} events={events} />
      <PreferencesSection state={state} events={events} />
      <SupportAndAppSections state={state} events={events} />
      <AccountDataSection state={state} events={events} />
      <LegalFooter state={state} events={events} />
    </div>
  )
}
