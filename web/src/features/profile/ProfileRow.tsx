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
  /** A line under the subtitle in the primary color, such as what the other Bible versions hold. */
  note?: string | null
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
 * new tab, or runs a while). The whole row is one button, named by its title and described by its subtitle. Every row
 * is neutral, the ones that delete too: red is kept for the button that confirms, in the dialog the row opens.
 */
export function ProfileRow({
  icon,
  title,
  subtitle,
  isSubtitleLoading = false,
  accessory = 'chevron',
  note = null,
  onClick,
}: RowProps) {
  const titleId = useId()
  const subtitleId = useId()
  const noteId = useId()
  // Why: two ids, so the description reads the subtitle and the note as two phrases instead of running them together.
  const describedBy = [subtitle ? subtitleId : null, note ? noteId : null].filter((id) => id !== null).join(' ')
  return (
    <li>
      <button
        type="button"
        onClick={onClick}
        aria-labelledby={titleId}
        aria-describedby={describedBy !== '' && !isSubtitleLoading ? describedBy : undefined}
        aria-busy={accessory === 'progress' || undefined}
        className="flex min-h-[52px] w-full items-center gap-3 px-4 py-2 text-left transition-colors outline-none hover:bg-accent/50 focus-visible:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50 focus-visible:ring-inset"
      >
        <span aria-hidden className="shrink-0 [&_svg]:size-[18px]">
          {icon}
        </span>
        <span className="flex min-w-0 flex-1 flex-col">
          <span id={titleId} className="text-sm leading-5 font-medium">
            {title}
          </span>
          {isSubtitleLoading ? (
            <SkeletonText className="my-0.5 w-32" />
          ) : (
            (subtitle || note) && (
              <span className="flex flex-col text-[13px] leading-[18px] text-muted-foreground">
                {subtitle && <span id={subtitleId}>{subtitle}</span>}
                {note && (
                  <span id={noteId} className="text-primary">
                    {note}
                  </span>
                )}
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
        <h2 id={titleId} className="text-sm leading-5 font-semibold text-muted-foreground">
          {title}
        </h2>
      )}
      <ul className="divide-y overflow-hidden rounded-xl border bg-card text-card-foreground">{children}</ul>
    </section>
  )
}
