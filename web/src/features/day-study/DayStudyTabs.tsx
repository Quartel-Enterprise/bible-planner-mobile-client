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
      <ExpandableText text={study.overview} className="text-base" />
      <StudySectionLabel>{strings.byChapter}</StudySectionLabel>
      <div className="flex flex-col gap-2">
        {study.chapterSummaries.map((summary, index) => (
          <StudyTopicCard key={index} topic={summary} defaultOpen={index === 0} />
        ))}
      </div>
      <section className="mt-6 rounded-2xl bg-muted px-4.5 py-4">
        <h3 className="mb-2 text-sm font-medium">{strings.takeaways}</h3>
        <ul className="flex flex-col gap-2 text-sm">
          {study.takeaways.map((takeaway, index) => (
            <li key={index} className="flex gap-2.5">
              <CircleCheck aria-hidden className="mt-0.5 size-4.5 shrink-0 text-primary" />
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
      <ExpandableText text={study.contextBody} className="text-base" />
      {study.facts.length > 0 && (
        <dl className="mt-4 flex flex-col gap-2.5 rounded-2xl bg-muted px-4 py-3.5 text-sm">
          {study.facts.map((fact, index) => (
            <div key={index} className="flex gap-2">
              <dt className="min-w-16 text-xs font-bold text-primary">{fact.label}</dt>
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
      <button
        type="button"
        className="mt-5 flex w-full flex-col gap-2.5 rounded-2xl bg-primary/12 px-4 py-3.5 text-left outline-none hover:bg-primary/20 focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleAskAiClick()
        }}
      >
        <span className="flex items-center gap-2 text-sm font-semibold">
          <MessageCircle aria-hidden className="size-5" />
          {strings.chatEntryTitle}
        </span>
        <span className="flex items-center gap-2 rounded-xl bg-background px-3.5 py-2.5 text-sm text-muted-foreground">
          <span className="min-w-0 flex-1">{strings.chatEntryPlaceholder(study.passageLabel)}</span>
          <ArrowRight aria-hidden className="size-5 text-primary" />
        </span>
        <span className="flex items-center gap-1.5 text-xs">
          <Zap aria-hidden className="size-4" />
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
    <Tabs defaultValue="summary" className="gap-4">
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
