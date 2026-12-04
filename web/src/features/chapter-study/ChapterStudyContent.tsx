import { ChevronRight, MessageCircle, Share2 } from 'lucide-react'

import { LoadingState } from '@/components/LoadingState'
import { ScreenHeader } from '@/components/ScreenHeader'
import { Button } from '@/components/ui/button'
import { StudyErrorState, StudyGeneratingState, StudyHeroState } from '@/features/study/StudyStates'
import { AiDisclaimer, ExpandableText, StudySectionLabel } from '@/features/study/StudyParts'
import { useMessages } from '@/i18n/I18nProvider'
import { verseReference } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { chapterPhases, keyVerseCaption, keyVerseLabel, studiedChapter } from './format'
import type { BookNames, ChapterStudy, ChapterStudyEvents, ChapterStudyState } from './model'

const chipClass =
  'rounded-2xl px-3 py-1.5 text-xs font-medium outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50'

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
    <article className="text-sm">
      <StudySectionLabel>{sections.summary}</StudySectionLabel>
      <ExpandableText text={study.summary} />
      <StudySectionLabel>{sections.context}</StudySectionLabel>
      <p className="whitespace-pre-line">{study.context}</p>
      {study.outline.length > 0 && (
        <>
          <StudySectionLabel>{sections.outline}</StudySectionLabel>
          <ul className="flex flex-col gap-1.5">
            {study.outline.map((section, index) => (
              // Why: two sections can share a range; their position tells them apart, and is what the event sends.
              <li key={index}>
                <button
                  type="button"
                  className="flex w-full items-center gap-3 rounded-xl border bg-card px-3.5 py-2.5 text-left outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
                  onClick={() => {
                    events.handleOutlineSectionClick(index)
                  }}
                >
                  <span className="min-w-10 text-xs font-bold text-primary">{section.verses}</span>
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
          <ul className="flex flex-wrap gap-1.5">
            {study.peopleAndPlaces.map((name, index) => (
              <li key={index} className={`${chipClass} bg-muted`}>
                {name}
              </li>
            ))}
          </ul>
        </>
      )}
      {keyVerse && (
        <>
          <StudySectionLabel>{keyVerseLabel(state, keyVerse, strings)}</StudySectionLabel>
          <figure className="rounded-2xl border bg-card px-4.5 py-4">
            {keyVerse.text && <blockquote className="font-serif text-base italic">{keyVerse.text}</blockquote>}
            <figcaption className="mt-2 text-xs font-semibold text-primary">
              {keyVerseCaption(state, keyVerse, bookNames, strings)}
            </figcaption>
            <Button
              variant="outline"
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
          <ul className="flex flex-wrap gap-1.5">
            {study.crossReferences.map((reference, index) => (
              <li key={index}>
                <button
                  type="button"
                  className={`${chipClass} bg-muted text-primary hover:bg-accent`}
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
          <ul className="flex flex-col gap-1.5">
            {study.reflectionQuestions.map((question, index) => (
              <li key={index} className="rounded-xl border bg-card px-3.5 py-3">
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
  return <LoadingState />
}

/**
 * A chapter's AI study: before it exists, a hero with the free quota or Pro badge and its lock; while the AI writes
 * it, each phase; a failed generation with a retry; then its summary, context, outline (back to the reader at those
 * verses), people and places, key verse with sharing, cross references (the reader at them), reflection questions and
 * the AI disclaimer. The header's chat button asks the AI about the chapter once the study is there.
 */
export function ChapterStudyContent({
  state,
  bookNames,
  events,
  onBack,
}: {
  state: ChapterStudyState
  bookNames: BookNames
  events: ChapterStudyEvents
  onBack: () => void
}) {
  const { study: strings } = useMessages()
  const once = useOnce()
  return (
    <>
      <ScreenHeader
        title={strings.chapterTitle}
        subtitle={studiedChapter(state, bookNames)}
        backLabel={strings.back}
        onBack={() => {
          once(onBack)
        }}
        actions={
          state.content === 'loaded' && (
            <Button
              variant="ghost"
              onClick={() => {
                events.handleAskAiClick()
              }}
            >
              <MessageCircle aria-hidden />
              {strings.chat}
            </Button>
          )
        }
      />
      <main className="mx-auto max-w-3xl px-4 py-4">
        <ChapterStudyBody state={state} bookNames={bookNames} events={events} />
      </main>
    </>
  )
}
