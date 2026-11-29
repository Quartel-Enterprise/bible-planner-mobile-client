import { ChatPresenter, type JsChatRoute, type JsChatState } from 'bibleplanner-shared'
import { useState } from 'react'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { LoadingState } from '@/components/LoadingState'
import { useOnce } from '@/lib/useOnce'
import { ChatContent } from './ChatContent'

interface Props {
  route: JsChatRoute
  /** Pops the shared back stack, as the Compose entry's back button does. */
  onBack: () => void
}

/** The AI study chat route over the shared ChatViewModel, through its presenter. */
export function ChatScreen({ route, onBack }: Props) {
  const presenter = usePresenter(() => new ChatPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsChatState) => void) => p.observeState(onChange))
  const [scrollRequests, setScrollRequests] = useState(0)
  const leaveOnce = useOnce()
  useAction(
    presenter,
    (p, onScroll) => p.observeScrollToBottom(onScroll),
    () => {
      setScrollRequests((count) => count + 1)
    },
  )
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return <LoadingState />
  return (
    <ChatContent
      state={state}
      events={presenter}
      scrollRequests={scrollRequests}
      onBack={() => {
        leaveOnce(onBack)
      }}
    />
  )
}
