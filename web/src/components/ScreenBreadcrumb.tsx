import { ArrowLeft, Slash } from 'lucide-react'
import { Fragment } from 'react'

import {
  Breadcrumb,
  BreadcrumbItem,
  BreadcrumbLink,
  BreadcrumbList,
  BreadcrumbPage,
  BreadcrumbSeparator,
} from '@/components/ui/breadcrumb'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { useScreenParents, useUnnamedParentBack } from '@/navigation/screenPath'

interface Props {
  /** What the screen sits in without being a screen of its own, such as a day's week, drawn before the screen's name. */
  groups?: readonly string[]
  /** The screen's name. */
  current: string
}

interface Crumb {
  readonly key: string
  readonly label: string
  readonly onClick?: () => void
}

/** How many crumbs a phone shows, counted from the screen's own name. */
const PHONE_CRUMBS = 2

/**
 * Where a screen inside the app's frame is: the named screens under it on the back stack, each a way back to it, then
 * the groups it sits in and its own name. A phone keeps the last two, as the tabs below already name the first. A screen
 * opened from one that has no name here (a screen that still fills the page, or one whose name hasn't loaded) gets a
 * back button before them, since no name leads back to it.
 */
export function ScreenBreadcrumb({ groups = [], current }: Props) {
  const strings = useMessages()
  const parents = useScreenParents()
  const backToUnnamedParent = useUnnamedParentBack()
  const crumbs: Crumb[] = [
    ...parents.map((parent) => ({
      key: `parent-${parent.id}`,
      label: parent.label,
      onClick: parent.open,
    })),
    ...groups.map((group, index) => ({ key: `group-${String(index)}`, label: group })),
  ]
  const firstOnPhone = crumbs.length + 1 - PHONE_CRUMBS
  return (
    <>
      {backToUnnamedParent && (
        <Button variant="ghost" size="icon" aria-label={strings.back} className="-ms-2" onClick={backToUnnamedParent}>
          <ArrowLeft aria-hidden />
        </Button>
      )}
      <Breadcrumb aria-label={strings.breadcrumb} className="min-w-0">
        <BreadcrumbList className="flex-nowrap">
          {crumbs.map((crumb, index) => (
            <Fragment key={crumb.key}>
              <BreadcrumbItem className={cn('whitespace-nowrap', index < firstOnPhone && 'max-md:hidden')}>
                {crumb.onClick ? (
                  <BreadcrumbLink asChild>
                    <button
                      type="button"
                      className="rounded-sm outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
                      onClick={crumb.onClick}
                    >
                      {crumb.label}
                    </button>
                  </BreadcrumbLink>
                ) : (
                  crumb.label
                )}
              </BreadcrumbItem>
              <BreadcrumbSeparator className={cn(index < firstOnPhone && 'max-md:hidden')}>
                <Slash />
              </BreadcrumbSeparator>
            </Fragment>
          ))}
          <BreadcrumbItem className="min-w-0">
            <BreadcrumbPage className="truncate font-medium">{current}</BreadcrumbPage>
          </BreadcrumbItem>
        </BreadcrumbList>
      </Breadcrumb>
    </>
  )
}
