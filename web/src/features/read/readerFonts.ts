/*
 * Why: the reader fonts ship only in the shared Compose resources (ui/theme's font folder), which the library serves
 * under ./composeResources, so the web loads each one from there the first time a reader asks for it instead of
 * copying the files. The generic family stands in while it loads, and for good if it fails to.
 */
const fontFolder = './composeResources/bibleplanner.ui.theme.generated.resources/font'

const readerFonts: Record<string, { file: string | null; fallback: 'serif' | 'sans-serif' }> = {
  LORA: { file: 'lora.ttf', fallback: 'serif' },
  LITERATA: { file: 'literata.ttf', fallback: 'serif' },
  GARAMOND: { file: 'eb_garamond.ttf', fallback: 'serif' },
  CRIMSON: { file: 'crimson_pro.ttf', fallback: 'serif' },
  BITTER: { file: 'bitter.ttf', fallback: 'serif' },
  SYSTEM: { file: null, fallback: 'sans-serif' },
  NUNITO: { file: 'nunito_sans.ttf', fallback: 'sans-serif' },
  ATKINSON: { file: 'atkinson_hyperlegible.ttf', fallback: 'sans-serif' },
  DYSLEXIC: { file: 'open_dyslexic.otf', fallback: 'sans-serif' },
}

/** The font of the chapter headers, Lora, as in the apps. */
export const displayFont = 'LORA'

const loaded = new Set<string>()

function familyName(font: string): string {
  return `BiblePlanner ${font}`
}

/** The CSS font-family of a ReaderFont name ("LORA"); an unknown name gets the system's serif. */
export function readerFontFamily(font: string): string {
  const entry = readerFonts[font]
  if (!entry) return 'serif'
  if (!entry.file) return 'system-ui, sans-serif'
  return `"${familyName(font)}", ${entry.fallback}`
}

/** Starts loading a reader font once per page; it does nothing where the browser has no FontFace (tests). */
export function loadReaderFont(font: string): void {
  const file = readerFonts[font]?.file
  if (!file || loaded.has(font) || typeof FontFace === 'undefined') return
  loaded.add(font)
  // Why: the default display blocks, hiding the text the fallback already drew for up to 3 seconds while the file loads.
  const face = new FontFace(familyName(font), `url("${new URL(`${fontFolder}/${file}`, document.baseURI).href}")`, {
    display: 'swap',
  })
  document.fonts.add(face)
  // Why: a font that fails to load leaves its fallback, which is all a retry could give until the page reloads.
  face.load().catch(() => undefined)
}
