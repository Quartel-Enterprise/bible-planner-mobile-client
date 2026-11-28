import { SegmentedSwitch } from '@/components/SegmentedSwitch'
import { useMessages } from '@/i18n/I18nProvider'

/** Switches between the chronological and the book order; arrow keys move between the two. */
export function PlanOrderSwitch({ plan, onPlanChange }: { plan: string; onPlanChange: (plan: string) => void }) {
  const { readingPlan: strings } = useMessages()
  return (
    <SegmentedSwitch
      label={strings.planOrder}
      value={plan}
      options={[
        { value: 'chronological', label: strings.orderChronological },
        { value: 'books', label: strings.orderBooks },
      ]}
      onChange={onPlanChange}
    />
  )
}
