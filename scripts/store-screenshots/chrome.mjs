// A headless Chrome driven over the DevTools Protocol, with nothing to install: Node's own WebSocket talks to a Chrome
// already on the machine (chromeBinary). Each browser gets a profile of its own in a temporary folder, so a web app's
// storage starts empty and nobody's data is touched. The listing art (listing-art/compose.mjs) and the README's
// opening image (../readme-hero) draw with it.
import { spawn } from 'node:child_process'
import { existsSync } from 'node:fs'
import { mkdtemp, readFile, rm, writeFile } from 'node:fs/promises'
import { createRequire } from 'node:module'
import { tmpdir } from 'node:os'
import { delimiter, join } from 'node:path'

const MAC_CHROME = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
const LINUX_CHROMES = ['google-chrome', 'google-chrome-stable', 'chromium', 'chromium-browser']

/**
 * The Chrome to draw with: $CHROME, else the Chromium of a Playwright Node can already load (never installed by these
 * scripts), else the Mac's Google Chrome, else a Chrome or Chromium on the PATH, as GitHub's Linux runners have.
 */
export function chromeBinary(environment = process.env) {
  if (environment.CHROME) return environment.CHROME
  try {
    const playwright = createRequire(import.meta.url)('playwright')
    const bundled = playwright.chromium.executablePath()
    if (existsSync(bundled)) return bundled
  } catch {
    // No Playwright here
  }
  if (existsSync(MAC_CHROME)) return MAC_CHROME
  const folders = (environment.PATH ?? '').split(delimiter).filter(Boolean)
  for (const name of LINUX_CHROMES) {
    const found = folders.map((folder) => join(folder, name)).find((path) => existsSync(path))
    if (found) return found
  }
  return MAC_CHROME
}

const CHROME = chromeBinary()

export async function launchChrome() {
  const profile = await mkdtemp(join(tmpdir(), 'store-art-chrome-'))
  const chrome = spawn(
    CHROME,
    [
      '--headless=new',
      '--remote-debugging-port=0',
      `--user-data-dir=${profile}`,
      '--lang=en-US',
      '--hide-scrollbars',
      '--no-first-run',
      '--no-default-browser-check',
      '--disable-extensions',
      // Why: Chrome refuses to start its sandbox as root, which a container's user often is.
      ...(process.getuid?.() === 0 ? ['--no-sandbox'] : []),
      'about:blank',
    ],
    // Why: a process group of its own, so stop() can end Chrome's helpers (renderer, GPU, utility) with it. Killing
    // the browser alone left them writing in the profile while it was being deleted.
    { stdio: 'ignore', detached: true },
  )
  // Why: detached, Chrome no longer gets the terminal's Ctrl+C, nor dies with a script that throws: end its group
  // when Node exits, whatever the reason.
  const killGroup = () => {
    try {
      process.kill(-chrome.pid, 'SIGTERM')
    } catch {
      // The group is already gone
    }
  }
  process.once('exit', killGroup)
  // Why: a signal (Ctrl+C) ends Node without its 'exit' event, which would leave the detached group running.
  const onSignal = (signal) => {
    killGroup()
    process.kill(process.pid, signal)
  }
  process.once('SIGINT', onSignal)
  process.once('SIGTERM', onSignal)
  // Why: a binary that isn't there fails the spawn with an 'error' event, which would end Node unhandled.
  let spawnError = null
  chrome.once('error', (error) => {
    spawnError = error
  })
  const stop = async () => {
    process.off('exit', killGroup)
    process.off('SIGINT', onSignal)
    process.off('SIGTERM', onSignal)
    if (chrome.exitCode === null && chrome.signalCode === null && spawnError === null) {
      // Why: a Chrome that already ended (a crash) sends no 'exit' again, which would wait forever.
      const exited = new Promise((resolve) => chrome.once('exit', resolve))
      killGroup()
      await exited
    } else if (spawnError === null) {
      killGroup()
    }
    // Why: a helper can take a moment longer than the browser to end and still write in the profile (ENOTEMPTY),
    // which failed a whole run of drawn images at its very end. A short retry covers that; a folder that still won't
    // go is left behind with a warning rather than failing the run.
    try {
      await rm(profile, { recursive: true, force: true, maxRetries: 5, retryDelay: 200 })
    } catch (error) {
      console.warn(`Left Chrome's temporary profile ${profile} behind (${error.code}): ${error.message}`)
    }
  }
  let socket
  const pending = new Map()
  let nextId = 0
  const send = (method, params = {}) =>
    new Promise((resolve, reject) => {
      const id = ++nextId
      pending.set(id, { resolve, reject })
      socket.send(JSON.stringify({ id, method, params }))
    })
  try {
    const port = await debuggingPortOf(profile, () => spawnError)
    const page = await pageTargetOf(port)
    socket = new WebSocket(page.webSocketDebuggerUrl)
    await new Promise((resolve, reject) => {
      socket.onopen = resolve
      socket.onerror = reject
    })
    socket.onmessage = (message) => {
      const { id, result, error } = JSON.parse(message.data)
      if (!pending.has(id)) return
      const { resolve, reject } = pending.get(id)
      pending.delete(id)
      if (error) reject(new Error(`${error.message}${error.data ? `: ${error.data}` : ""}`))
      else resolve(result)
    }
    // Why: a Chrome that crashed answers nothing more, so what still waits on it fails instead of hanging.
    socket.onclose = () => {
      for (const { reject } of pending.values()) reject(new Error('Chrome closed the DevTools connection'))
      pending.clear()
    }
    await send('Page.enable')
    await send('Runtime.enable')
  } catch (error) {
    // Why: a launch that fails halfway would leave a headless Chrome running and its profile behind.
    socket?.close()
    await stop()
    throw error
  }

  return {
    /** Sizes the page in CSS pixels, drawn at `scale` device pixels each, and tells it the theme it prefers. */
    async setViewport(width, height, scale = 2, isDark = false) {
      await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: scale, mobile: false })
      await send('Emulation.setEmulatedMedia', {
        features: [{ name: 'prefers-color-scheme', value: isDark ? 'dark' : 'light' }],
      })
    },
    /** Runs `source` in every page this browser opens from now on, before the page's own scripts. */
    async beforeEachPage(source) {
      await send('Page.addScriptToEvaluateOnNewDocument', { source })
    },
    async open(url) {
      await send('Page.navigate', { url })
    },
    async evaluate(expression) {
      const { result, exceptionDetails } = await send('Runtime.evaluate', {
        expression,
        awaitPromise: true,
        returnByValue: true,
      })
      if (exceptionDetails) throw new Error(exceptionDetails.exception?.description ?? exceptionDetails.text)
      return result.value
    },
    /** Waits until `expression` is truthy in the page. */
    async waitFor(expression, timeoutMs = 60_000) {
      const deadline = Date.now() + timeoutMs
      while (Date.now() < deadline) {
        let isReady = false
        try {
          isReady = await this.evaluate(`Boolean(${expression})`)
        } catch (error) {
          // Why: a page loading or reloading has no context to run in for a moment; any
          // other error is the page's or the expression's, which waiting won't fix. Only DevTools' own messages
          // match, since the page's error (a Kotlin stack, say) may well hold the word "context".
          const isBetweenPages =
            /Execution context was destroyed|Cannot find (default )?(execution )?context|Inspected target navigated or closed/
          if (!isBetweenPages.test(error.message)) throw error
        }
        if (isReady) return
        await new Promise((resolve) => setTimeout(resolve, 250))
      }
      throw new Error(`Timed out waiting for ${expression}`)
    },
    /**
     * The page as a PNG, or a WebP of `quality` with `format: 'webp'`, written to `path` when there is one; a
     * transparent page keeps its transparency.
     */
    async screenshot(path, { format = 'png', quality } = {}) {
      await send('Emulation.setDefaultBackgroundColorOverride', { color: { r: 0, g: 0, b: 0, a: 0 } })
      const { data } = await send('Page.captureScreenshot', { format, quality, captureBeyondViewport: false })
      const image = Buffer.from(data, 'base64')
      if (path) await writeFile(path, image)
      return image
    },
    async close() {
      socket.close()
      await stop()
    },
  }
}

// Why: with port 0 Chrome picks a free one and writes it to its profile once it listens.
async function debuggingPortOf(profile, spawnErrorOf) {
  const deadline = Date.now() + 30_000
  while (Date.now() < deadline) {
    if (spawnErrorOf()) {
      throw new Error(`Chrome didn't start (${spawnErrorOf().message}): set CHROME to its binary if it isn't at ${CHROME}`)
    }
    try {
      const [port] = (await readFile(join(profile, 'DevToolsActivePort'), 'utf8')).split('\n')
      if (port) return Number(port)
    } catch {
      // Not written yet
    }
    await new Promise((resolve) => setTimeout(resolve, 100))
  }
  throw new Error(`Chrome didn't start: is it at ${CHROME}? Set CHROME to its binary otherwise`)
}

// Why: Chrome can write DevToolsActivePort before it has opened its first tab, whose target /json/list then lacks.
async function pageTargetOf(port) {
  const deadline = Date.now() + 30_000
  while (Date.now() < deadline) {
    const targets = await (await fetch(`http://127.0.0.1:${port}/json/list`)).json()
    const page = targets.find((target) => target.type === 'page')
    if (page) return page
    await new Promise((resolve) => setTimeout(resolve, 100))
  }
  throw new Error('Chrome opened no page to draw in')
}
