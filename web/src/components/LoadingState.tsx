import { useMessages } from '@/i18n/I18nProvider'

/** What a screen shows until its presenter's first state, announced as a status. */
export function LoadingState() {
  const strings = useMessages()
  return (
    <p role="status" className="py-12 text-center text-sm text-muted-foreground">
      {strings.loading}
    </p>
  )
}
