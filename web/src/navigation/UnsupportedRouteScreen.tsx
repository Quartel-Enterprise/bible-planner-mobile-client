import { Construction } from 'lucide-react'
import { useRef } from 'react'

import { ScreenHeader } from '@/components/ScreenHeader'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'

/**
 * What a back stack entry the web doesn't draw yet shows (the reader, the chat, the daily study...), so a ViewModel
 * that navigates there never leaves the page blank, with a way back to the screen that opened it.
 */
export function UnsupportedRouteScreen({ onBack }: { onBack: () => void }) {
  const { unsupportedRoute: strings } = useMessages()
  // Why: the screen stays until the stack's new state renders, and a second click there would pop the one below too.
  const hasLeft = useRef(false)
  const leave = () => {
    if (hasLeft.current) return
    hasLeft.current = true
    onBack()
  }
  return (
    <>
      <ScreenHeader title={strings.title} backLabel={strings.back} onBack={leave} />
      <main className="mx-auto flex max-w-md flex-col items-center gap-3 px-4 py-16 text-center">
        <Construction aria-hidden className="size-10 text-muted-foreground" />
        <p className="text-muted-foreground">{strings.message}</p>
        <Button variant="outline" onClick={leave}>
          {strings.back}
        </Button>
      </main>
    </>
  )
}
