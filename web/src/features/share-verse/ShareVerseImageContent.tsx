import { Download, Eye, EyeOff, Flame, Lock, Share2, type LucideIcon } from 'lucide-react'
import { useEffect, useId, useMemo, useState, type CSSProperties, type ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { RootSnackbarHost, useRootSnackbar } from '@/components/RootSnackbar'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { loadReaderFont, readerFontFamily } from '@/features/read/readerFonts'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import type { ShareVerseImageEvents, ShareVerseState } from './model'
import { ShareCardCanvas } from './ShareCardCanvas'
import { cardContent, customSwatchColor, type CardContent } from './shareCard'
import { shareImage } from './sharing'
import { useCardPng } from './useCardPng'
import { imageShareMessage } from './useShareVerseActions'

// The hue track of the other UIs' HueLightnessPicker.
const hueTrack = 'linear-gradient(to right, #FF5555, #FFFF55, #55FF55, #55FFFF, #5555FF, #FF55FF, #FF5555)'
const customSwatchTrack = 'conic-gradient(#FF5555, #FFFF55, #55FF55, #55FFFF, #5555FF, #FF55FF, #FF5555)'

function label(labels: Record<string, string>, key: string): string {
  return Object.hasOwn(labels, key) ? (labels[key] ?? key) : key
}

function SectionLabel({ id, children }: { id?: string; children: ReactNode }) {
  return (
    <p id={id} className="text-xs font-medium tracking-wide text-muted-foreground uppercase">
      {children}
    </p>
  )
}

function ToggleChip({ icon: Icon, label, onClick }: { icon: LucideIcon; label: string; onClick: () => void }) {
  return (
    <Button variant="outline" size="sm" className="rounded-lg" onClick={onClick}>
      <Icon aria-hidden />
      {label}
    </Button>
  )
}

/** The streak (once there is one) and the mark, which only Pro can take off: free users get the paywall teaser. */
function CardToggles({ state, events }: { state: ShareVerseState; events: ShareVerseImageEvents }) {
  const { shareVerse: strings } = useMessages()
  const watermarkIcon = !state.isProUser ? Lock : state.isWatermarkShown ? EyeOff : Eye
  return (
    <div className="flex flex-wrap justify-center gap-2 sm:justify-start">
      {state.streakDays > 0 && (
        <ToggleChip
          icon={Flame}
          label={state.isStreakShown ? strings.removeStreak : strings.addStreak}
          onClick={() => {
            events.handleStreakToggleClick()
          }}
        />
      )}
      <ToggleChip
        icon={watermarkIcon}
        label={state.isWatermarkShown ? strings.removeWatermark : strings.showWatermark}
        onClick={() => {
          events.handleWatermarkToggleClick()
        }}
      />
    </div>
  )
}

function TypographySection({ state, events }: { state: ShareVerseState; events: ShareVerseImageEvents }) {
  const { shareVerse: strings } = useMessages()
  const labelId = useId()
  // Why: each button previews its font, which the page only has once it is loaded, as the reader appearance's picker.
  useEffect(() => {
    state.fonts.forEach(loadReaderFont)
  }, [state.fonts])
  return (
    <div className="flex flex-col gap-2">
      <SectionLabel id={labelId}>{strings.typography}</SectionLabel>
      <div role="group" aria-labelledby={labelId} className="flex flex-wrap gap-2">
        {state.fonts.map((font) => {
          const isSelected = font === state.font
          return (
            <button
              key={font}
              type="button"
              aria-label={label(strings.fonts, font)}
              aria-pressed={isSelected}
              onClick={() => {
                events.handleFontClick(font)
              }}
              className={cn(
                'flex size-11 items-center justify-center rounded-lg border text-base outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
                // Why: the chosen font is told by the neutral surface and a stronger border, so Share stays the accent.
                isSelected ? 'border-foreground bg-muted' : 'border-border hover:bg-muted/50',
              )}
              style={{ fontFamily: readerFontFamily(font) }}
            >
              <span aria-hidden>Aa</span>
            </button>
          )
        })}
      </div>
    </div>
  )
}

function Swatch({
  label,
  isSelected,
  isLocked = false,
  style,
  onClick,
}: {
  label: string
  isSelected: boolean
  isLocked?: boolean
  style: CSSProperties
  onClick: () => void
}) {
  return (
    <button
      type="button"
      aria-label={label}
      aria-pressed={isSelected}
      onClick={onClick}
      className={cn(
        'relative flex size-8 items-center justify-center overflow-hidden rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
        // Why: neutral, as the chosen font, so the selection doesn't compete with Share.
        isSelected && 'ring-2 ring-foreground ring-offset-2 ring-offset-background',
      )}
      style={style}
    >
      {isLocked && (
        <span className="absolute inset-0 flex items-center justify-center bg-black/45">
          <Lock aria-hidden className="size-3.5 text-white" />
        </span>
      )}
    </button>
  )
}

function Slider({
  label,
  value,
  min,
  max,
  track,
  onChange,
}: {
  label: string
  value: number
  min: number
  max: number
  track: string
  onChange: (value: number) => void
}) {
  return (
    <input
      type="range"
      aria-label={label}
      min={min}
      max={max}
      step={1}
      value={value}
      onChange={(event) => {
        onChange(Number(event.target.value))
      }}
      className="h-3 w-full cursor-pointer appearance-none rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50 [&::-moz-range-thumb]:size-5 [&::-moz-range-thumb]:rounded-full [&::-moz-range-thumb]:border-0 [&::-moz-range-thumb]:bg-white [&::-moz-range-thumb]:shadow [&::-webkit-slider-thumb]:size-5 [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:rounded-full [&::-webkit-slider-thumb]:bg-white [&::-webkit-slider-thumb]:shadow"
      style={{ background: track }}
    />
  )
}

/*
 * Why: the sliders keep what the user drags and send each step to the ViewModel, whose state arrives a moment later, so
 * they never snap back to its last echo while dragging. The panel mounts as the picker opens, from the state's color.
 */
function CustomColorPanel({ state, events }: { state: ShareVerseState; events: ShareVerseImageEvents }) {
  const { shareVerse: strings } = useMessages()
  const [hue, setHue] = useState(state.customHue)
  const [lightness, setLightness] = useState(state.customLightness)
  const saturation = state.customSaturation
  return (
    <div className="flex items-center gap-3.5 rounded-2xl bg-muted/60 px-4 py-3.5">
      <span
        aria-hidden
        className="size-8 shrink-0 rounded-full"
        style={{ backgroundColor: customSwatchColor(hue, lightness, saturation) }}
      />
      <div className="flex min-w-0 flex-1 flex-col gap-3">
        <Slider
          label={strings.hue}
          value={hue}
          min={0}
          max={360}
          track={hueTrack}
          onChange={(next) => {
            setHue(next)
            events.handleCustomColorChange(next, lightness)
          }}
        />
        <Slider
          label={strings.lightness}
          value={lightness}
          min={state.minCustomLightness}
          max={state.maxCustomLightness}
          track={`linear-gradient(to right, ${customSwatchColor(hue, state.minCustomLightness, saturation)}, ${customSwatchColor(hue, state.maxCustomLightness, saturation)})`}
          onChange={(next) => {
            setLightness(next)
            events.handleCustomColorChange(hue, next)
          }}
        />
      </div>
    </div>
  )
}

/*
 * Why: the presets and the custom color, which only Pro can pick (free users get the paywall teaser through the
 * ViewModel). The photo background is left out: the ViewModel decodes the picked photo into a Compose ImageBitmap, which
 * the web library can't draw without Skia, so it would always fail to open.
 */
function BackgroundSection({ state, events }: { state: ShareVerseState; events: ShareVerseImageEvents }) {
  const { shareVerse: strings } = useMessages()
  const labelId = useId()
  const isCustomLocked = !state.isProUser
  return (
    <div className="flex flex-col gap-2">
      <SectionLabel id={labelId}>{strings.background}</SectionLabel>
      <div role="group" aria-labelledby={labelId} className="flex flex-wrap gap-2 p-1">
        {state.backgrounds.map((background) => (
          <Swatch
            key={background.name}
            label={label(strings.backgrounds, background.name)}
            isSelected={state.background === background.name}
            style={{ backgroundImage: `linear-gradient(135deg, ${background.startColor}, ${background.endColor})` }}
            onClick={() => {
              events.handleBackgroundClick(background.name)
            }}
          />
        ))}
        <Swatch
          label={isCustomLocked ? `${strings.customColor}, ${strings.proOnly}` : strings.customColor}
          isSelected={state.background === 'custom'}
          isLocked={isCustomLocked}
          style={{ backgroundImage: customSwatchTrack }}
          onClick={() => {
            events.handleCustomColorClick()
          }}
        />
      </div>
      {state.isColorPickerOpen && <CustomColorPanel state={state} events={events} />}
    </div>
  )
}

/*
 * Why: the card's PNG is drawn ahead (useCardPng), so Share opens the browser's share sheet from the click itself, as
 * Safari requires, and then hands the PNG to the ViewModel, which tracks the share. Save hands it over the same way, and
 * the ViewModel answers with the download. A click that comes before the PNG is drawn waits for it, and one whose card
 * can't be drawn says so.
 */
function ShareActions({
  content,
  state,
  events,
}: {
  content: CardContent
  state: ShareVerseState
  events: ShareVerseImageEvents
}) {
  const { shareVerse: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const card = useCardPng(state.isReady ? content : null)
  const [isWaiting, setIsWaiting] = useState(false)
  const withPng = (handle: (imageBytes: Int8Array) => void) => {
    const imageBytes = card.ready()
    if (imageBytes !== null) {
      handle(imageBytes)
      return
    }
    setIsWaiting(true)
    card
      .next()
      .then(handle, () => {
        showMessage(strings.imageRenderFailed)
      })
      .finally(() => {
        setIsWaiting(false)
      })
  }
  const isEnabled = state.isReady && !isWaiting
  return (
    <div className="flex items-center gap-2">
      <Button
        className="flex-1"
        disabled={!isEnabled}
        onClick={() => {
          withPng((imageBytes) => {
            const outcome = shareImage(imageBytes, state.shareText, state.imageFileName)
            events.handleShareImageReady(imageBytes)
            void outcome.then((result) => {
              const message = imageShareMessage(result, strings)
              if (message !== null) showMessage(message)
            })
          })
        }}
      >
        <Share2 aria-hidden />
        {strings.share}
      </Button>
      <Button
        variant="outline"
        size="icon"
        aria-label={strings.download}
        disabled={!isEnabled}
        onClick={() => {
          withPng((imageBytes) => {
            events.handleDownloadImageReady(imageBytes)
          })
        }}
      >
        <Download aria-hidden />
      </Button>
    </div>
  )
}

function Composer({ state, events }: { state: ShareVerseState; events: ShareVerseImageEvents }) {
  const { shareVerse: strings } = useMessages()
  const content = useMemo(() => cardContent(state, strings), [state, strings])
  return (
    <div className="flex flex-col items-center gap-6 sm:flex-row sm:items-start">
      <ShareCardCanvas content={content} label={`${state.quote} — ${state.reference} · ${state.versionAbbreviation}`} />
      <div className="flex w-full min-w-0 flex-1 flex-col gap-5">
        <div className="hidden sm:block">
          <p className="text-sm font-medium">{state.reference}</p>
          <p className="text-xs text-primary">{state.versionAbbreviation}</p>
        </div>
        <CardToggles state={state} events={events} />
        <TypographySection state={state} events={events} />
        <BackgroundSection state={state} events={events} />
        <ShareActions content={content} state={state} events={events} />
      </div>
    </div>
  )
}

/**
 * The image composer: the card's preview, the streak and mark toggles, its font and background, and the share and save
 * buttons, side by side on a wide window and stacked on a narrow one. Pro options stay locked for free users, whose taps
 * the ViewModel answers with the paywall teaser.
 */
export function ShareVerseImageContent({
  state,
  events,
}: {
  state: ShareVerseState | null
  events: ShareVerseImageEvents
}) {
  const { shareVerse: strings, preferences } = useMessages()
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.imageTitle}
      doneLabel={preferences.done}
      className="sm:max-w-3xl"
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      {state ? <Composer state={state} events={events} /> : <LoadingState />}
      <RootSnackbarHost />
    </SheetDialog>
  )
}
