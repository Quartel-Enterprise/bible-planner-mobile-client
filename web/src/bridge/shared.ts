import { startBiblePlanner, startStoreScreenshots } from 'bibleplanner-shared'

/**
 * Starts the shared Kotlin app (Koin) before any presenter is created. The Kotlin side ignores a second call, so a
 * hot reload of this module needs no flag of its own.
 */
export function startShared() {
  startBiblePlanner()
}

/** What scripts/readme-hero/capture-web.mjs sets on the page before it loads, to photograph a seeded screen. */
interface StoreScreenshotsRequest {
  readonly languageTag: string
  readonly isDark: boolean
  readonly screenCode: string | null
}

declare global {
  interface Window {
    __storeScreenshots?: StoreScreenshotsRequest
  }
}

/*
 * Why: the README's opening image photographs the web app seeded with the store captures' sample reading. Only that
 * capture sets the request, and only a library built with -Pbibleplanner.storeScreenshots=true seeds it: every other
 * page skips this, and the deployed library refuses it.
 */
export async function startStoreScreenshotsIfAsked() {
  const request = window.__storeScreenshots
  if (request === undefined) return
  await startStoreScreenshots(request.languageTag, request.isDark, request.screenCode)
}
