import { Camera, IdCard, type LucideIcon } from 'lucide-react'

import { SheetDialog } from '@/components/SheetDialog'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import type { EditProfileEvents } from './model'

interface RowProps {
  icon: LucideIcon
  label: string
  onClick: () => void
  isDestructive?: boolean
}

/** One of the edit profile sheets' rows: an icon and what it does. */
export function SheetActionRow({ icon: Icon, label, onClick, isDestructive = false }: RowProps) {
  return (
    <button
      type="button"
      className={cn(
        'flex w-full items-center gap-4 rounded-xl px-3 py-3.5 text-left outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50',
        isDestructive && 'text-destructive hover:bg-destructive/10',
      )}
      onClick={onClick}
    >
      <Icon aria-hidden className={cn('size-6 shrink-0', !isDestructive && 'text-muted-foreground')} />
      {label}
    </button>
  )
}

/*
 * Why: the edit profile sheet: change the name or the photo. Each row swaps the sheet for its dialog through the
 * presenter, and Done closes it; only the first of them is sent, since each pops or replaces the route.
 */
export function EditProfileContent({ events }: { events: EditProfileEvents }) {
  const { account: strings } = useMessages()
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.editProfile.title}
      doneLabel={strings.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      <div className="-mx-3 flex flex-col">
        <SheetActionRow
          icon={IdCard}
          label={strings.editProfile.changeName}
          onClick={() => {
            once(() => {
              events.handleChangeNameClick()
            })
          }}
        />
        <SheetActionRow
          icon={Camera}
          label={strings.editProfile.changeImage}
          onClick={() => {
            once(() => {
              events.handleChangeImageClick()
            })
          }}
        />
      </div>
    </SheetDialog>
  )
}
