import { useEffect, useId, useRef, useState } from 'react'

import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { displayFont, readerFontFamily } from '@/features/read/readerFonts'
import type { ReaderAppearance, ReaderAppearanceEvents } from './model'

interface Props {
  appearance: ReaderAppearance
  events: ReaderAppearanceEvents
}

/*
 * Why: the ViewModel saves each size while the slider moves (the reader below follows it live) but tracks only the one
 * it is let go at. React's onChange fires on every move, so the release comes from the input's native change event.
 * The saved size arrives after an async write, so the slider keeps the dragged size, even once let go, until the saved
 * one catches up: dropping it on release would snap the slider back to the previous size meanwhile (and an arrow key
 * held down would step from that stale size again).
 */
export function FontSizeSlider({ appearance, events }: Props) {
  const { readerAppearance: strings } = useMessages()
  const locale = useLocale()
  const inputId = useId()
  const inputRef = useRef<HTMLInputElement>(null)
  const [draggedSize, setDraggedSize] = useState<number | null>(null)
  const [isReleased, setIsReleased] = useState(false)
  const eventsRef = useRef(events)
  useEffect(() => {
    eventsRef.current = events
  })
  useEffect(() => {
    const input = inputRef.current
    if (!input) return
    const onRelease = () => {
      eventsRef.current.handleFontSizeChangeFinished(Number(input.value))
      setIsReleased(true)
    }
    input.addEventListener('change', onRelease)
    return () => {
      input.removeEventListener('change', onRelease)
    }
  }, [])
  if (isReleased && draggedSize === appearance.fontSize) {
    setDraggedSize(null)
    setIsReleased(false)
  }
  const size = draggedSize ?? appearance.fontSize
  const sizeText = `${new Intl.NumberFormat(locale, { maximumFractionDigits: 1 }).format(size)} px`
  const sampleFont = readerFontFamily(displayFont)
  return (
    <div className="flex flex-col gap-2 rounded-2xl bg-muted/60 px-4 py-3.5">
      <div className="flex items-center justify-between">
        <label htmlFor={inputId} className="text-sm font-medium">
          {strings.textSize}
        </label>
        <span aria-hidden className="text-sm font-medium text-primary">
          {sizeText}
        </span>
      </div>
      <div className="flex items-center gap-3 text-muted-foreground">
        <span aria-hidden style={{ fontFamily: sampleFont, fontSize: 13 }}>
          {strings.textSizeSample}
        </span>
        <input
          ref={inputRef}
          id={inputId}
          type="range"
          className="h-2 flex-1 cursor-pointer accent-primary"
          min={appearance.minFontSize}
          max={appearance.maxFontSize}
          step={appearance.fontSizeStep}
          value={size}
          aria-valuetext={sizeText}
          onChange={(event) => {
            const next = Number(event.target.value)
            setDraggedSize(next)
            setIsReleased(false)
            events.handleFontSizeChange(next)
          }}
        />
        <span aria-hidden style={{ fontFamily: sampleFont, fontSize: 22 }}>
          {strings.textSizeSample}
        </span>
      </div>
    </div>
  )
}
