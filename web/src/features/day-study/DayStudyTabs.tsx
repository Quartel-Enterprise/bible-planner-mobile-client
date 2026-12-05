import { ArrowRight, CircleCheck, CircleHelp, MessageCircle, ScrollText, Zap } from 'lucide-react'
import type { ReactNode } from 'react'

import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { AiDisclaimer, ExpandableText, StudySectionLabel, StudyTopicCard } from '@/features/study/StudyParts'
import { useMessages } from '@/i18n/I18nProvider'
import type { DayStudy, DayStudyEvents } from './model'

function TabHeading({ icon, children }: { icon: ReactNode; children: ReactNode }) {
  return (
    <h2 className="mb-3 flex items-center gap-2 text-base font-semibold [&_svg]:size-5 [&_svg]:text-primary">
      {icon}
      {children}
    </h2>
  )
}

function SummaryTab({ study }: { study: DayStudy }) {
  const { study: strings } = useMessages()
  return (
    <>
      <ExpandableText text={study.overview} className="text-[15px] leading-6" />
      <StudySectionLabel>{strings.byChapter}</StudySectionLabel>
      <div className="flex flex-col gap-2">
        {study.chapterSummaries.map((summary, index) => (
          <StudyTopicCard key={index} topic={summary} defaultOpen={index === 0} />
        ))}
      </div>
      <section className="mt-4 rounded-xl border bg-card p-4">
        <h3 className="mb-2.5 text-[15px] leading-6 font-bold">{strings.takeaways}</h3>
        <ul className="flex flex-col gap-2 text-[15px] leading-6">
          {study.takeaways.map((takeaway, index) => (
            <li key={index} className="flex gap-2.5">
              <CircleCheck aria-hidden className="mt-[3px] size-4.5 shrink-0 text-primary" />
              {takeaway}
            </li>
          ))}
        </ul>
      </section>
    </>
  )
}

function ContextTab({ study }: { study: DayStudy }) {
  const { study: strings } = useMessages()
  return (
    <>
      <TabHeading icon={<ScrollText aria-hidden />}>{strings.contextTitle}</TabHeading>
      <ExpandableText text={study.contextBody} className="text-[15px] leading-6" />
      {study.facts.length > 0 && (
        <dl className="mt-4 flex flex-col divide-y rounded-xl border bg-card px-4 text-[15px] leading-6">
          {study.facts.map((fact, index) => (
            <div key={index} className="flex gap-3 py-2.5">
              <dt className="min-w-16 shrink-0 font-bold text-primary">{fact.label}</dt>
              <dd className="min-w-0 flex-1">{fact.value}</dd>
            </div>
          ))}
        </dl>
      )}
    </>
  )
}

function QuestionsTab({ study, events }: { study: DayStudy; events: DayStudyEvents }) {
  const { study: strings } = useMessages()
  return (
    <>
      <TabHeading icon={<CircleHelp aria-hidden />}>{strings.questionsTitle}</TabHeading>
      <div className="flex flex-col gap-2">
        {study.questions.map((question, index) => (
          <StudyTopicCard key={index} topic={question} />
        ))}
      </div>
      {/* Why: the chat is what the questions lead to, so its card is the tonal surface, as the reader's study card. */}
      <button
        type="button"
        className="mt-4 flex w-full flex-col gap-3 rounded-xl border bg-primary/[0.06] p-4 text-left transition-colors outline-none hover:bg-primary/10 focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleAskAiClick()
        }}
      >
        <span className="flex items-center gap-2 text-[15px] leading-6 font-bold">
          <MessageCircle aria-hidden className="size-5 text-primary" />
          {strings.chatEntryTitle}
        </span>
        <span className="flex min-h-9 items-center gap-2 rounded-lg bg-background px-3.5 py-2 text-sm text-muted-foreground">
          <span className="min-w-0 flex-1 truncate">{strings.chatEntryPlaceholder(study.passageLabel)}</span>
          <ArrowRight aria-hidden className="size-5 text-primary" />
        </span>
        <span className="flex items-center gap-1.5 text-[13px] leading-5 text-muted-foreground">
          <Zap aria-hidden className="size-3.5" />
          {strings.chatEntryHint}
        </span>
      </button>
    </>
  )
}

/** The day study's summary, historical context and common questions (with the ask the AI entry), as tabs. */
export function DayStudyTabs({ study, events }: { study: DayStudy; events: DayStudyEvents }) {
  const { study: strings } = useMessages()
  const tabs = [
    { value: 'summary', label: strings.tabs.summary, content: <SummaryTab study={study} /> },
    { value: 'context', label: strings.tabs.context, content: <ContextTab study={study} /> },
    { value: 'questions', label: strings.tabs.questions, content: <QuestionsTab study={study} events={events} /> },
  ]
  return (
    <Tabs defaultValue="summary" className="gap-5">
      <TabsList className="w-full">
        {tabs.map((tab) => (
          <TabsTrigger key={tab.value} value={tab.value}>
            {tab.label}
          </TabsTrigger>
        ))}
      </TabsList>
      {tabs.map((tab) => (
        <TabsContent key={tab.value} value={tab.value}>
          {tab.content}
          <AiDisclaimer />
        </TabsContent>
      ))}
    </Tabs>
  )
}
