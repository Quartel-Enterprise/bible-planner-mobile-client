import type { Route } from './model'

/*
 * The kinds drawn as a dialog over the screen below them instead of in its place: the alert dialogs, the routes the
 * other UIs draw as a sheet or a picker dialog, and the verse selection panel, which floats over the reader without
 * covering it.
 */
const dialogKinds: ReadonlySet<string> = new Set([
  'delete_notes',
  'theme',
  'app_language',
  'contact_support',
  'bible_version',
  'edit_plan_start_date',
  'study_suggestion',
  'reader_appearance',
  'verse_selection',
  'verse_note',
  'delete_highlight_color',
  'add_notes_free_warning',
  'day_reading_complete',
  'pending_bible_updates',
  'delete_version',
  'donation',
  'pix_qr',
  'login',
  'login_warning',
  'login_sync_nudge',
  'paywall_teaser',
  'congrats',
  'subscription_details',
  'account_details',
  'rename_device',
  'edit_profile',
  'edit_name',
  'edit_photo_source',
  'expanded_photo',
  'logout',
  'delete_account',
  'delete_all_progress',
  'share_verse',
  'share_verse_image',
])

export function isDialogRoute(route: Route): boolean {
  return dialogKinds.has(route.kind)
}

/*
 * The kinds drawn inside the screen below them instead of in its place: a book opens inside the main screen, beside the
 * books on a wide window, so the navigation stays in view. Only the Books tab opens a book, so one is always right
 * above the main screen, and its screen is laid out for that frame alone.
 */
const panelKinds: ReadonlySet<string> = new Set(['book_details'])

/** Whether the entry at index is drawn as a panel of the main screen right below it. */
export function isPanelAt(stack: readonly Route[], index: number): boolean {
  const route = stack[index]
  return route !== undefined && panelKinds.has(route.kind) && stack[index - 1]?.kind === 'main'
}

/** The index of the top screen: the last entry that isn't a dialog. */
export function topScreenIndex(stack: readonly Route[]): number {
  for (let index = stack.length - 1; index >= 0; index--) {
    const route = stack[index]
    if (route && !isDialogRoute(route)) return index
  }
  return -1
}

/**
 * The index of the screen that shows: the top screen, or the main screen below it when the top one is a panel, which
 * leaves the screen it is drawn in showing, with its scroll position and focus.
 */
export function shownScreenIndex(stack: readonly Route[]): number {
  const topIndex = topScreenIndex(stack)
  return isPanelAt(stack, topIndex) ? topIndex - 1 : topIndex
}

/*
 * The kinds of screen drawn inside the app's frame, with the main tabs around them: the main screen and the screens of
 * the reading flow pushed over it, with the studies of a day and of a chapter, the chat, the paywall, the annotations
 * and the release notes. The others still fill the page, as they did before the frame. hasBottomBar says whether the
 * phone keeps the tabs under the screen: the reader, with a bar of its own there, and the chat, whose composer needs
 * the height, don't. The tab a framed screen keeps marked comes from tabsByKind (src/app/mainTabs.ts), so a new framed
 * kind is listed there too when its tab doesn't come from the screens under it.
 */
const framedKinds: ReadonlyMap<string, { hasBottomBar: boolean }> = new Map([
  ['main', { hasBottomBar: true }],
  ['day', { hasBottomBar: true }],
  ['read', { hasBottomBar: false }],
  ['day_study', { hasBottomBar: true }],
  ['chapter_study', { hasBottomBar: true }],
  ['chat', { hasBottomBar: false }],
  ['paywall', { hasBottomBar: true }],
  ['annotations', { hasBottomBar: true }],
  ['release_notes', { hasBottomBar: true }],
])

/** How the frame is drawn around a screen of this kind, undefined for a screen that fills the page. */
export function frameOf(kind: string | undefined): { hasBottomBar: boolean } | undefined {
  return kind === undefined ? undefined : framedKinds.get(kind)
}
