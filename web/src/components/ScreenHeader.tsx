import { ArrowLeft } from 'lucide-react'
import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { useHeaderHeightVariable } from '@/lib/useHeaderHeightVariable'

interface Props {
  title: string
  /** A line under the title, such as the chapter a study is about. */
  subtitle?: string | null
  backLabel: string
  onBack: () => void
  /** What the header ends with, such as the day's ask the AI button. */
  actions?: ReactNode
}

/** The header of a screen pushed over the main one: a back button, the screen's title and its actions. */
export function ScreenHeader({ title, subtitle, backLabel, onBack, actions }: Props) {
  const headerRef = useHeaderHeightVariable()
  return (
    <header ref={headerRef} className="sticky top-0 z-10 border-b bg-background/90 backdrop-blur">
      <div className="mx-auto flex max-w-3xl items-center gap-2 px-4 py-2">
        <Button variant="ghost" size="icon" aria-label={backLabel} onClick={onBack}>
          <ArrowLeft aria-hidden />
        </Button>
        {subtitle ? (
          <div className="min-w-0 flex-1">
            <h1 className="truncate text-lg leading-tight font-semibold">{title}</h1>
            <p className="truncate text-sm text-primary">{subtitle}</p>
          </div>
        ) : (
          <h1 className="min-w-0 flex-1 truncate text-lg font-semibold">{title}</h1>
        )}
        {actions}
      </div>
    </header>
  )
}
