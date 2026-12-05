import { ChevronRight, CircleAlert, CircleUser } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { Avatar } from './Avatar'
import { accountSubtitle, accountTitle } from './format'
import type { ProfileAccount, ProfileEvents } from './model'
import { SkeletonText } from './ProfileRow'

const cardClass = 'flex items-center gap-3 rounded-xl border bg-card p-4 text-card-foreground'

function AccountText({ account }: { account: ProfileAccount }) {
  const { profile: strings } = useMessages()
  return (
    <span className="flex min-w-0 flex-1 flex-col">
      <span className="truncate text-sm leading-5 font-semibold">{accountTitle(account, strings)}</span>
      <span className="truncate text-sm leading-5 text-muted-foreground">{accountSubtitle(account, strings)}</span>
    </span>
  )
}

/** The signed in account: the avatar, the account and the edit button are each their own button. */
function LoggedInCard({ account, events }: { account: ProfileAccount; events: ProfileEvents }) {
  const { profile: strings } = useMessages()
  return (
    <div className={cardClass}>
      <button
        type="button"
        aria-label={strings.photo}
        className="shrink-0 rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleAvatarClick()
        }}
      >
        <Avatar photoUrl={account.photoUrl} displayName={account.displayName} className="size-12" />
      </button>
      <button
        type="button"
        className="flex min-w-0 flex-1 items-center gap-2 rounded-md text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleAccountCardClick()
        }}
      >
        <AccountText account={account} />
        <ChevronRight aria-hidden className="size-4 shrink-0 text-muted-foreground" />
      </button>
      <Button
        variant="outline"
        size="sm"
        onClick={() => {
          events.handleEditProfileClick()
        }}
      >
        {strings.editProfile}
      </Button>
    </div>
  )
}

/** The account at the top of the profile: who is signed in, or the way to sign in, after a sign in that failed too. */
export function ProfileAccountCard({ account, events }: { account: ProfileAccount; events: ProfileEvents }) {
  const { profile: strings } = useMessages()
  if (account.status === 'logged_in') return <LoggedInCard account={account} events={events} />
  if (account.status === 'loading') {
    return (
      <div className={cardClass} aria-busy="true">
        <span aria-hidden className="size-12 shrink-0 animate-pulse rounded-full bg-muted" />
        <span className="flex flex-1 flex-col gap-2">
          <SkeletonText className="w-40" />
          <SkeletonText className="w-56" />
        </span>
      </div>
    )
  }
  const Icon = account.status === 'error' ? CircleAlert : CircleUser
  return (
    <div className="flex flex-col gap-3 rounded-xl border bg-card p-4 text-card-foreground">
      <div className="flex items-center gap-3">
        <span
          aria-hidden
          className={cn(
            'flex size-12 shrink-0 items-center justify-center rounded-full',
            account.status === 'error' ? 'bg-destructive/10 text-destructive' : 'bg-muted text-muted-foreground',
          )}
        >
          <Icon className="size-6" />
        </span>
        <AccountText account={account} />
      </div>
      {/* Why: a sign in that failed offers to sign in again, the same way a signed out account signs in. */}
      <Button
        className="self-start"
        onClick={() => {
          events.handleLoginClick()
        }}
      >
        {strings.signIn}
      </Button>
    </div>
  )
}
