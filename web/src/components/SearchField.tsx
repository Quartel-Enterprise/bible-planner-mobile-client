import { Search, X } from 'lucide-react'
import { useRef, useState } from 'react'

import { Input } from '@/components/ui/input'

interface Props {
  initialQuery: string
  label: string
  placeholder: string
  clearLabel: string
  onQueryChange: (query: string) => void
  onClear: () => void
}

/*
 * Why: the field keeps what was typed itself, since the ViewModel's query comes back a moment later and a controlled
 * input fed from it would move the caret. Escape clears it, like the field's clear button.
 */
export function SearchField({ initialQuery, label, placeholder, clearLabel, onQueryChange, onClear }: Props) {
  const [query, setQuery] = useState(initialQuery)
  const inputRef = useRef<HTMLInputElement>(null)
  const clear = () => {
    setQuery('')
    onClear()
  }
  return (
    <div role="search" className="relative min-w-0 flex-1">
      <Search aria-hidden className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" />
      <Input
        ref={inputRef}
        type="search"
        aria-label={label}
        placeholder={placeholder}
        value={query}
        onChange={(event) => {
          setQuery(event.target.value)
          onQueryChange(event.target.value)
        }}
        onKeyDown={(event) => {
          if (event.key === 'Escape' && query) {
            event.preventDefault()
            clear()
          }
        }}
        className="bg-background pr-9 pl-9 [&::-webkit-search-cancel-button]:hidden"
      />
      {query && (
        <button
          type="button"
          aria-label={clearLabel}
          onClick={() => {
            clear()
            inputRef.current?.focus()
          }}
          className="absolute top-1/2 right-1 inline-flex size-7 -translate-y-1/2 items-center justify-center rounded-full text-muted-foreground outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
        >
          <X aria-hidden className="size-4" />
        </button>
      )}
    </div>
  )
}
