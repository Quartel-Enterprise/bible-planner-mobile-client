import { ChevronRight, CircleAlert, CircleUser, Pencil, UserRound } from 'lucide-react'
import { useState } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { accountSubtitle, accountTitle, initials } from './format'
import type { ProfileAccount, ProfileEvents } from './model'
import { SkeletonText } from './ProfileRow'

const cardClass = 'flex items-center gap-3 rounded-xl border bg-card p-4 text-card-foreground'

/** The account's photo, or the name's initials when there is none or it fails to load. */
function Avatar({ account }: { account: ProfileAccount }) {
  const [failedUrl, setFailedUrl] = useState<string | null>(null)
  const photoUrl = account.photoUrl
  if (photoUrl && photoUrl !== failedUrl) {
    return (
      <img
        src={photoUrl}
        alt=""
        referrerPolicy="no-referrer"
        className="size-12 rounded-full object-cover"
        onError={() => {
          setFailedUrl(photoUrl)
        }}
      />
    )
  }
  const letters = initials(account.displayName)
  return (
    <span className="flex size-12 items-center justify-center rounded-full bg-primary font-semibold text-primary-foreground">
      {letters || <UserRound aria-hidden className="size-6" />}
    </span>
  )
}

function AccountText({ account }: { account: ProfileAccount }) {
  const { profile: strings } = useMessages()
  return (
    <span className="flex min-w-0 flex-1 flex-col">
      <span className="truncate font-semibold">{accountTitle(account, strings)}</span>
      <span className="truncate text-sm text-muted-foreground">{accountSubtitle(account, strings)}</span>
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
        <Avatar account={account} />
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
        variant="ghost"
        size="icon"
        aria-label={strings.editProfile}
        onClick={() => {
          events.handleEditProfileClick()
        }}
      >
        <Pencil aria-hidden />
      </Button>
    </div>
  )
}

/** The account at the top of the profile: who is signed in, the way to sign in, or a sign in that failed. */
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
        <Icon
          aria-hidden
          className={account.status === 'error' ? 'size-12 text-destructive' : 'size-12 text-muted-foreground'}
        />
        <AccountText account={account} />
      </div>
      {account.status !== 'error' && (
        <Button
          onClick={() => {
            events.handleLoginClick()
          }}
        >
          {strings.signIn}
        </Button>
      )}
    </div>
  )
}
