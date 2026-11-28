import type { ReactNode } from 'react'

import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'

export interface Choice {
  readonly value: string
  readonly label: string
  readonly icon?: ReactNode
}

/**
 * A single choice list, like the theme's or the language's: arrow keys move between the choices, and onSelect runs
 * only for another choice than the selected one.
 */
export function ChoiceList({
  label,
  value,
  choices,
  onSelect,
}: {
  label: string
  value: string
  choices: readonly Choice[]
  onSelect: (value: string) => void
}) {
  return (
    <RadioGroup
      aria-label={label}
      value={value}
      onValueChange={(next) => {
        if (next !== value) onSelect(next)
      }}
      className="gap-0 divide-y overflow-hidden rounded-xl border bg-card text-card-foreground"
    >
      {choices.map((choice) => (
        <label
          key={choice.value}
          className="flex cursor-pointer items-center gap-3 px-4 py-3 transition-colors hover:bg-accent/50 has-focus-visible:bg-accent/50 [&_svg]:size-5 [&_svg]:shrink-0"
        >
          {choice.icon && (
            <span aria-hidden className="text-primary">
              {choice.icon}
            </span>
          )}
          <span className="flex-1">{choice.label}</span>
          <RadioGroupItem value={choice.value} />
        </label>
      ))}
    </RadioGroup>
  )
}
