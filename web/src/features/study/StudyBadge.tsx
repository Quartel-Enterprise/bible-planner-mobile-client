import type { ReactNode } from 'react'

import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'

/**
 * What a study costs, beside the title of a card that leads to it (the free analyses left, Pro, or that it is
 * generated already): a neutral pill, so the card's own action stays its only accent. className gives its surface
 * where the card's isn't the page's.
 */
export function StudyBadge({ className, children }: { className?: string; children: ReactNode }) {
  return (
    <Badge variant="secondary" className={cn('shrink-0 rounded-full font-bold text-muted-foreground', className)}>
      {children}
    </Badge>
  )
}
