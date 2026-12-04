import { useMessages } from '@/i18n/I18nProvider'

/**
 * What a screen shows until its presenter's first state, announced as a status. A screen that draws skeletons in the
 * meantime keeps it for screen readers only, since the skeletons are only shapes.
 */
export function LoadingState({ isVisuallyHidden = false }: { isVisuallyHidden?: boolean }) {
  const strings = useMessages()
  return (
    <p role="status" className={isVisuallyHidden ? 'sr-only' : 'py-12 text-center text-sm text-muted-foreground'}>
      {strings.loading}
    </p>
  )
}
