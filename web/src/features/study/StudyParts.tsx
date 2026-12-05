import { ChevronDown, Sparkles } from 'lucide-react'
import { useLayoutEffect, useRef, useState, type ReactNode } from 'react'

import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { StudyTopic } from './model'

/** A study section's small label, in the muted color so the study's links and marks stay its only accents. */
export function StudySectionLabel({ children }: { children: ReactNode }) {
  return <h2 className="mt-6 mb-2 text-xs font-bold tracking-wide text-muted-foreground first:mt-0">{children}</h2>
}

/** That the study was written by AI and doesn't replace reading the text, at the end of every study. */
export function AiDisclaimer() {
  const { study: strings } = useMessages()
  return (
    <p className="mt-6 flex gap-2.5 rounded-xl bg-muted px-3.5 py-3 text-[13px] leading-5 text-muted-foreground">
      <Sparkles aria-hidden className="size-4 shrink-0" />
      {strings.disclaimer}
    </p>
  )
}

/**
 * A long text cut to three lines with a show more toggle, as the other UIs' ExpandableText. The toggle shows only when
 * the text is longer than that, measured again whenever the text or its width changes.
 */
export function ExpandableText({ text, className }: { text: string; className?: string }) {
  const { study: strings } = useMessages()
  const textRef = useRef<HTMLParagraphElement>(null)
  const [isExpanded, setIsExpanded] = useState(false)
  const [hasOverflow, setHasOverflow] = useState(false)

  useLayoutEffect(() => {
    const element = textRef.current
    if (!element) return
    const measure = () => {
      if (!element.classList.contains('line-clamp-3')) return
      setHasOverflow(element.scrollHeight > element.clientHeight + 1)
    }
    measure()
    if (typeof ResizeObserver === 'undefined') return
    const observer = new ResizeObserver(measure)
    observer.observe(element)
    return () => {
      observer.disconnect()
    }
  }, [text])

  return (
    <div className={className}>
      <p ref={textRef} className={cn('whitespace-pre-line', !isExpanded && 'line-clamp-3')}>
        {text}
      </p>
      {(hasOverflow || isExpanded) && (
        <button
          type="button"
          aria-expanded={isExpanded}
          className="mt-1 rounded-sm text-[13px] font-semibold text-primary outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
          onClick={() => {
            setIsExpanded(!isExpanded)
          }}
        >
          {isExpanded ? strings.showLess : strings.showMore}
        </button>
      )}
    </div>
  )
}

/** A topic that opens to its body on a click, as the other UIs' expandable study cards. */
export function StudyTopicCard({ topic, defaultOpen = false }: { topic: StudyTopic; defaultOpen?: boolean }) {
  return (
    <Collapsible defaultOpen={defaultOpen} className="group rounded-xl border bg-card">
      <CollapsibleTrigger className="flex w-full items-center gap-2.5 rounded-xl px-4 py-3.5 text-left text-[15px] leading-6 font-semibold outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50">
        <span className="min-w-0 flex-1">{topic.title}</span>
        <ChevronDown aria-hidden className="size-4 shrink-0 text-muted-foreground transition-transform group-data-[state=open]:rotate-180" />
      </CollapsibleTrigger>
      <CollapsibleContent className="px-4 pb-4 text-[15px] leading-6 whitespace-pre-line text-muted-foreground">
        {topic.body}
      </CollapsibleContent>
    </Collapsible>
  )
}
