import { Check } from 'lucide-react'
import { useRef, useState, type KeyboardEvent, type ReactNode } from 'react'

import { cn } from '@/lib/utils'

export interface Choice {
  readonly value: string
  readonly label: string
  readonly icon?: ReactNode
}

/** The index the focus moves to for a navigation key, null for another key. */
function nextIndex(key: string, index: number, count: number): number | null {
  if (key === 'ArrowDown') return (index + 1) % count
  if (key === 'ArrowUp') return (index - 1 + count) % count
  if (key === 'Home') return 0
  if (key === 'End') return count - 1
  return null
}

/*
 * Why: a single choice list, like the theme's or the language's, as a listbox whose arrow keys only move the focus
 * (roving tabindex): picking a language stores it and closes the sheet, so a radio group, which selects on every arrow
 * press, would close it on the first one. A click, Enter or Space selects, and onSelect runs only for another choice
 * than the selected one.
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
  const selectedIndex = Math.max(
    choices.findIndex((choice) => choice.value === value),
    0,
  )
  const [focusedIndex, setFocusedIndex] = useState<number | null>(null)
  const activeIndex = focusedIndex !== null && focusedIndex < choices.length ? focusedIndex : selectedIndex
  const optionRefs = useRef<(HTMLDivElement | null)[]>([])
  const select = (next: string) => {
    if (next !== value) onSelect(next)
  }
  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>, index: number, choice: Choice) => {
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault()
      select(choice.value)
      return
    }
    const target = nextIndex(event.key, index, choices.length)
    if (target === null) return
    event.preventDefault()
    setFocusedIndex(target)
    optionRefs.current[target]?.focus()
  }
  return (
    <div
      role="listbox"
      aria-label={label}
      className="divide-y overflow-hidden rounded-xl border bg-card text-card-foreground"
    >
      {choices.map((choice, index) => {
        const isSelected = choice.value === value
        return (
          <div
            key={choice.value}
            ref={(element) => {
              optionRefs.current[index] = element
            }}
            role="option"
            aria-selected={isSelected}
            tabIndex={index === activeIndex ? 0 : -1}
            onClick={() => {
              select(choice.value)
            }}
            onFocus={() => {
              setFocusedIndex(index)
            }}
            onKeyDown={(event) => {
              onKeyDown(event, index, choice)
            }}
            className="flex cursor-pointer items-center gap-3 px-4 py-3 transition-colors outline-none hover:bg-accent/50 focus-visible:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50 focus-visible:ring-inset [&_svg]:size-5 [&_svg]:shrink-0"
          >
            {choice.icon && (
              <span aria-hidden className="text-primary">
                {choice.icon}
              </span>
            )}
            <span className="flex-1">{choice.label}</span>
            <Check aria-hidden className={cn('text-primary', !isSelected && 'invisible')} />
          </div>
        )
      })}
    </div>
  )
}
