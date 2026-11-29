import { readerFontFamily, readerFontReady } from '@/features/read/readerFonts'
import type { ShareVerseMessages } from '@/i18n/messages'
import type { ShareVerseState } from './model'

/*
 * Why: on the other platforms the card is a Compose drawing (ShareVerseCard) captured to a PNG, so the web draws it on a
 * canvas from the state's plain values: one drawing serves the preview and the image, so what is shared is what the
 * user saw. Sizes are the card's dp, which the preview draws as CSS pixels and the image at IMAGE_SCALE.
 */
export const CARD_WIDTH = 242
const CARD_ASPECT_RATIO = 0.59
export const CARD_HEIGHT = CARD_WIDTH / CARD_ASPECT_RATIO
const CORNER_RADIUS = 22
const PADDING = 26
const GAP = 16
const QUOTE_MAX_SIZE = 16
const QUOTE_MIN_SIZE = 7
const QUOTE_SIZE_STEP = 0.5
const QUOTE_LINE_HEIGHT = 1.62
const MARK_SIZE = QUOTE_MAX_SIZE * 2.8
// Why: the mark sits on a line shorter than itself, as the design draws it, so it doesn't eat the passage's room.
const MARK_LINE_HEIGHT = MARK_SIZE * 0.7
const REFERENCE_SIZE = 10.5
const REFERENCE_LETTER_SPACING = 1.6
const REFERENCE_LINE_HEIGHT = 16
const FOOTER_TOP = 16
const FOOTER_GAP = 10
const LABEL_SIZE = 12
const LABEL_LINE_HEIGHT = 16
const STREAK_ICON_SIZE = 14
const STREAK_ICON_GAP = 4
const LOGO_SIZE = 22
const LOGO_RADIUS = 6
const LOGO_GAP = 8
const ELLIPSIS = '…'
/** The image's pixels per card dp, about a phone's density, as the apps capture the card. */
export const IMAGE_SCALE = 3
const LABEL_FONT_FAMILY = 'system-ui, sans-serif'
// Material's LocalFireDepartment, the streak's icon on the card, in its 24 unit box.
const FLAME_PATH =
  'M19.48 12.35c-1.57-4.08-7.16-4.3-5.81-10.23.1-.44-.37-.78-.75-.55C9.29 3.71 6.68 8 8.87 13.62c.18.46-.36.89-.75.59-1.81-1.37-2-3.34-1.84-4.75.06-.52-.62-.77-.91-.34C4.69 10.16 4 11.84 4 14.37c.38 5.6 5.11 7.32 6.81 7.54 2.43.31 5.06-.14 6.95-1.87 2.08-1.93 2.84-5.01 1.72-7.69zm-9.28 5.03c1.44-.35 2.18-1.39 2.38-2.31.33-1.43-.96-2.83-.09-5.09.33 1.87 3.27 3.04 3.27 5.08.08 2.53-2.66 4.7-5.56 2.32z'
const LOGO_URL =
  './composeResources/bibleplanner.feature.verse.share.generated.resources/drawable/bible_planner_logo.png'

export interface CardPalette {
  readonly start: string
  readonly end: string
  readonly text: string
  readonly subtitle: string
}

// Why: the photo's gradient is a scrim over the picture, so white text reads on any of them.
const photoPalette: CardPalette = {
  start: 'rgba(0, 0, 0, 0.2)',
  end: 'rgba(0, 0, 0, 0.65)',
  text: '#FFFFFF',
  subtitle: 'rgba(255, 255, 255, 0.72)',
}

// The custom color's gradient, as ShareCardPaletteMapper computes it.
const CUSTOM_END_HUE_SHIFT = 12
const CUSTOM_END_DARKENING = 18
const CUSTOM_MIN_END_LIGHTNESS = 8
const CUSTOM_END_LIGHTENING = 8
const CUSTOM_MAX_END_LIGHTNESS = 90
const DARK_TEXT_FROM_LIGHTNESS = 62
const DARK_TEXT_SATURATION = 35
const DARK_TEXT_LIGHTNESS = 16
const LIGHT_SUBTITLE_ALPHA = 0.72
const DARK_SUBTITLE_ALPHA = 0.65

function hsla(hue: number, saturation: number, lightness: number, alpha = 1): string {
  return `hsla(${String(hue)}, ${String(saturation)}%, ${String(lightness)}%, ${String(alpha)})`
}

/** The custom color's own swatch, the gradient's start. */
export function customSwatchColor(hue: number, lightness: number, saturation: number): string {
  return hsla(hue, saturation * 100, lightness)
}

/*
 * Why: dark text sits on light colors, so their gradient turns lighter instead of darker, or the reference and mark at
 * the darker end would lose contrast.
 */
function customPalette(hue: number, lightness: number, saturation: number): CardPalette {
  const hasDarkText = lightness >= DARK_TEXT_FROM_LIGHTNESS
  const subtitleAlpha = hasDarkText ? DARK_SUBTITLE_ALPHA : LIGHT_SUBTITLE_ALPHA
  const endLightness = hasDarkText
    ? Math.min(lightness + CUSTOM_END_LIGHTENING, CUSTOM_MAX_END_LIGHTNESS)
    : Math.max(lightness - CUSTOM_END_DARKENING, CUSTOM_MIN_END_LIGHTNESS)
  return {
    start: customSwatchColor(hue, lightness, saturation),
    end: hsla((hue + CUSTOM_END_HUE_SHIFT) % 360, saturation * 100, endLightness),
    text: hasDarkText ? hsla(hue, DARK_TEXT_SATURATION, DARK_TEXT_LIGHTNESS) : '#FFFFFF',
    subtitle: hasDarkText
      ? hsla(hue, DARK_TEXT_SATURATION, DARK_TEXT_LIGHTNESS, subtitleAlpha)
      : `rgba(255, 255, 255, ${String(subtitleAlpha)})`,
  }
}

/** The card's colors for the selected background; an unknown preset gets the first one. */
export function cardPalette(state: ShareVerseState): CardPalette {
  if (state.background === 'custom') {
    return customPalette(state.customHue, state.customLightness, state.customSaturation)
  }
  if (state.background === 'photo') return photoPalette
  const preset = state.backgrounds.find((background) => background.name === state.background) ?? state.backgrounds[0]
  if (!preset) return photoPalette
  return { start: preset.startColor, end: preset.endColor, text: preset.textColor, subtitle: preset.subtitleColor }
}

/** What the card shows, with its texts already translated. */
export interface CardContent {
  readonly quote: string
  readonly reference: string
  readonly versionAbbreviation: string
  readonly palette: CardPalette
  /** The ShareCardFont name ("LORA"). */
  readonly font: string
  /** "7 days in a row", or null when the streak isn't shown. */
  readonly streakText: string | null
  /** The app's name, or null when the mark isn't shown. */
  readonly watermarkText: string | null
}

/** What the card shows for the state, in the UI's language. */
export function cardContent(state: ShareVerseState, strings: ShareVerseMessages): CardContent {
  return {
    quote: state.quote,
    reference: state.reference,
    versionAbbreviation: state.versionAbbreviation,
    palette: cardPalette(state),
    font: state.font,
    streakText: state.isStreakShown && state.streakDays > 0 ? strings.streakDays(state.streakDays) : null,
    watermarkText: state.isWatermarkShown ? strings.appName : null,
  }
}

/** Measures a text's width in card units, in a CSS font, with extra letter spacing. */
export type Measure = (text: string, font: string, letterSpacing?: number) => number

function quoteFont(family: string, size: number): string {
  return `italic ${String(size)}px ${family}`
}

function referenceFont(): string {
  return `bold ${String(REFERENCE_SIZE)}px ${LABEL_FONT_FAMILY}`
}

function labelFont(): string {
  return `600 ${String(LABEL_SIZE)}px ${LABEL_FONT_FAMILY}`
}

/** Breaks text into lines no wider than maxWidth, at spaces, keeping its line breaks; a too long word is split. */
export function wrapText(text: string, maxWidth: number, measure: (text: string) => number): string[] {
  const lines: string[] = []
  for (const paragraph of text.split('\n')) {
    let line = ''
    for (const word of paragraph.split(/\s+/).filter((part) => part !== '')) {
      const candidate = line === '' ? word : `${line} ${word}`
      if (measure(candidate) <= maxWidth) {
        line = candidate
        continue
      }
      if (line !== '') lines.push(line)
      // Why: split by code points, so an emoji or another character outside the BMP is never cut in half.
      let rest = Array.from(word)
      while (rest.length > 1 && measure(rest.join('')) > maxWidth) {
        let end = rest.length - 1
        while (end > 1 && measure(rest.slice(0, end).join('')) > maxWidth) end--
        lines.push(rest.slice(0, end).join(''))
        rest = rest.slice(end)
      }
      line = rest.join('')
    }
    lines.push(line)
  }
  return lines
}

function withEllipsis(line: string, maxWidth: number, measure: (text: string) => number): string {
  let text = line.trimEnd()
  while (text !== '' && measure(text + ELLIPSIS) > maxWidth) text = Array.from(text).slice(0, -1).join('').trimEnd()
  return text + ELLIPSIS
}

export interface FittedText {
  readonly size: number
  readonly lines: readonly string[]
}

/*
 * The largest size, from 16 down to 7 in steps of 0.5, at which the quote fits the room, like Compose's step based
 * auto size; at the smallest one the lines that don't fit are cut, the last kept one ending in an ellipsis.
 */
export function fitQuote(
  quote: string,
  width: number,
  height: number,
  measure: (text: string, size: number) => number,
): FittedText {
  for (let size = QUOTE_MAX_SIZE; size >= QUOTE_MIN_SIZE; size -= QUOTE_SIZE_STEP) {
    const lines = wrapText(quote, width, (text) => measure(text, size))
    if (lines.length * size * QUOTE_LINE_HEIGHT <= height) return { size, lines }
  }
  const size = QUOTE_MIN_SIZE
  const lines = wrapText(quote, width, (text) => measure(text, size))
  const fitting = Math.max(1, Math.floor(height / (size * QUOTE_LINE_HEIGHT)))
  if (lines.length <= fitting) return { size, lines }
  const kept = lines.slice(0, fitting)
  kept[fitting - 1] = withEllipsis(kept[fitting - 1] ?? '', width, (text) => measure(text, size))
  return { size, lines: kept }
}

export interface CardLayout {
  readonly quote: FittedText
  readonly quoteTop: number
  readonly referenceLines: readonly string[]
  readonly referenceTop: number
  /** The top of the streak row, or null without it. */
  readonly streakTop: number | null
  /** The top of the mark's row, or null without it. */
  readonly watermarkTop: number | null
}

/** Places the card's parts: the quote takes the room the mark, the reference and the footer leave it. */
export function layoutCard(content: CardContent, measure: Measure): CardLayout {
  const family = readerFontFamily(content.font)
  const innerWidth = CARD_WIDTH - 2 * PADDING
  const bottom = CARD_HEIGHT - PADDING
  const rows: number[] = []
  if (content.streakText !== null) rows.push(LABEL_LINE_HEIGHT)
  if (content.watermarkText !== null) rows.push(LOGO_SIZE)
  const footerHeight =
    rows.length === 0 ? 0 : FOOTER_TOP + rows.reduce((sum, row) => sum + row, 0) + FOOTER_GAP * (rows.length - 1)
  const footerTop = bottom - footerHeight
  const referenceText = `${content.reference.toUpperCase()} · ${content.versionAbbreviation}`
  const referenceLines = wrapText(referenceText, innerWidth, (text) =>
    measure(text, referenceFont(), REFERENCE_LETTER_SPACING),
  )
  const referenceTop = footerTop - referenceLines.length * REFERENCE_LINE_HEIGHT
  const quoteTop = PADDING + MARK_LINE_HEIGHT + GAP
  const quoteHeight = Math.max(0, referenceTop - GAP - quoteTop)
  const quote = fitQuote(content.quote, innerWidth, quoteHeight, (text, size) => measure(text, quoteFont(family, size)))
  const rowsTop = footerTop + FOOTER_TOP
  return {
    quote,
    quoteTop,
    referenceLines,
    referenceTop,
    streakTop: content.streakText === null ? null : rowsTop,
    watermarkTop:
      content.watermarkText === null
        ? null
        : content.streakText === null
          ? rowsTop
          : rowsTop + LABEL_LINE_HEIGHT + FOOTER_GAP,
  }
}

function setLetterSpacing(context: CanvasRenderingContext2D, spacing: number) {
  // Why: older browsers draw without letter spacing rather than fail.
  if ('letterSpacing' in context) context.letterSpacing = `${String(spacing)}px`
}

/** A Measure over a canvas context. */
export function canvasMeasure(context: CanvasRenderingContext2D): Measure {
  return (text, font, letterSpacing = 0) => {
    context.font = font
    setLetterSpacing(context, letterSpacing)
    const width = context.measureText(text).width
    setLetterSpacing(context, 0)
    return width
  }
}

function roundedRect(
  context: CanvasRenderingContext2D,
  x: number,
  y: number,
  size: number,
  height: number,
  radius: number,
) {
  context.beginPath()
  context.moveTo(x + radius, y)
  context.arcTo(x + size, y, x + size, y + height, radius)
  context.arcTo(x + size, y + height, x, y + height, radius)
  context.arcTo(x, y + height, x, y, radius)
  context.arcTo(x, y, x + size, y, radius)
  context.closePath()
}

/** Draws the card at scale pixels per card unit, the logo left out when it couldn't load. */
export function drawCard(
  context: CanvasRenderingContext2D,
  content: CardContent,
  scale: number,
  logo: CanvasImageSource | null,
) {
  const layout = layoutCard(content, canvasMeasure(context))
  const { palette } = content
  const family = readerFontFamily(content.font)
  context.save()
  context.setTransform(scale, 0, 0, scale, 0, 0)
  context.clearRect(0, 0, CARD_WIDTH, CARD_HEIGHT)
  roundedRect(context, 0, 0, CARD_WIDTH, CARD_HEIGHT, CORNER_RADIUS)
  context.clip()
  // Why: Compose's default linear gradient runs from the top left corner to the bottom right one.
  const gradient = context.createLinearGradient(0, 0, CARD_WIDTH, CARD_HEIGHT)
  gradient.addColorStop(0, palette.start)
  gradient.addColorStop(1, palette.end)
  context.fillStyle = gradient
  context.fillRect(0, 0, CARD_WIDTH, CARD_HEIGHT)

  context.textAlign = 'left'
  context.textBaseline = 'middle'
  context.fillStyle = palette.subtitle
  context.font = `${String(MARK_SIZE)}px ${family}`
  context.fillText('“', PADDING, PADDING + MARK_LINE_HEIGHT * 0.75)

  const { size, lines } = layout.quote
  const lineHeight = size * QUOTE_LINE_HEIGHT
  context.fillStyle = palette.text
  context.font = quoteFont(family, size)
  lines.forEach((line, index) => {
    context.fillText(line, PADDING, layout.quoteTop + lineHeight * (index + 0.5))
  })

  context.fillStyle = palette.subtitle
  context.font = referenceFont()
  setLetterSpacing(context, REFERENCE_LETTER_SPACING)
  layout.referenceLines.forEach((line, index) => {
    context.fillText(line, PADDING, layout.referenceTop + REFERENCE_LINE_HEIGHT * (index + 0.5))
  })
  setLetterSpacing(context, 0)

  context.fillStyle = palette.text
  context.font = labelFont()
  if (layout.streakTop !== null && content.streakText !== null) {
    const iconTop = layout.streakTop + (LABEL_LINE_HEIGHT - STREAK_ICON_SIZE) / 2
    if (typeof Path2D !== 'undefined') {
      context.save()
      context.translate(PADDING, iconTop)
      context.scale(STREAK_ICON_SIZE / 24, STREAK_ICON_SIZE / 24)
      context.fill(new Path2D(FLAME_PATH))
      context.restore()
    }
    context.fillText(
      content.streakText,
      PADDING + STREAK_ICON_SIZE + STREAK_ICON_GAP,
      layout.streakTop + LABEL_LINE_HEIGHT / 2,
    )
  }
  if (layout.watermarkTop !== null && content.watermarkText !== null) {
    if (logo) {
      context.save()
      roundedRect(context, PADDING, layout.watermarkTop, LOGO_SIZE, LOGO_SIZE, LOGO_RADIUS)
      context.clip()
      context.drawImage(logo, PADDING, layout.watermarkTop, LOGO_SIZE, LOGO_SIZE)
      context.restore()
    }
    context.fillText(content.watermarkText, PADDING + LOGO_SIZE + LOGO_GAP, layout.watermarkTop + LOGO_SIZE / 2)
  }
  context.restore()
}

let logoImage: Promise<HTMLImageElement | null> | null = null

/** The app's logo for the mark, loaded once per page from the shared Compose resources; null if it fails to load. */
export function loadLogo(): Promise<HTMLImageElement | null> {
  logoImage ??= new Promise((resolve) => {
    const image = new Image()
    image.onload = () => {
      resolve(image)
    }
    image.onerror = () => {
      resolve(null)
    }
    image.src = new URL(LOGO_URL, document.baseURI).href
  })
  return logoImage
}

/** Resolves once the card's font and logo are there, with the logo, so a canvas draws the card as it will look. */
export async function cardAssets(font: string): Promise<HTMLImageElement | null> {
  const [logo] = await Promise.all([loadLogo(), readerFontReady(font)])
  return logo
}

/** The card as a PNG, at IMAGE_SCALE, in the bytes the presenter takes (Kotlin's ByteArray is an Int8Array). */
export async function renderCardPng(content: CardContent): Promise<Int8Array> {
  const logo = await cardAssets(content.font)
  const canvas = document.createElement('canvas')
  canvas.width = Math.round(CARD_WIDTH * IMAGE_SCALE)
  canvas.height = Math.round(CARD_HEIGHT * IMAGE_SCALE)
  const context = canvas.getContext('2d')
  if (!context) throw new Error('The canvas has no 2D context')
  drawCard(context, content, IMAGE_SCALE, logo)
  const blob = await new Promise<Blob | null>((resolve) => {
    canvas.toBlob(resolve, 'image/png')
  })
  if (!blob) throw new Error('The canvas gave no PNG')
  return new Int8Array(await blob.arrayBuffer())
}
