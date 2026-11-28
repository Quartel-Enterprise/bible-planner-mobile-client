import { useId, useState } from 'react'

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
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { useDismissWhenCovered } from '@/navigation/screenVisibility'
import { isSelectableDate } from './format'
import type { AnnotationsContent, AnnotationsEvents } from './model'

/*
 * Why: the other UIs pick the range on Material's date range picker; the browser's date inputs take its two ends here,
 * the end optional for a single day, and neither after today.
 */
function CustomRangeForm({ content, events }: { content: AnnotationsContent; events: AnnotationsEvents }) {
  const strings = useMessages().annotations
  const startId = useId()
  const endId = useId()
  const [start, setStart] = useState(content.customRangeStart ?? '')
  const [end, setEnd] = useState(content.customRangeEnd ?? '')
  const isStartValid = isSelectableDate(start, content.today)
  const isEndValid = end === '' || isSelectableDate(end, content.today)
  const canApply = isStartValid && isEndValid
  return (
    <form
      className="flex flex-col gap-4"
      onSubmit={(event) => {
        event.preventDefault()
        if (!canApply) return
        events.handleCustomRangeApply(start, end === '' ? null : end)
      }}
    >
      <div className="flex flex-col gap-2">
        <label htmlFor={startId} className="text-sm font-medium">
          {strings.rangeStart}
        </label>
        <Input
          id={startId}
          type="date"
          required
          value={start}
          max={content.today}
          aria-invalid={start !== '' && !isStartValid}
          onChange={(event) => {
            setStart(event.target.value)
          }}
        />
      </div>
      <div className="flex flex-col gap-2">
        <label htmlFor={endId} className="text-sm font-medium">
          {strings.rangeEnd}
        </label>
        <Input
          id={endId}
          type="date"
          value={end}
          max={content.today}
          aria-invalid={!isEndValid}
          onChange={(event) => {
            setEnd(event.target.value)
          }}
        />
      </div>
      <DialogFooter>
        <Button
          type="button"
          variant="outline"
          onClick={() => {
            events.handleCustomRangeDismiss()
          }}
        >
          {strings.cancel}
        </Button>
        <Button type="submit" disabled={!canApply}>
          {strings.apply}
        </Button>
      </DialogFooter>
    </form>
  )
}

/** The custom period's range picker, open while the ViewModel shows it; Escape or a click outside dismisses it. */
export function CustomRangeDialog({
  content,
  isOpen,
  events,
}: {
  content: AnnotationsContent
  isOpen: boolean
  events: AnnotationsEvents
}) {
  const strings = useMessages().annotations
  const dismiss = () => {
    events.handleCustomRangeDismiss()
  }
  const isShown = useDismissWhenCovered(isOpen, dismiss)
  // Why: the form stays mounted through the dialog's exit animation, and a new key on each opening starts it again from
  // the applied range.
  const [openingCount, setOpeningCount] = useState(0)
  const [wasShown, setWasShown] = useState(isShown)
  if (wasShown !== isShown) {
    setWasShown(isShown)
    if (isShown) setOpeningCount((count) => count + 1)
  }
  return (
    <Dialog
      open={isShown}
      onOpenChange={(open) => {
        if (!open) dismiss()
      }}
    >
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{strings.periods.custom}</DialogTitle>
          <DialogDescription className="sr-only">
            {strings.rangeStart}, {strings.rangeEnd}
          </DialogDescription>
        </DialogHeader>
        <CustomRangeForm key={openingCount} content={content} events={events} />
      </DialogContent>
    </Dialog>
  )
}

/*
 * Why: the confirmation the ViewModel opens from an item's menu. Its entry mounts once per removal, so useOnce keeps a
 * second answer (Escape after Remove) from cancelling a removal already confirmed.
 */
export function RemoveAnnotationDialog({ passage, events }: { passage: string; events: AnnotationsEvents }) {
  const strings = useMessages().annotations
  const answer = useOnce()
  const cancel = () => {
    answer(() => {
      events.handleRemoveCancel()
    })
  }
  const isShown = useDismissWhenCovered(true, cancel)
  return (
    <AlertDialog
      open={isShown}
      onOpenChange={(open) => {
        if (!open) cancel()
      }}
    >
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{strings.removeTitle(passage)}</AlertDialogTitle>
          <AlertDialogDescription>{strings.removeBody}</AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel
            onClick={(event) => {
              event.preventDefault()
              cancel()
            }}
          >
            {strings.cancel}
          </AlertDialogCancel>
          <AlertDialogAction
            className="bg-destructive text-white hover:bg-destructive/90"
            onClick={(event) => {
              event.preventDefault()
              answer(() => {
                events.handleRemoveConfirm()
              })
            }}
          >
            {strings.remove}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
