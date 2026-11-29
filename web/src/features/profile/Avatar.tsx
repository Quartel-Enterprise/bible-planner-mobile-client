import { UserRound } from 'lucide-react'
import { useState } from 'react'

import { cn } from '@/lib/utils'
import { initials } from './format'

interface Props {
  photoUrl: string | null | undefined
  displayName: string | null | undefined
  /** The size, and anything else the place it shows in needs. */
  className: string
}

/** The account's photo, or the name's initials when there is none or it fails to load. */
export function Avatar({ photoUrl, displayName, className }: Props) {
  const [failedUrl, setFailedUrl] = useState<string | null>(null)
  if (photoUrl && photoUrl !== failedUrl) {
    return (
      <img
        src={photoUrl}
        alt=""
        referrerPolicy="no-referrer"
        className={cn('rounded-full object-cover', className)}
        onError={() => {
          setFailedUrl(photoUrl)
        }}
      />
    )
  }
  const letters = initials(displayName)
  return (
    <span
      className={cn(
        'flex items-center justify-center rounded-full bg-primary font-semibold text-primary-foreground',
        className,
      )}
    >
      {letters || <UserRound aria-hidden className="size-1/2" />}
    </span>
  )
}
