import { Check, X } from 'lucide-react'

/** One line of what an action removes or keeps. */
export interface Consequence {
  text: string
  isKept: boolean
}

/** What a deletion removes and keeps, as the other UIs' DialogConsequenceRow list: a cross or a check per line. */
export function ConsequenceList({ items }: { items: readonly Consequence[] }) {
  return (
    <ul className="flex flex-col gap-2.5 text-sm">
      {items.map((item) => (
        <li key={item.text} className="flex items-start gap-2.5">
          {item.isKept ? (
            <Check aria-hidden className="mt-0.5 size-4 shrink-0 text-primary" />
          ) : (
            <X aria-hidden className="mt-0.5 size-4 shrink-0 text-muted-foreground" />
          )}
          <span>{item.text}</span>
        </li>
      ))}
    </ul>
  )
}
