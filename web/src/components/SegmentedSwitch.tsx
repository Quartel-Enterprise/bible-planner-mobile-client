import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'

export interface SegmentedOption {
  readonly value: string
  readonly label: string
}

/**
 * Picks one of a few options, one always selected; arrow keys move between them. onChange runs only for another
 * option than the selected one.
 */
export function SegmentedSwitch({
  label,
  value,
  options,
  onChange,
}: {
  label: string
  value: string
  options: readonly SegmentedOption[]
  onChange: (value: string) => void
}) {
  return (
    <ToggleGroup
      type="single"
      variant="outline"
      className="w-full bg-background"
      aria-label={label}
      value={value}
      onValueChange={(next) => {
        // Why: a single toggle group sends "" when the selected item is pressed again; one is always selected.
        if (next && next !== value) onChange(next)
      }}
    >
      {options.map((option) => (
        <ToggleGroupItem
          key={option.value}
          value={option.value}
          className="data-[state=on]:bg-primary data-[state=on]:text-primary-foreground"
        >
          {option.label}
        </ToggleGroupItem>
      ))}
    </ToggleGroup>
  )
}
