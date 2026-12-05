import type { ReactNode } from 'react'

import { FrameHeader } from '@/components/FrameHeader'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { useScreenLabel } from '@/navigation/screenPath'

interface Props {
  title: string
  /** What the study is about, such as the day's passages; null until it is known. */
  subtitle: string | null | undefined
  /** The screen's own back event, sent when the app goes back from it to the screen right under it. */
  onBack: () => void
  /** What the heading ends with, such as the chapter study's chat button. */
  action?: ReactNode
  children: ReactNode
}

/**
 * A study's page inside the app's frame: its breadcrumb, then a reading column with the study's title over what it is
 * about. A screen pushed over the study (its chat, the reader a cross reference opens) names it in its own breadcrumb.
 */
export function StudyPage({ title, subtitle, onBack, action, children }: Props) {
  useScreenLabel(title, onBack)
  return (
    <>
      <FrameHeader>
        <ScreenBreadcrumb current={title} />
      </FrameHeader>
      <main className="p-4 md:p-6 lg:px-8">
        <div className="mx-auto flex w-full max-w-[680px] flex-col gap-4">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div className="flex min-w-0 flex-col gap-1">
              <h1 className="text-2xl leading-8 font-semibold tracking-tight">{title}</h1>
              {subtitle && <p className="text-sm text-muted-foreground">{subtitle}</p>}
            </div>
            {action}
          </div>
          {children}
        </div>
      </main>
    </>
  )
}
