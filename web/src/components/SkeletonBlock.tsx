import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'

/**
 * A shape standing for a part of a screen that is still loading: shadcn/ui's skeleton with the corners of the cards it
 * stands for, still when the reader asked for less motion, and hidden from screen readers. className gives its size.
 */
export function SkeletonBlock({ className }: { className: string }) {
  return <Skeleton aria-hidden className={cn('rounded-lg motion-reduce:animate-none', className)} />
}
