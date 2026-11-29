import { FlipHorizontal2, FlipVertical2, Image as ImageIcon, RotateCw, X, type LucideIcon } from 'lucide-react'
import { useEffect, useLayoutEffect, useRef, useState, type KeyboardEvent, type PointerEvent } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { toUint8Array } from '@/lib/bytes'
import { useOnce } from '@/lib/useOnce'
import { circleDiameter, photoTransform, transformBetween, wheelZoomChange, type Point } from './cropGeometry'
import type { CropPhotoEvents, CropPhotoState } from './model'

/** How far an arrow key pans the photo, in CSS pixels. */
const KEY_PAN_STEP = 10
const ZOOM_STEP = 0.01

const keyPans: Readonly<Record<string, readonly [number, number]>> = {
  ArrowLeft: [-KEY_PAN_STEP, 0],
  ArrowRight: [KEY_PAN_STEP, 0],
  ArrowUp: [0, -KEY_PAN_STEP],
  ArrowDown: [0, KEY_PAN_STEP],
}

/*
 * Why: shows the photo's bytes through an object URL set on the image itself, released when they change or the screen
 * goes away, so StrictMode's second mount makes a new URL instead of keeping a released one.
 */
function usePhotoSource(bytes: Int8Array | null | undefined) {
  const imageRef = useRef<HTMLImageElement>(null)
  useEffect(() => {
    const image = imageRef.current
    if (!image || !bytes) return
    const url = URL.createObjectURL(new Blob([toUint8Array(bytes)]))
    image.src = url
    return () => {
      image.removeAttribute('src')
      URL.revokeObjectURL(url)
    }
  }, [bytes])
  return imageRef
}

interface AreaSize {
  width: number
  height: number
}

/** The crop area's size, followed as the window resizes. */
function useAreaSize() {
  const ref = useRef<HTMLDivElement>(null)
  const [size, setSize] = useState<AreaSize>({ width: 0, height: 0 })
  useLayoutEffect(() => {
    const element = ref.current
    if (!element) return
    const measure = () => {
      setSize((current) =>
        current.width === element.clientWidth && current.height === element.clientHeight
          ? current
          : { width: element.clientWidth, height: element.clientHeight },
      )
    }
    measure()
    if (typeof ResizeObserver === 'undefined') return
    const observer = new ResizeObserver(measure)
    observer.observe(element)
    return () => {
      observer.disconnect()
    }
  }, [])
  return { ref, size }
}

interface OrientationChipProps {
  icon: LucideIcon
  label: string
  isDisabled: boolean
  onClick: () => void
}

function OrientationChip({ icon: Icon, label, isDisabled, onClick }: OrientationChipProps) {
  return (
    <button
      type="button"
      disabled={isDisabled}
      className="flex h-9.5 items-center gap-1.5 rounded-full bg-white/12 px-3.5 text-[13px] text-white outline-none hover:bg-white/20 focus-visible:ring-[3px] focus-visible:ring-white/60 disabled:opacity-50"
      onClick={onClick}
    >
      <Icon aria-hidden className="size-5" />
      {label}
    </button>
  )
}

interface Props {
  state: CropPhotoState | null
  events: CropPhotoEvents
}

/*
 * Why: the crop screen a picked photo opens, as the Compose one: the photo under a dimmed page with a clear circle,
 * dragged with a pointer (or the arrow keys), zoomed with two fingers, the wheel, a trackpad pinch or the slider, and
 * flipped or turned with the chips. Every change goes to CropPhotoViewModel, which keeps the photo covering the circle,
 * and the screen draws what it answers. Close and Cancel cancel and Done crops; the ViewModel pops the route, once.
 * A photo the browser can't draw reports itself, and the ViewModel closes the screen as for an unreadable file.
 */
export function CropPhotoContent({ state, events }: Props) {
  const { account: strings } = useMessages()
  const { ref: areaRef, size } = useAreaSize()
  const diameter = circleDiameter(size.width, size.height)
  const imageRef = usePhotoSource(state?.status === 'loaded' ? state.imageBytes : null)
  const pointers = useRef(new Map<number, Point>())
  const reportDecodeFailure = useOnce()
  const isLoaded = state?.status === 'loaded' && state.imageWidth > 0 && state.imageHeight > 0
  const eventsRef = useRef(events)
  // Why: as the Compose screen, which draws no crop area until the photo loads, nothing moves a photo not shown yet.
  const isLoadedRef = useRef(isLoaded)
  useEffect(() => {
    eventsRef.current = events
    isLoadedRef.current = isLoaded
  })

  useEffect(() => {
    if (size.width <= 0 || size.height <= 0) return
    eventsRef.current.handleViewportMeasured(size.width, size.height, diameter)
  }, [size.width, size.height, diameter])

  // Why: a native listener, since React's wheel listener is passive and a pinch's ctrl+wheel would zoom the page.
  useEffect(() => {
    const area = areaRef.current
    if (!area) return
    const onWheel = (event: WheelEvent) => {
      event.preventDefault()
      if (!isLoadedRef.current) return
      eventsRef.current.handleTransform(0, 0, wheelZoomChange(event.deltaY, event.deltaMode, event.ctrlKey))
    }
    area.addEventListener('wheel', onWheel, { passive: false })
    return () => {
      area.removeEventListener('wheel', onWheel)
    }
  }, [areaRef])

  const onPointerDown = (event: PointerEvent<HTMLDivElement>) => {
    // Why: only the main mouse button drags; a right click opens the context menu instead.
    if (!isLoaded || (event.pointerType === 'mouse' && event.button !== 0)) return
    event.currentTarget.setPointerCapture(event.pointerId)
    pointers.current.set(event.pointerId, { x: event.clientX, y: event.clientY })
  }
  const onPointerMove = (event: PointerEvent<HTMLDivElement>) => {
    if (!pointers.current.has(event.pointerId)) return
    const before = [...pointers.current.values()]
    pointers.current.set(event.pointerId, { x: event.clientX, y: event.clientY })
    const transform = transformBetween(before, [...pointers.current.values()])
    if (transform) events.handleTransform(transform.panX, transform.panY, transform.zoomChange)
  }
  const onPointerEnd = (event: PointerEvent<HTMLDivElement>) => {
    pointers.current.delete(event.pointerId)
  }
  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    const pan = keyPans[event.key]
    if (!pan || !isLoaded) return
    event.preventDefault()
    events.handleTransform(pan[0], pan[1], 1)
  }

  const coverScale = isLoaded && diameter > 0 ? events.getCoverScale(state.imageWidth, state.imageHeight, diameter) : 0
  return (
    <div className="fixed inset-0 flex flex-col bg-[#0B0B0F] text-white">
      <header className="flex h-14 shrink-0 items-center justify-between px-2">
        <Button
          variant="ghost"
          size="icon"
          aria-label={strings.crop.close}
          className="size-11 rounded-full text-white hover:bg-white/10 hover:text-white"
          onClick={() => {
            events.handleCancelClick()
          }}
        >
          <X aria-hidden className="size-6" />
        </Button>
        <h1 className="text-base font-semibold">{strings.crop.title}</h1>
        <div className="size-11" />
      </header>

      <div
        ref={areaRef}
        role="group"
        tabIndex={0}
        aria-label={strings.crop.hint}
        className="relative min-h-0 flex-1 cursor-grab touch-none overflow-hidden outline-none select-none focus-visible:ring-[3px] focus-visible:ring-white/60 focus-visible:ring-inset active:cursor-grabbing"
        onPointerDown={onPointerDown}
        onPointerMove={onPointerMove}
        onPointerUp={onPointerEnd}
        onPointerCancel={onPointerEnd}
        onKeyDown={onKeyDown}
      >
        <img
          ref={imageRef}
          alt=""
          draggable={false}
          hidden={!isLoaded || coverScale <= 0}
          className="pointer-events-none absolute top-1/2 left-1/2 max-w-none"
          style={
            isLoaded
              ? {
                  width: state.imageWidth * coverScale,
                  height: state.imageHeight * coverScale,
                  transform: photoTransform(state),
                }
              : undefined
          }
          onError={() => {
            reportDecodeFailure(() => {
              events.handlePhotoDecodeFailed()
            })
          }}
        />
        {diameter > 0 && (
          <div
            aria-hidden
            className="pointer-events-none absolute top-1/2 left-1/2 -translate-1/2 rounded-full border-2 border-white/90 shadow-[0_0_0_100vmax_rgba(11,11,15,0.72)]"
            style={{ width: diameter, height: diameter }}
          />
        )}
      </div>

      <div className="mx-auto flex w-full max-w-xl shrink-0 flex-col px-6 pt-4.5">
        <div className="flex items-center gap-3.5">
          <ImageIcon aria-hidden className="size-5 text-white/70" />
          <input
            type="range"
            aria-label={strings.crop.hint}
            min={state?.minZoom ?? 1}
            max={state?.maxZoom ?? 1}
            step={ZOOM_STEP}
            value={state?.zoom ?? 1}
            disabled={!isLoaded}
            className="h-2 min-w-0 flex-1 cursor-pointer accent-white"
            onChange={(event) => {
              events.handleZoomChange(Number(event.currentTarget.value))
            }}
          />
          <ImageIcon aria-hidden className="size-6.5 text-white/70" />
        </div>
        <p className="pt-1.5 text-center text-xs text-white/55">{strings.crop.hint}</p>
      </div>

      <div className="flex shrink-0 flex-wrap justify-center gap-2.5 px-6 pt-3.5 pb-3">
        <OrientationChip
          icon={FlipHorizontal2}
          label={strings.crop.flipHorizontal}
          isDisabled={!isLoaded}
          onClick={() => {
            events.handleFlipHorizontalClick()
          }}
        />
        <OrientationChip
          icon={FlipVertical2}
          label={strings.crop.flipVertical}
          isDisabled={!isLoaded}
          onClick={() => {
            events.handleFlipVerticalClick()
          }}
        />
        <OrientationChip
          icon={RotateCw}
          label={strings.crop.rotate}
          isDisabled={!isLoaded}
          onClick={() => {
            events.handleRotateClick()
          }}
        />
      </div>

      <div className="mx-auto flex w-full max-w-xl shrink-0 gap-3 px-5 pt-2 pb-6">
        <Button
          variant="outline"
          className="h-12 flex-1 rounded-[14px] border-white/25 bg-transparent text-white hover:bg-white/10 hover:text-white"
          onClick={() => {
            events.handleCancelClick()
          }}
        >
          {strings.crop.cancel}
        </Button>
        <Button
          className="h-12 flex-1 rounded-[14px]"
          disabled={!isLoaded}
          onClick={() => {
            events.handleConfirmClick()
          }}
        >
          {strings.done}
        </Button>
      </div>
    </div>
  )
}
