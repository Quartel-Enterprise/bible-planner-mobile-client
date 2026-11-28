import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'
import { useMessages } from '@/i18n/I18nProvider'

const planKeys = ['chronological', 'books'] as const

/** Switches between the chronological and the book order; arrow keys move between the two. */
export function PlanOrderSwitch({ plan, onPlanChange }: { plan: string; onPlanChange: (plan: string) => void }) {
  const { readingPlan: strings } = useMessages()
  const labels: Record<(typeof planKeys)[number], string> = {
    chronological: strings.orderChronological,
    books: strings.orderBooks,
  }
  return (
    <ToggleGroup
      type="single"
      variant="outline"
      className="w-full bg-background"
      aria-label={strings.planOrder}
      value={plan}
      onValueChange={(next) => {
        // Why: a single toggle group sends "" when the selected item is pressed again; a plan is always selected.
        if (next && next !== plan) onPlanChange(next)
      }}
    >
      {planKeys.map((key) => (
        <ToggleGroupItem key={key} value={key} className="data-[state=on]:bg-primary data-[state=on]:text-primary-foreground">
          {labels[key]}
        </ToggleGroupItem>
      ))}
    </ToggleGroup>
  )
}
