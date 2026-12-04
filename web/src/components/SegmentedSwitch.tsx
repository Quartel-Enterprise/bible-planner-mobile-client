import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'

export interface SegmentedOption {
  readonly value: string
  readonly label: string
}

/**
 * Picks one of a few options, one always selected, drawn as shadcn/ui's tabs list (a muted track with the selected
 * option raised on it); arrow keys move between them. onChange runs only for another option than the selected one.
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
      className="w-full rounded-lg bg-muted p-[3px]"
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
          className="h-[30px] flex-auto rounded-md px-3.5 text-muted-foreground first:rounded-l-md last:rounded-r-md hover:bg-transparent hover:text-foreground data-[state=on]:bg-background data-[state=on]:text-foreground data-[state=on]:shadow-sm"
        >
          {option.label}
        </ToggleGroupItem>
      ))}
    </ToggleGroup>
  )
}
