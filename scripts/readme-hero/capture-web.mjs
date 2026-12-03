// Captures the web app's reading plan for the README's opening image (scripts/readme-hero/generate.sh): opens the
// site in a headless Chrome with a profile of its own, has the shared code seed the store screenshots' English sample
// reading into its empty database (startStoreScreenshots, web/src/bridge/shared.ts) and photographs the page, dark
// and light.
//
//   node scripts/readme-hero/capture-web.mjs <site URL> <output folder>
import { join } from 'node:path'
import { launchChrome } from '../store-screenshots/chrome.mjs'

const [url, output] = process.argv.slice(2)
if (!url || !output) {
  console.error('Usage: capture-web.mjs <site URL> <output folder>')
  process.exit(1)
}
// The browser window the image draws, in CSS pixels: wide enough for the web's navigation beside the plan.
const WIDTH = 1280
const HEIGHT = 800
// The seeded plan's current week (web/src/i18n/messages.ts, readingPlan.weekNumber; StoreScreenshotsSeed reads the
// first 15 weeks), which shows once the seed is read back. The seed takes the better part of a minute on the web.
const PLAN_READY = 'Week 16'
// What web/src/main.tsx logs when the shared app, or the seed before it, fails to start.
const STARTUP_FAILED = 'The shared app failed to start'
// How long the plan's cards take to settle once the week is on screen.
const SETTLE_MS = 1500

for (const isDark of [true, false]) {
  await capture(isDark)
}

async function capture(isDark) {
  const chrome = await launchChrome()
  try {
    await chrome.setViewport(WIDTH, HEIGHT, 2, isDark)
    const run = { languageTag: 'en-US', isDark, screenCode: 'plan' }
    // A failed seed stops the wait with its cause instead of timing out: web/src/main.tsx logs it with STARTUP_FAILED
    // and shows its error page. Other errors the page logs (the seed's server refusing what it doesn't serve) don't.
    await chrome.beforeEachPage(`
      window.__storeScreenshots = ${JSON.stringify(run)}
      const logError = console.error.bind(console)
      console.error = (...parts) => {
        if (parts[0] === ${JSON.stringify(STARTUP_FAILED)}) {
          window.__storeScreenshotsError ??= parts.map((part) => String(part?.stack ?? part)).join(' ')
        }
        logError(...parts)
      }
      window.addEventListener('unhandledrejection', (event) => {
        window.__storeScreenshotsError ??= String(event.reason?.stack ?? event.reason)
      })
    `)
    await chrome.open(url)
    await chrome.waitFor(
      `(() => {
        if (window.__storeScreenshotsError) throw new Error(window.__storeScreenshotsError)
        // Why: a document still loading has no body yet
        return (document.body?.innerText ?? '').includes(${JSON.stringify(PLAN_READY)})
      })()`,
      180_000,
    )
    await chrome.waitFor('[...document.images].every((image) => image.complete)')
    await new Promise((resolve) => setTimeout(resolve, SETTLE_MS))
    const file = join(output, `web-${isDark ? 'dark' : 'light'}.png`)
    await chrome.screenshot(file)
    console.log(`Captured ${file}`)
  } finally {
    await chrome.close()
  }
}
