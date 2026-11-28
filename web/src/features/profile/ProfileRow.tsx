import { ChevronRight, ExternalLink, LoaderCircle } from 'lucide-react'
import { useId, type ReactNode } from 'react'

import { cn } from '@/lib/utils'

export type RowAccessory = 'chevron' | 'external' | 'progress'

interface RowProps {
  icon: ReactNode
  title: string
  /** null while isSubtitleLoading, or for a row without one. */
  subtitle?: string | null
  isSubtitleLoading?: boolean
  accessory?: RowAccessory
  isDestructive?: boolean
  onClick: () => void
}

/** A placeholder bar for text that is still loading, hidden from screen readers. */
export function SkeletonText({ className }: { className?: string }) {
  return <span aria-hidden className={cn('block h-3.5 animate-pulse rounded bg-muted', className)} />
}

function Accessory({ kind }: { kind: RowAccessory }) {
  if (kind === 'progress') return <LoaderCircle aria-hidden className="size-4 animate-spin text-muted-foreground" />
  const Icon = kind === 'external' ? ExternalLink : ChevronRight
  return <Icon aria-hidden className="size-4 text-muted-foreground" />
}

/**
 * One row of a profile section: an icon, a title and a subtitle, and what a click does (opens a screen, a page in a
 * new tab, or runs a while). The whole row is one button, named by its title and described by its subtitle.
 */
export function ProfileRow({
  icon,
  title,
  subtitle,
  isSubtitleLoading = false,
  accessory = 'chevron',
  isDestructive = false,
  onClick,
}: RowProps) {
  const titleId = useId()
  const subtitleId = useId()
  return (
    <li>
      <button
        type="button"
        onClick={onClick}
        aria-labelledby={titleId}
        aria-describedby={subtitle && !isSubtitleLoading ? subtitleId : undefined}
        aria-busy={accessory === 'progress' || undefined}
        className="flex w-full items-center gap-3 px-4 py-3 text-left transition-colors outline-none hover:bg-accent/50 focus-visible:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50 focus-visible:ring-inset"
      >
        <span
          aria-hidden
          className={cn(
            'flex size-9 shrink-0 items-center justify-center rounded-lg [&_svg]:size-5',
            isDestructive ? 'bg-destructive/10 text-destructive' : 'bg-secondary text-secondary-foreground',
          )}
        >
          {icon}
        </span>
        <span className="flex min-w-0 flex-1 flex-col gap-0.5">
          <span id={titleId} className={cn('font-medium', isDestructive && 'text-destructive')}>
            {title}
          </span>
          {isSubtitleLoading ? (
            <SkeletonText className="w-32" />
          ) : (
            subtitle && (
              <span id={subtitleId} className="text-sm text-muted-foreground">
                {subtitle}
              </span>
            )
          )}
        </span>
        <Accessory kind={accessory} />
      </button>
    </li>
  )
}

/** A titled group of rows, like a section of a settings list. */
export function ProfileSection({ title, children }: { title?: string; children: ReactNode }) {
  const titleId = useId()
  return (
    <section aria-labelledby={title ? titleId : undefined} className="flex flex-col gap-2">
      {title && (
        <h2 id={titleId} className="px-1 text-sm font-semibold text-muted-foreground">
          {title}
        </h2>
      )}
      <ul className="divide-y overflow-hidden rounded-xl border bg-card text-card-foreground">{children}</ul>
    </section>
  )
}
