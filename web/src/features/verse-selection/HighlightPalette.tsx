import { Check, Lock, Palette, Trash2 } from 'lucide-react'
import { useRef } from 'react'

import { ContextMenu, ContextMenuContent, ContextMenuItem, ContextMenuTrigger } from '@/components/ui/context-menu'
import { useMessages } from '@/i18n/I18nProvider'
import { customSwatch, isHighlightPreset, presetSwatch } from '@/lib/highlightColors'
import { cn } from '@/lib/utils'
import type { CustomHighlightColor, HighlightPreset, VerseSelectionEvents, VerseSelectionState } from './model'

const swatchClass =
  'relative flex size-9 shrink-0 items-center justify-center rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50'

// Why: the sweep of the other UIs' custom color button, and its greyed version while it needs Pro.
const rainbow = 'conic-gradient(#FF6B6B, #FFD166, #6BCB77, #4D96FF, #B388F5, #EC6FA8, #FF6B6B)'
const lockedRainbow = 'conic-gradient(#8F7F7F, #A09479, #7F9B83, #7B8AA8, #8F83A3, #A4849A, #8F7F7F)'

function PresetSwatch({
  preset,
  isActive,
  events,
}: {
  preset: HighlightPreset
  isActive: boolean
  events: VerseSelectionEvents
}) {
  const strings = useMessages().verseSelection
  if (!isHighlightPreset(preset.key)) return null
  const name = strings.colors[preset.key]
  return (
    <button
      type="button"
      aria-label={preset.isLocked ? `${name}, ${strings.proOnly}` : name}
      aria-pressed={isActive}
      className={swatchClass}
      onClick={() => {
        if (preset.isLocked) events.handleLockedColorClick()
        else events.handleColorClick(preset.key)
      }}
    >
      <span
        aria-hidden
        className={cn('absolute inset-0 rounded-full', preset.isLocked && 'opacity-40')}
        style={{ backgroundColor: presetSwatch(preset.key) }}
      />
      {preset.isLocked ? (
        <Lock aria-hidden className="relative size-4 text-black/60" />
      ) : (
        isActive && <Check aria-hidden strokeWidth={3} className="relative size-4 text-black/75" />
      )}
    </button>
  )
}

/*
 * Why: a click applies the color; its context menu (a right click, a long press on touch, or the keyboard's menu key)
 * or the Delete key asks to take it out of the palette, as the other UIs' long press does. Non-modal, since its option
 * opens the removal dialog while the menu still closes (see useReportedMenu).
 */
function CustomSwatch({
  color,
  number,
  isActive,
  events,
}: {
  color: CustomHighlightColor
  /** Its place among the custom colors, from 1, which tells the swatches apart to a screen reader. */
  number: number
  isActive: boolean
  events: VerseSelectionEvents
}) {
  const strings = useMessages().verseSelection
  // Why: a long press on touch opens the menu and can still end in a click, which mustn't apply the color too.
  const isMenuOpen = useRef(false)
  const remove = () => {
    events.handleCustomColorRemoveClick(color.key)
  }
  return (
    <ContextMenu
      modal={false}
      onOpenChange={(open) => {
        isMenuOpen.current = open
      }}
    >
      <ContextMenuTrigger asChild>
        <button
          type="button"
          aria-label={strings.customColorNumber(number)}
          aria-pressed={isActive}
          aria-keyshortcuts="Delete"
          className={swatchClass}
          style={{ backgroundColor: customSwatch(color.hue ?? 0, color.lightness ?? 0) }}
          onClick={() => {
            if (!isMenuOpen.current) events.handleColorClick(color.key)
          }}
          onKeyDown={(event) => {
            if (event.key === 'Delete' || event.key === 'Backspace') {
              event.preventDefault()
              remove()
            }
          }}
        >
          {isActive && <Check aria-hidden strokeWidth={3} className="size-4 text-black/75" />}
        </button>
      </ContextMenuTrigger>
      <ContextMenuContent>
        <ContextMenuItem variant="destructive" onSelect={remove}>
          <Trash2 aria-hidden />
          {strings.removeCustomColor}
        </ContextMenuItem>
      </ContextMenuContent>
    </ContextMenu>
  )
}

function CustomColorButton({ isLocked, events }: { isLocked: boolean; events: VerseSelectionEvents }) {
  const strings = useMessages().verseSelection
  return (
    <button
      type="button"
      aria-label={isLocked ? `${strings.addCustomColor}, ${strings.proOnly}` : strings.addCustomColor}
      className={swatchClass}
      onClick={() => {
        events.handleCustomColorPickerOpen()
      }}
    >
      <span
        aria-hidden
        className={cn('absolute inset-0 rounded-full border-[1.5px] border-white/35', isLocked && 'opacity-75')}
        style={{ background: isLocked ? lockedRainbow : rainbow }}
      />
      <Palette aria-hidden className="relative size-4 text-white" />
      {isLocked && (
        <span
          aria-hidden
          className="absolute -right-0.5 -bottom-0.5 flex size-4 items-center justify-center rounded-full bg-background"
        >
          <Lock className="size-2.5 text-primary" />
        </span>
      )}
    </button>
  )
}

/**
 * The highlight colors: the presets (the last ones locked for a free user), the user's custom colors and the button
 * that opens the custom color picker. The color already on the selection is pressed, and a click on it removes it.
 */
export function HighlightPalette({ state, events }: { state: VerseSelectionState; events: VerseSelectionEvents }) {
  const strings = useMessages().verseSelection
  return (
    <div role="group" aria-label={strings.palette} className="flex flex-wrap gap-2.5 rounded-2xl bg-muted px-4 py-2.5">
      {state.presets.map((preset) => (
        <PresetSwatch
          key={preset.key}
          preset={preset}
          isActive={state.activeColorKey === preset.key}
          events={events}
        />
      ))}
      {state.customColors.map((color, index) => (
        <CustomSwatch
          key={color.key}
          color={color}
          number={index + 1}
          isActive={state.activeColorKey === color.key}
          events={events}
        />
      ))}
      <CustomColorButton isLocked={!state.isProUser} events={events} />
    </div>
  )
}
