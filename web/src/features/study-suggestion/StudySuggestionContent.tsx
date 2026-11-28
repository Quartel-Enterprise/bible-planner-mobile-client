import { BookOpen } from 'lucide-react'
import { useId, useRef, type ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { Switch } from '@/components/ui/switch'
import { SyncToggle } from '@/features/preferences/SyncToggle'
import { useMessages } from '@/i18n/I18nProvider'
import type { StudySuggestionMessages } from '@/i18n/messages'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import type { StudySuggestionEvents, StudySuggestionSettings, StudySuggestionState } from './model'

/** A switch row: its title labels the switch and its description describes it. */
function SwitchRow({
  title,
  description,
  checked,
  onCheckedChange,
}: {
  title: string
  description: string
  checked: boolean
  onCheckedChange: (checked: boolean) => void
}) {
  const switchId = useId()
  const descriptionId = useId()
  return (
    <div className="flex items-center justify-between gap-4">
      <div className="flex flex-col gap-0.5">
        <label htmlFor={switchId} className="font-medium">
          {title}
        </label>
        <p id={descriptionId} className="text-sm text-muted-foreground">
          {description}
        </p>
      </div>
      <Switch id={switchId} aria-describedby={descriptionId} checked={checked} onCheckedChange={onCheckedChange} />
    </div>
  )
}

function modeStrings(mode: string, strings: StudySuggestionMessages): { title: string; description: string } {
  return Object.hasOwn(strings.modes, mode)
    ? strings.modes[mode as keyof StudySuggestionMessages['modes']]
    : { title: mode, description: '' }
}

/** A sketch of the screen with the suggestion over it: a window in the middle, or a strip at the bottom. */
function ModePreview({ mode }: { mode: string }) {
  return (
    <span aria-hidden className="relative flex h-12 w-9 shrink-0 overflow-hidden rounded-md border bg-muted">
      {mode === 'banner' ? (
        <span className="absolute inset-x-0.5 bottom-0.5 h-2 rounded-sm bg-primary" />
      ) : (
        <span className="absolute inset-x-1 top-1/2 h-5 -translate-y-1/2 rounded-sm bg-primary" />
      )}
    </span>
  )
}

const arrowKeys: ReadonlySet<string> = new Set(['ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight'])

/*
 * Why: with the suggestion off the modes stay tappable but dimmed, so a tap can explain why they can't be chosen; every
 * activation goes to the presenter, which decides between choosing the mode and that explanation. Radix clicks the radio
 * an arrow key moves the focus to, so a focus move is told apart (the arrow is still down) and only follows the focus
 * while the modes can be chosen, as a radio group does, instead of explaining on every arrow press.
 */
function ModesSection({
  settings,
  modes,
  events,
}: {
  settings: StudySuggestionSettings
  modes: readonly string[]
  events: StudySuggestionEvents
}) {
  const { studySuggestion: strings } = useMessages()
  const headingId = useId()
  const isArrowDown = useRef(false)
  return (
    <section className={cn('flex flex-col gap-2.5', !settings.isEnabled && 'opacity-45')}>
      <h3 id={headingId} className="text-xs font-semibold tracking-wide text-muted-foreground">
        {strings.howItAppears}
      </h3>
      <RadioGroup
        aria-labelledby={headingId}
        value={settings.mode}
        onKeyDown={(event) => {
          if (arrowKeys.has(event.key)) isArrowDown.current = true
        }}
        onKeyUp={() => {
          isArrowDown.current = false
        }}
        className="gap-2.5"
      >
        {modes.map((mode) => {
          const { title, description } = modeStrings(mode, strings)
          const isSelected = mode === settings.mode
          return (
            <label
              key={mode}
              className={cn(
                'flex cursor-pointer items-center gap-3.5 rounded-xl border-[1.5px] px-3.5 py-3',
                isSelected ? 'border-primary bg-primary/10' : 'border-border',
              )}
            >
              <ModePreview mode={mode} />
              <span className="flex flex-1 flex-col gap-0.5">
                <span className="text-sm font-semibold">{title}</span>
                <span className="text-sm text-muted-foreground">{description}</span>
              </span>
              <RadioGroupItem
                value={mode}
                onClick={() => {
                  if (isArrowDown.current && !settings.isEnabled) return
                  events.handleModeClick(mode)
                }}
              />
            </label>
          )
        })}
      </RadioGroup>
    </section>
  )
}

function SettingsBody({ state, events }: { state: StudySuggestionState; events: StudySuggestionEvents }) {
  const { studySuggestion: strings } = useMessages()
  const settings = state.settings
  if (!settings) return <LoadingState />
  return (
    <>
      <SwitchRow
        title={strings.toggleTitle}
        description={settings.isEnabled ? strings.toggleSubtitleOn : strings.toggleSubtitleOff}
        checked={settings.isEnabled}
        onCheckedChange={(checked) => {
          events.handleToggle(checked)
        }}
      />
      <ModesSection settings={settings} modes={state.modes} events={events} />
    </>
  )
}

/**
 * The study suggestion sheet: whether the day's study is suggested when its last chapter is read, how it appears, and
 * whether the setting syncs to the account. It stays open until the ViewModel pops it. children go inside the dialog
 * (its snackbar), since a modal dialog hides the rest of the page from screen readers.
 */
export function StudySuggestionContent({
  state,
  events,
  children,
}: {
  state: StudySuggestionState | null
  events: StudySuggestionEvents
  children?: ReactNode
}) {
  const { studySuggestion: strings, preferences } = useMessages()
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.title}
      doneLabel={preferences.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      <p className="flex items-center gap-2 rounded-[10px] bg-primary/10 px-3 py-2 text-sm">
        <BookOpen aria-hidden className="size-4.5 shrink-0 text-primary" />
        {strings.scopeNote}
      </p>
      <p className="text-sm text-muted-foreground">{strings.description}</p>
      {state ? <SettingsBody state={state} events={events} /> : <LoadingState />}
      {state && (
        <div className="border-t pt-4">
          <SyncToggle
            isOn={state.isSyncEnabled}
            isLoggedIn={state.isLoggedIn}
            description={strings.syncDescription}
            events={events}
          />
        </div>
      )}
      {children}
    </SheetDialog>
  )
}
