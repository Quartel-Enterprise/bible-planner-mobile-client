import {
  Banknote,
  Bitcoin,
  ChevronDown,
  ChevronRight,
  CircleCheck,
  CircleDollarSign,
  Copy,
  Diamond,
  ExternalLink,
  HandHeart,
  Heart,
  Link,
  QrCode,
  Triangle,
  Zap,
  type LucideIcon,
} from 'lucide-react'
import { useState, type ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { PromptDialog } from '@/components/PromptDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { DonationSectionKey, DonationTypeKey } from '@/i18n/messages'
import { labelOf } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import type { DonationEvents, DonationState } from './model'

/*
 * Why: each way to give's icon, in the primary color like every other icon of the app rather than in its brand's
 * (Bitcoin's orange, Tether's green), which the design system keeps out.
 */
const sectionIcons: Record<DonationSectionKey, LucideIcon> = {
  bitcoin: Bitcoin,
  usdt: CircleDollarSign,
  pix: Banknote,
  github: Heart,
}

const typeIcons: Partial<Record<DonationTypeKey, LucideIcon>> = {
  btc_onchain: Link,
  btc_lightning: Zap,
  usdt_erc20: Diamond,
  usdt_trc20: Triangle,
}

const rowClassName =
  'flex min-h-[52px] w-full items-center gap-3 px-4 py-2 text-left text-sm transition-colors outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50'

function MethodHeader({ section }: { section: DonationSectionKey }) {
  const { donation: strings } = useMessages()
  const Icon = sectionIcons[section]
  return (
    <>
      <Icon aria-hidden className="size-[18px] shrink-0 text-primary" />
      <span className="flex min-w-0 flex-1 flex-col">
        <span className="text-sm leading-5 font-medium">{strings.sections[section].title}</span>
        <span className="text-[13px] leading-[18px] text-muted-foreground">{strings.sections[section].description}</span>
      </span>
    </>
  )
}

/** Copies an address, resolving to whether the browser copied it; copyText, or a test's fake. */
export type CopyText = (text: string) => Promise<boolean>

interface CopyProps {
  state: DonationState
  events: DonationEvents
  /** The type the browser last copied, so a row says "copied" only after a real copy. */
  copiedType: string | null
  onCopy: (type: DonationTypeKey, address: string) => void
}

function CopyRow({ type, state, copiedType, onCopy }: CopyProps & { type: DonationTypeKey }) {
  const { donation: strings } = useMessages()
  const address = state.addresses.find((entry) => entry.type === type)?.address ?? ''
  const isCopied = state.copiedType === type && copiedType === type
  const Icon = typeIcons[type]
  return (
    <button
      type="button"
      title={strings.copyHint}
      className={cn(rowClassName, isCopied && 'bg-primary/10')}
      onClick={() => {
        onCopy(type, address)
      }}
    >
      {Icon ? (
        <Icon aria-hidden className="size-[18px] shrink-0 text-muted-foreground" />
      ) : (
        <span className="size-[18px]" />
      )}
      <span className="flex min-w-0 flex-1 flex-col">
        <span className="font-medium">{labelOf(strings.types, type)}</span>
        {isCopied ? (
          <span className="text-xs font-semibold text-primary">{strings.addressCopied}</span>
        ) : (
          <span className="truncate font-mono text-xs text-muted-foreground">{address}</span>
        )}
      </span>
      {isCopied ? (
        <CircleCheck aria-hidden className="size-4 shrink-0 text-primary" />
      ) : (
        <Copy aria-hidden className="size-4 shrink-0 text-muted-foreground" />
      )}
    </button>
  )
}

function ExpandableSection({
  section,
  isExpanded,
  onToggle,
  children,
}: {
  section: DonationSectionKey
  isExpanded: boolean
  onToggle: () => void
  children: ReactNode
}) {
  const contentId = `donation-${section}`
  return (
    <section className="overflow-hidden rounded-xl border">
      <button
        type="button"
        aria-expanded={isExpanded}
        aria-controls={contentId}
        className={rowClassName}
        onClick={onToggle}
      >
        <MethodHeader section={section} />
        <ChevronDown
          aria-hidden
          className={cn('size-4 shrink-0 text-muted-foreground transition-transform', isExpanded && 'rotate-180')}
        />
      </button>
      {isExpanded && (
        <div id={contentId} className="divide-y border-t">
          {children}
        </div>
      )}
    </section>
  )
}

function Section({ section, ...props }: CopyProps & { section: string }) {
  const { donation: strings } = useMessages()
  const { state, events } = props
  const copyRow = (type: DonationTypeKey) => <CopyRow type={type} {...props} />
  switch (section) {
    case 'bitcoin':
      return (
        <ExpandableSection
          section="bitcoin"
          isExpanded={state.isBitcoinExpanded}
          onToggle={() => {
            events.handleToggleBitcoin()
          }}
        >
          {copyRow('btc_onchain')}
          {copyRow('btc_lightning')}
        </ExpandableSection>
      )
    case 'usdt':
      return (
        <ExpandableSection
          section="usdt"
          isExpanded={state.isUsdtExpanded}
          onToggle={() => {
            events.handleToggleUsdt()
          }}
        >
          {copyRow('usdt_erc20')}
          {copyRow('usdt_trc20')}
        </ExpandableSection>
      )
    case 'pix':
      return (
        <ExpandableSection
          section="pix"
          isExpanded={state.isPixExpanded}
          onToggle={() => {
            events.handleTogglePix()
          }}
        >
          {copyRow('pix')}
          <button
            type="button"
            className={rowClassName}
            onClick={() => {
              events.handleOpenPixQr()
            }}
          >
            <QrCode aria-hidden className="size-[18px] shrink-0 text-muted-foreground" />
            <span className="flex-1 font-medium">{strings.pixQrCode}</span>
            <ChevronRight aria-hidden className="size-4 shrink-0 text-muted-foreground" />
          </button>
        </ExpandableSection>
      )
    case 'github':
      return (
        <section className="overflow-hidden rounded-xl border">
          <button
            type="button"
            className={rowClassName}
            onClick={() => {
              events.handleOpenGitHubSponsors()
            }}
          >
            <MethodHeader section="github" />
            <ExternalLink aria-hidden className="size-4 shrink-0 text-muted-foreground" />
          </button>
        </section>
      )
    default:
      // Why: a section Kotlin adds later stays out until it gets its own text and icon here.
      return null
  }
}

/*
 * Why: the ways to support the project, a dialog route. It stays open until its ViewModel pops it, so "Maybe later",
 * Escape and a click outside only send the dismiss event, once, since a second would pop the screen below.
 */
export function DonationContent({
  state,
  events,
  copy,
}: {
  state: DonationState | null
  events: DonationEvents
  copy: CopyText
}) {
  const { donation: strings } = useMessages()
  const once = useOnce()
  const [copiedType, setCopiedType] = useState<string | null>(null)
  /*
   * Why: the ViewModel marks a type copied (and tracks it) as soon as it is clicked, but the browser may refuse the
   * copy. The web copies within the click itself, as the clipboard wants a user gesture, and a row says "copied" only
   * once the copy succeeded. A click on the row already copied only clears the mark, as in the ViewModel.
   */
  const handleCopy = (type: DonationTypeKey, address: string) => {
    const isClearing = state?.copiedType === type
    events.handleCopy(type)
    setCopiedType(null)
    if (isClearing) return
    void copy(address).then((isCopied) => {
      if (isCopied) setCopiedType(type)
    })
  }
  const dismiss = () => {
    once(() => {
      events.handleDismiss()
    })
  }
  return (
    <PromptDialog
      icon={
        <span aria-hidden className="flex size-12 items-center justify-center rounded-2xl bg-muted text-primary">
          <HandHeart className="size-[22px]" />
        </span>
      }
      title={strings.title}
      description={strings.description}
      onDismiss={dismiss}
    >
      {state ? (
        state.sections.map((section) => (
          <Section
            key={section}
            section={section}
            state={state}
            events={events}
            copiedType={copiedType}
            onCopy={handleCopy}
          />
        ))
      ) : (
        <LoadingState />
      )}
      <Button variant="ghost" onClick={dismiss}>
        {strings.maybeLater}
      </Button>
    </PromptDialog>
  )
}
