import { Check, LoaderCircle } from 'lucide-react'
import { useCallback, useRef, type ReactNode, type RefObject } from 'react'

import { Button } from '@/components/ui/button'
import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'

/** What the dialog shows while its ViewModel works, instead of its question. */
export interface AccountDialogProgress {
  text: string
  /** Done: a check instead of the spinner, for the moment before the route closes. */
  isDone: boolean
}

interface Props {
  title: string
  description?: ReactNode
  /** The decorative icon above the title. */
  icon?: ReactNode
  /** While set, the dialog shows this progress and no actions, and ignores Escape. */
  progress?: AccountDialogProgress | null
  cancelLabel: string
  confirmLabel: string
  onCancel: () => void
  onConfirm: () => void
  /** What Escape sends; the cancel button's event when the ViewModel doesn't tell them apart. */
  onDismiss?: () => void
  isDestructive?: boolean
  isConfirmEnabled?: boolean
  /** A new value lets the dialog answer again, as when the ViewModel asks again after a failure. */
  answerKey?: unknown
  /** The element focused when the dialog opens (a text field); Cancel otherwise. */
  initialFocus?: RefObject<HTMLElement | null>
  /** What goes between the description and the actions: a field, a list of consequences. */
  children?: ReactNode
}

const NOT_ANSWERED = Symbol('not answered')

/*
 * Why: each answer pops the back stack or starts the ViewModel's work, so only the first is sent (Escape after Confirm
 * would pop the screen below too) until answerKey changes, when the ViewModel asks again.
 */
function useAnswer(answerKey: unknown): (action: () => void) => void {
  const answeredKey = useRef<unknown>(NOT_ANSWERED)
  return useCallback(
    (action: () => void) => {
      if (Object.is(answeredKey.current, answerKey)) return
      answeredKey.current = answerKey
      action()
    },
    [answerKey],
  )
}

function ProgressContent({ title, progress }: { title: string; progress: AccountDialogProgress }) {
  return (
    <div className="flex flex-col items-center gap-4 py-2 text-center">
      {progress.isDone ? (
        <Check aria-hidden className="size-11 text-destructive" />
      ) : (
        <LoaderCircle aria-hidden className="size-11 animate-spin text-primary" />
      )}
      <AlertDialogTitle className="sr-only">{title}</AlertDialogTitle>
      <AlertDialogDescription role="status" className="text-foreground">
        {progress.text}
      </AlertDialogDescription>
    </div>
  )
}

/*
 * Why: the account routes' alert dialogs (sign out, delete all progress, delete account, the rename and name fields):
 * each stays open until its ViewModel pops it from the shared back stack, so Escape and the buttons only send events,
 * and while the ViewModel works the dialog shows its progress, as the other UIs' progress dialogs do. The actions sit
 * in a form, so Enter in a field confirms. Closed while a screen pushed over it covers it, as every dialog entry is.
 */
export function AccountAlertDialog({
  title,
  description,
  icon,
  progress,
  cancelLabel,
  confirmLabel,
  onCancel,
  onConfirm,
  onDismiss = onCancel,
  isDestructive = false,
  isConfirmEnabled = true,
  answerKey,
  initialFocus,
  children,
}: Props) {
  const answer = useAnswer(answerKey)
  const isTop = useIsTopScreen()
  return (
    <AlertDialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open && !progress) answer(onDismiss)
      }}
    >
      <AlertDialogContent
        className="max-h-[85svh] overflow-y-auto"
        onOpenAutoFocus={(event) => {
          const target = initialFocus?.current
          if (!target) return
          event.preventDefault()
          target.focus()
        }}
      >
        {progress ? (
          <ProgressContent title={title} progress={progress} />
        ) : (
          <form
            className="flex flex-col gap-4"
            onSubmit={(event) => {
              event.preventDefault()
              if (isConfirmEnabled) answer(onConfirm)
            }}
          >
            <AlertDialogHeader className={cn(icon && 'items-center text-center sm:items-center sm:text-center')}>
              {icon}
              <AlertDialogTitle>{title}</AlertDialogTitle>
              {description && <AlertDialogDescription>{description}</AlertDialogDescription>}
            </AlertDialogHeader>
            {children}
            <AlertDialogFooter>
              <AlertDialogCancel
                type="button"
                onClick={(event) => {
                  event.preventDefault()
                  answer(onCancel)
                }}
              >
                {cancelLabel}
              </AlertDialogCancel>
              <Button
                type="submit"
                disabled={!isConfirmEnabled}
                className={cn(isDestructive && 'bg-destructive text-white hover:bg-destructive/90')}
              >
                {confirmLabel}
              </Button>
            </AlertDialogFooter>
          </form>
        )}
      </AlertDialogContent>
    </AlertDialog>
  )
}
