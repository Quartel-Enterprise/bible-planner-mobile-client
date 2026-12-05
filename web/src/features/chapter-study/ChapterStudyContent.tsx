import { ChevronRight, CircleHelp, MessageCircle, Share2 } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { StudyPage } from '@/features/study/StudyPage'
import { ChapterStudySkeleton } from '@/features/study/StudySkeletons'
import { StudyErrorState, StudyGeneratingState, StudyHeroState } from '@/features/study/StudyStates'
import { AiDisclaimer, ExpandableText, StudySectionLabel } from '@/features/study/StudyParts'
import { useMessages } from '@/i18n/I18nProvider'
import { verseReference } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { chapterPhases, keyVerseCaption, keyVerseLabel, studiedChapter } from './format'
import type { BookNames, ChapterStudy, ChapterStudyEvents, ChapterStudyState } from './model'

const chipClass =
  'rounded-lg border px-3 py-1.5 text-[13px] leading-[18px] font-medium outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50'

function ChapterStudyLoaded({
  state,
  study,
  bookNames,
  events,
}: {
  state: ChapterStudyState
  study: ChapterStudy
  bookNames: BookNames
  events: ChapterStudyEvents
}) {
  const { study: strings } = useMessages()
  const sections = strings.sections
  const keyVerse = study.keyVerse
  return (
    <article className="pt-1 text-[15px] leading-6">
      <StudySectionLabel>{sections.summary}</StudySectionLabel>
      <ExpandableText text={study.summary} />
      <StudySectionLabel>{sections.context}</StudySectionLabel>
      <p className="whitespace-pre-line">{study.context}</p>
      {study.outline.length > 0 && (
        <>
          <StudySectionLabel>{sections.outline}</StudySectionLabel>
          <ul className="flex flex-col divide-y overflow-hidden rounded-xl border bg-card">
            {study.outline.map((section, index) => (
              // Why: two sections can share a range; their position tells them apart, and is what the event sends.
              <li key={index}>
                <button
                  type="button"
                  className="flex w-full items-center gap-3 px-4 py-3 text-left outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50 focus-visible:ring-inset"
                  onClick={() => {
                    events.handleOutlineSectionClick(index)
                  }}
                >
                  <span className="min-w-12 font-bold text-primary tabular-nums">{section.verses}</span>
                  <span className="min-w-0 flex-1">{section.title}</span>
                  <ChevronRight aria-hidden className="size-4 text-muted-foreground" />
                </button>
              </li>
            ))}
          </ul>
        </>
      )}
      {study.peopleAndPlaces.length > 0 && (
        <>
          <StudySectionLabel>{sections.peopleAndPlaces}</StudySectionLabel>
          <ul className="flex flex-wrap gap-2">
            {study.peopleAndPlaces.map((name, index) => (
              <li key={index} className={chipClass}>
                {name}
              </li>
            ))}
          </ul>
        </>
      )}
      {keyVerse && (
        <>
          <StudySectionLabel>{keyVerseLabel(state, keyVerse, strings)}</StudySectionLabel>
          <figure className="rounded-xl border bg-card p-4">
            {keyVerse.text && <blockquote className="font-serif text-[17px] leading-[26px] italic">{keyVerse.text}</blockquote>}
            <figcaption className="mt-2 text-[13px] leading-5 text-muted-foreground">
              {keyVerseCaption(state, keyVerse, bookNames, strings)}
            </figcaption>
            <Button
              variant="outline"
              size="sm"
              className="mt-3"
              onClick={() => {
                events.handleShareKeyVerseClick()
              }}
            >
              <Share2 aria-hidden />
              {strings.share}
            </Button>
          </figure>
        </>
      )}
      {study.crossReferences.length > 0 && (
        <>
          <StudySectionLabel>{sections.crossReferences}</StudySectionLabel>
          <ul className="flex flex-wrap gap-2">
            {study.crossReferences.map((reference, index) => (
              <li key={index}>
                <button
                  type="button"
                  className={`${chipClass} text-primary hover:bg-accent`}
                  onClick={() => {
                    events.handleCrossReferenceClick(index)
                  }}
                >
                  {verseReference(reference.bookId, reference.chapterNumber, reference.verses, bookNames)}
                </button>
              </li>
            ))}
          </ul>
        </>
      )}
      {study.reflectionQuestions.length > 0 && (
        <>
          <StudySectionLabel>{sections.reflection}</StudySectionLabel>
          <ul className="flex flex-col gap-2">
            {study.reflectionQuestions.map((question, index) => (
              <li key={index} className="flex gap-2.5 rounded-xl border bg-card p-4">
                <CircleHelp aria-hidden className="mt-[3px] size-4.5 shrink-0 text-primary" />
                {question}
              </li>
            ))}
          </ul>
        </>
      )}
      <AiDisclaimer />
    </article>
  )
}

function ChapterStudyBody({
  state,
  bookNames,
  events,
}: {
  state: ChapterStudyState
  bookNames: BookNames
  events: ChapterStudyEvents
}) {
  const { study: strings } = useMessages()
  const chapter = studiedChapter(state, bookNames)
  if (state.content === 'not_generated' && state.hero) {
    return (
      <StudyHeroState
        hero={state.hero}
        title={strings.chapterHeroTitle}
        hints={strings.chapterHints}
        onClick={() => {
          events.handleGenerateClick()
        }}
      />
    )
  }
  if (state.content === 'generating') {
    return (
      <StudyGeneratingState
        subtitle={strings.chapterGeneratingSubtitle(chapter)}
        phases={chapterPhases(chapter, strings)}
        currentPhaseIndex={state.currentPhaseIndex}
      />
    )
  }
  if (state.content === 'failed') {
    return (
      <StudyErrorState
        isOffline={state.isOffline}
        onRetry={() => {
          events.handleRetryClick()
        }}
      />
    )
  }
  if (state.content === 'loaded' && state.study) {
    return <ChapterStudyLoaded state={state} study={state.study} bookNames={bookNames} events={events} />
  }
  return <ChapterStudySkeleton />
}

/**
 * A chapter's AI study, inside the app's frame: before it exists, a hero with the free quota or Pro badge and its
 * lock; while the AI writes it, each phase; a failed generation with a retry; then its summary, context, outline (back
 * to the reader at those verses), people and places, key verse with sharing, cross references (the reader at them),
 * reflection questions and the AI disclaimer. The heading's chat button asks the AI about the chapter once the study
 * is there.
 */
export function ChapterStudyContent({
  state,
  bookNames,
  events,
  onBack,
}: {
  /** null until the presenter's first state, when the page shows the open study's shapes. */
  state: ChapterStudyState | null
  bookNames: BookNames
  /** null until the presenter exists, when there is nothing to send events to. */
  events: ChapterStudyEvents | null
  onBack: () => void
}) {
  const { study: strings } = useMessages()
  const once = useOnce()
  return (
    <StudyPage
      title={strings.chapterTitle}
      subtitle={state && studiedChapter(state, bookNames)}
      onBack={() => {
        once(onBack)
      }}
      action={
        state?.content === 'loaded' && (
          <Button
            variant="outline"
            onClick={() => {
              events?.handleAskAiClick()
            }}
          >
            <MessageCircle aria-hidden />
            {strings.chat}
          </Button>
        )
      }
    >
      {state && events ? (
        <ChapterStudyBody state={state} bookNames={bookNames} events={events} />
      ) : (
        <ChapterStudySkeleton />
      )}
    </StudyPage>
  )
}
