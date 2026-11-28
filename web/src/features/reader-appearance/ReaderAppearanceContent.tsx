import { ChevronDown, NotebookPen, Rows3, Type } from 'lucide-react'
import { useEffect, useId, type ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { Switch } from '@/components/ui/switch'
import { loadReaderFont, readerFontFamily } from '@/features/read/readerFonts'
import { useMessages } from '@/i18n/I18nProvider'
import type { ReaderAppearanceMessages } from '@/i18n/messages'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { FontSizeSlider } from './FontSizeSlider'
import type { ReaderAppearance, ReaderAppearanceEvents } from './model'

function fontLabel(font: string, strings: ReaderAppearanceMessages): string {
  return Object.hasOwn(strings.fonts, font) ? strings.fonts[font as keyof ReaderAppearanceMessages['fonts']] : font
}

/*
 * Why: the font list opens and closes through the ViewModel, which tracks it, so the collapsible follows its state.
 * Each tile previews its font, loaded from the shared resources once the list first opens.
 */
function FontCard({ appearance, events }: { appearance: ReaderAppearance; events: ReaderAppearanceEvents }) {
  const { readerAppearance: strings } = useMessages()
  const isExpanded = appearance.isFontMenuExpanded
  const fonts = appearance.fonts
  useEffect(() => {
    if (isExpanded) fonts.forEach(loadReaderFont)
  }, [isExpanded, fonts])
  useEffect(() => {
    loadReaderFont(appearance.font)
  }, [appearance.font])
  return (
    <Collapsible
      open={isExpanded}
      onOpenChange={(open) => {
        events.handleFontMenuToggle(open)
      }}
      className="rounded-2xl bg-muted/60"
    >
      <CollapsibleTrigger className="flex w-full items-center gap-3 rounded-2xl px-4 py-3 text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50">
        <Type aria-hidden className="size-5 text-muted-foreground" />
        <span className="flex-1 text-sm font-medium">{strings.font}</span>
        <span className="text-sm text-primary" style={{ fontFamily: readerFontFamily(appearance.font) }}>
          {fontLabel(appearance.font, strings)}
        </span>
        <ChevronDown aria-hidden className={cn('size-5 transition-transform', isExpanded && 'rotate-180')} />
      </CollapsibleTrigger>
      <CollapsibleContent>
        <RadioGroup
          aria-label={strings.font}
          value={appearance.font}
          onValueChange={(font) => {
            if (font !== appearance.font) events.handleFontClick(font)
          }}
          className="grid grid-cols-3 gap-2 px-3 pb-3"
        >
          {fonts.map((font) => {
            const isSelected = font === appearance.font
            return (
              <label
                key={font}
                className={cn(
                  'relative flex h-16 cursor-pointer flex-col items-center justify-center rounded-xl has-focus-visible:ring-[3px] has-focus-visible:ring-ring/50',
                  isSelected ? 'bg-primary/15 text-primary' : 'bg-background',
                )}
              >
                <RadioGroupItem value={font} className="sr-only" />
                <span aria-hidden className="text-lg" style={{ fontFamily: readerFontFamily(font) }}>
                  {strings.fontPreview}
                </span>
                <span className="text-xs">{fontLabel(font, strings)}</span>
              </label>
            )
          })}
        </RadioGroup>
      </CollapsibleContent>
    </Collapsible>
  )
}

function SwitchCard({
  icon,
  title,
  description,
  checked,
  onCheckedChange,
}: {
  icon: ReactNode
  title: string
  description: string
  checked: boolean
  onCheckedChange: (checked: boolean) => void
}) {
  const switchId = useId()
  const descriptionId = useId()
  return (
    <div className="flex items-center gap-3 rounded-2xl bg-muted/60 px-4 py-3 [&>svg]:size-5 [&>svg]:shrink-0 [&>svg]:text-muted-foreground">
      {icon}
      <div className="flex flex-1 flex-col gap-0.5">
        <label htmlFor={switchId} className="text-sm font-medium">
          {title}
        </label>
        <p id={descriptionId} className="text-xs text-muted-foreground">
          {description}
        </p>
      </div>
      <Switch id={switchId} aria-describedby={descriptionId} checked={checked} onCheckedChange={onCheckedChange} />
    </div>
  )
}

function AppearanceSettings({ appearance, events }: { appearance: ReaderAppearance; events: ReaderAppearanceEvents }) {
  const { readerAppearance: strings } = useMessages()
  return (
    <div className="flex flex-col gap-2">
      <FontSizeSlider appearance={appearance} events={events} />
      <FontCard appearance={appearance} events={events} />
      <SwitchCard
        icon={<NotebookPen aria-hidden />}
        title={strings.noteIcon}
        description={strings.noteIconDescription}
        checked={appearance.isNoteIconEnabled}
        onCheckedChange={(checked) => {
          events.handleNoteIconChange(checked)
        }}
      />
      <SwitchCard
        icon={<Rows3 aria-hidden />}
        title={strings.verticalReading}
        description={strings.verticalReadingDescription}
        checked={appearance.isVerticalReadingEnabled}
        onCheckedChange={(checked) => {
          events.handleVerticalReadingChange(checked)
        }}
      />
    </div>
  )
}

/**
 * The reader's appearance sheet: the text size, the font, the note icons and vertical reading, which the reader below
 * follows as they change. The web reader is one column, so the reading ruler and the focused verse aren't offered.
 */
export function ReaderAppearanceContent({
  appearance,
  events,
}: {
  appearance: ReaderAppearance | null
  events: ReaderAppearanceEvents
}) {
  const { readerAppearance: strings, preferences } = useMessages()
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
      {appearance ? <AppearanceSettings appearance={appearance} events={events} /> : <LoadingState />}
    </SheetDialog>
  )
}
