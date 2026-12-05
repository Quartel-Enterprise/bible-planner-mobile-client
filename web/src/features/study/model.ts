/*
 * The shapes of the shared library's study types that both study screens read (JsStudyHero and the rest of
 * StudyJs.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface StudyHero {
  readonly isLocked: boolean
  /** "pro", "generated", "free" (freeLeft says how many), "loading" while the quota loads, or null for none. */
  readonly badge: string | null | undefined
  readonly freeLeft: number
  /** "generate", "generate_pro", "view" or "locked" (freeLimit says how many analyses were used). */
  readonly subtitle: string
  readonly freeLimit: number
  /** "generate", "view", "unlock" or "subscribe". */
  readonly button: string
  /** True while the study opens, which keeps the button busy. */
  readonly isStarting: boolean
}

/** A titled block that opens to its body: a chapter's summary, or a common question and its answer. */
export interface StudyTopic {
  readonly title: string
  readonly body: string
}

/** A notice: key is "limit_reached", "offline" or "wait_for_generations" (count says how many studies are in progress). */
export interface StudyMessage {
  readonly key: string
  readonly count: number
}
