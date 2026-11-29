import { useId, useState, type CSSProperties } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { customSwatch } from '@/lib/highlightColors'
import type { CustomColorPickerState, VerseSelectionEvents } from './model'

// Why: the other UIs' range: below 30 the text gets hard to read on the color, above 85 the color barely shows.
const MIN_LIGHTNESS = 30
const MAX_LIGHTNESS = 85
// Why: the lightness track runs past the range, so its light end doesn't look washed out at the thumb.
const LIGHTNESS_TRACK_END = 88
const hueTrack = 'linear-gradient(to right, #FF5555, #FFFF55, #55FF55, #55FFFF, #5555FF, #FF55FF, #FF5555)'

const sliderClass =
  'h-3 w-full cursor-pointer appearance-none rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50 [&::-moz-range-thumb]:size-6 [&::-moz-range-thumb]:rounded-full [&::-moz-range-thumb]:border-0 [&::-moz-range-thumb]:bg-white [&::-moz-range-thumb]:shadow [&::-webkit-slider-thumb]:size-6 [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:rounded-full [&::-webkit-slider-thumb]:bg-white [&::-webkit-slider-thumb]:shadow'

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
  const id = useId()
  const style: CSSProperties = { background: track }
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-xs text-muted-foreground">
        {label}
      </label>
      <input
        id={id}
        type="range"
        min={min}
        max={max}
        step={1}
        value={value}
        className={sliderClass}
        style={style}
        onChange={(event) => {
          onChange(Number(event.target.value))
        }}
      />
    </div>
  )
}

/*
 * Why: mixes a custom color from a hue and a lightness; the saturation is fixed so every mix stays legible behind verse
 * text. The sliders keep what the user drags and send each step to the ViewModel, whose state arrives after the next
 * input event, so they never wait on its echo; the picker opens anew (remounting) on each color.
 */
export function CustomColorPicker({
  picker,
  events,
}: {
  picker: CustomColorPickerState
  events: VerseSelectionEvents
}) {
  const strings = useMessages().verseSelection
  const [hue, setHue] = useState(picker.hue)
  const [lightness, setLightness] = useState(picker.lightness)
  return (
    <div className="flex flex-col gap-3 rounded-2xl bg-muted px-4 py-3.5">
      <div className="flex items-center gap-3.5">
        <span
          aria-hidden
          className="size-12 shrink-0 rounded-full border-2 border-black/10"
          style={{ backgroundColor: customSwatch(hue, lightness) }}
        />
        <div className="flex min-w-0 flex-1 flex-col gap-2">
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
            min={MIN_LIGHTNESS}
            max={MAX_LIGHTNESS}
            track={`linear-gradient(to right, ${customSwatch(hue, MIN_LIGHTNESS)}, ${customSwatch(hue, LIGHTNESS_TRACK_END)})`}
            onChange={(next) => {
              setLightness(next)
              events.handleCustomColorChange(hue, next)
            }}
          />
        </div>
      </div>
      <div className="flex gap-2">
        <Button
          variant="outline"
          className="flex-1"
          onClick={() => {
            events.handleCustomColorCancel()
          }}
        >
          {strings.cancel}
        </Button>
        <Button
          className="flex-1"
          onClick={() => {
            events.handleCustomColorApply()
          }}
        >
          {strings.applyColor}
        </Button>
      </div>
    </div>
  )
}
