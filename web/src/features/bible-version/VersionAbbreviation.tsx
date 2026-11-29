import { cn } from '@/lib/utils'
import { abbreviation } from './format'

/** A version's chip: the first letters of its id, filled while it is the selected one, as the apps show it. */
export function VersionAbbreviation({ versionId, isSelected }: { versionId: string; isSelected: boolean }) {
  return (
    <span
      aria-hidden
      className={cn(
        'flex size-9 shrink-0 items-center justify-center rounded-[10px] text-xs font-semibold',
        isSelected ? 'bg-primary text-primary-foreground' : 'bg-secondary text-secondary-foreground',
      )}
    >
      {abbreviation(versionId)}
    </span>
  )
}
