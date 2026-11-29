import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { useOnce } from '@/lib/useOnce'
import { useIsTopScreen } from '@/navigation/screenVisibility'

/** One of the dialog's answers besides Cancel. */
export interface AlertDialogRouteAction {
  label: string
  /** Draws the answer in red, for one that deletes something. */
  isDestructive?: boolean
  onClick: () => void
}

interface Props {
  title: string
  message: string
  cancelLabel: string
  onCancel: () => void
  actions: readonly AlertDialogRouteAction[]
}

/*
 * Why: an alert dialog drawn as a route of the shared back stack with more than one answer besides Cancel (the custom
 * color removal's delete all and keep highlights); one with a single answer is a RouteAlertDialog. It stays open until its ViewModel pops it, so Escape, Cancel and the actions only send events, and
 * the actions keep the dialog from closing itself first. Only the first answer is sent: each pops the back stack when
 * it lands, so a second one (Escape after Delete) would pop the screen below too. It closes while a screen pushed over
 * it covers it, as every dialog entry does.
 */
export function AlertDialogRoute({ title, message, cancelLabel, onCancel, actions }: Props) {
  const answer = useOnce()
  const isTop = useIsTopScreen()
  const cancel = () => {
    answer(onCancel)
  }
  return (
    <AlertDialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) cancel()
      }}
    >
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          <AlertDialogDescription>{message}</AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel
            onClick={(event) => {
              event.preventDefault()
              cancel()
            }}
          >
            {cancelLabel}
          </AlertDialogCancel>
          {actions.map((action) => (
            <AlertDialogAction
              key={action.label}
              className={action.isDestructive ? 'bg-destructive text-white hover:bg-destructive/90' : undefined}
              onClick={(event) => {
                event.preventDefault()
                answer(action.onClick)
              }}
            >
              {action.label}
            </AlertDialogAction>
          ))}
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
