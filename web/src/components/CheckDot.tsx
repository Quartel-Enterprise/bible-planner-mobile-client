import { Check } from 'lucide-react'

import { cn } from '@/lib/utils'

/** The mark of something completed (a week of the plan, a book): a check on a primary dot, decorative. */
export function CheckDot({ className }: { className?: string }) {
  return (
    <span
      aria-hidden
      className={cn(
        'flex size-[18px] shrink-0 items-center justify-center rounded-full bg-primary text-primary-foreground',
        className,
      )}
    >
      <Check className="size-3" strokeWidth={3} />
    </span>
  )
}
