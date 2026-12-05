@file:JsExport

package com.quare.bibleplanner.bridge

/*
 * Why: the chapter and day studies draw the same hero (the shared AiStudyHeroContent), each from its own ViewModel's
 * model, so both presenters word it in these keys and the web draws one component. badge is "pro", "generated",
 * "free" (freeLeft holds how many), "loading" while the free quota loads, or null for none. subtitle is "generate",
 * "generate_pro", "view" or "locked" (freeLimit holds the analyses used). button is "generate", "view", "unlock"
 * (a rewarded video is offered) or "subscribe". isStarting shows the button busy while the study opens.
 */
class JsStudyHero internal constructor(
    val isLocked: Boolean,
    val badge: String?,
    val freeLeft: Int,
    val subtitle: String,
    val freeLimit: Int,
    val button: String,
    val isStarting: Boolean,
)

// Why: a titled block of the day study (a chapter's summary, a common question and its answer).
class JsStudyTopic internal constructor(
    val title: String,
    val body: String,
)

/*
 * Why: a notice of the day study. key is "limit_reached", "offline" (the day's card, when a generation can't start),
 * or "wait_for_generations" while other studies use the free quota (count holds how many), which the web translates.
 */
class JsStudyMessage internal constructor(
    val key: String,
    val count: Int,
)
