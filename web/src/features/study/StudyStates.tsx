import { Check, CloudOff, LoaderCircle, Lock, LockOpen, RefreshCw, Sparkles, type LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { StudyHints } from '@/i18n/messages'
import { cn } from '@/lib/utils'
import { heroBadgeText, heroButtonLabel, heroSubtitle, isAccentBadge } from './format'
import type { StudyHero } from './model'

function StudyIcon({ icon: Icon, className }: { icon: LucideIcon; className?: string }) {
  return (
    <div className="flex size-18 items-center justify-center rounded-3xl bg-primary/12 text-primary">
      <Icon aria-hidden className={cn('size-9', className)} />
    </div>
  )
}

/** The centered column the hero, the generation and the error share, as the other UIs' study states. */
function StudyState({ icon, children }: { icon: ReactNode; children: ReactNode }) {
  return (
    <section className="mx-auto flex max-w-sm flex-col items-center gap-3 px-6 py-10 text-center">
      {icon}
      {children}
    </section>
  )
}

function HeroBadge({ hero }: { hero: StudyHero }) {
  const { study: strings, loading } = useMessages()
  if (hero.badge === 'loading') {
    return <span role="status" aria-label={loading} className="h-5 w-11 animate-pulse rounded-md bg-muted" />
  }
  const text = heroBadgeText(hero, strings)
  if (text === null) return null
  return (
    <span
      className={cn(
        'rounded-md px-2 py-0.5 text-xs font-bold',
        isAccentBadge(hero) ? 'bg-primary text-primary-foreground' : 'bg-primary/12 text-primary',
      )}
    >
      {text}
    </span>
  )
}

/**
 * The study before it is generated: its title with the free quota or Pro badge, what generating costs (or that the free
 * analyses ran out, with a lock), and the button that generates, opens, unlocks or subscribes.
 */
export function StudyHeroState({
  hero,
  title,
  hints,
  onClick,
}: {
  hero: StudyHero
  title: string
  hints: StudyHints
  onClick: () => void
}) {
  const { study: strings } = useMessages()
  return (
    <StudyState icon={<StudyIcon icon={hero.isLocked ? Lock : Sparkles} />}>
      <div className="mt-2 flex items-center gap-2">
        <h2 className="text-xl font-semibold">{title}</h2>
        <HeroBadge hero={hero} />
      </div>
      <p className="text-sm text-muted-foreground">{heroSubtitle(hero, hints, strings)}</p>
      <Button size="lg" className="mt-3 rounded-2xl" disabled={hero.isStarting} aria-busy={hero.isStarting} onClick={onClick}>
        {hero.isStarting ? (
          <LoaderCircle aria-hidden className="animate-spin" />
        ) : hero.isLocked ? (
          <LockOpen aria-hidden />
        ) : (
          <Sparkles aria-hidden />
        )}
        {heroButtonLabel(hero, strings)}
      </Button>
    </StudyState>
  )
}

function PhaseIndicator({ isDone, isActive }: { isDone: boolean; isActive: boolean }) {
  return (
    <span
      className={cn(
        'flex size-6 shrink-0 items-center justify-center rounded-full border-2',
        isDone ? 'border-primary bg-primary text-primary-foreground' : isActive ? 'border-primary' : 'border-border',
      )}
    >
      {isDone && <Check aria-hidden className="size-4" />}
      {isActive && <LoaderCircle aria-hidden className="size-3.5 animate-spin text-primary" />}
    </span>
  )
}

/** The study while the AI writes it: what it reads and each phase, done, in progress or still to come. */
export function StudyGeneratingState({
  subtitle,
  phases,
  currentPhaseIndex,
}: {
  subtitle: string
  phases: readonly string[]
  currentPhaseIndex: number
}) {
  const { study: strings } = useMessages()
  return (
    <StudyState icon={<StudyIcon icon={Sparkles} className="motion-safe:animate-pulse" />}>
      <h2 className="mt-2 text-xl font-semibold">{strings.generatingTitle}</h2>
      <p className="text-sm text-muted-foreground">{subtitle}</p>
      <div className="mt-2 h-1 w-56 overflow-hidden rounded-full bg-primary/12">
        <div className="h-full w-1/3 rounded-full bg-primary motion-safe:animate-pulse" />
      </div>
      <ol className="mt-4 flex w-full flex-col gap-1 text-left">
        {phases.map((phase, index) => {
          const isDone = index < currentPhaseIndex
          const isActive = index === currentPhaseIndex
          return (
            <li
              key={phase}
              aria-current={isActive ? 'step' : undefined}
              className={cn(
                'flex items-center gap-3 py-2 text-sm',
                isActive ? 'font-semibold' : 'font-medium',
                !isDone && !isActive && 'text-muted-foreground',
              )}
            >
              <PhaseIndicator isDone={isDone} isActive={isActive} />
              {phase}
            </li>
          )
        })}
      </ol>
    </StudyState>
  )
}

/** A generation that failed, offline or for another reason, with a retry. */
export function StudyErrorState({ isOffline, onRetry }: { isOffline: boolean; onRetry: () => void }) {
  const { study: strings } = useMessages()
  return (
    <StudyState icon={<StudyIcon icon={CloudOff} />}>
      <h2 className="mt-2 text-xl font-semibold">{strings.errorTitle}</h2>
      <p className="text-sm text-muted-foreground">{isOffline ? strings.errorOffline : strings.errorGeneric}</p>
      <Button size="lg" className="mt-3 rounded-2xl" onClick={onRetry}>
        <RefreshCw aria-hidden />
        {strings.retry}
      </Button>
    </StudyState>
  )
}
