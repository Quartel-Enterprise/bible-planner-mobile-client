import { useId, useState } from 'react'

import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { useMessages } from '@/i18n/I18nProvider'
import { parsePlanDate } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { useIsTopScreen } from '@/navigation/screenVisibility'

/** The shape of the shared library's JsEditPlanStartDate. */
export interface EditPlanStartDate {
  /** An ISO date: the stored start date, or today when the plan has none. */
  readonly initialDate: string
}

/** The events the dialog sends: EditPlanStartDatePresenter's handle methods, or a test's fake. */
export interface EditPlanStartDateEvents {
  handleDateSelected(date: string): void
  handleDismiss(): void
}

function StartDateForm({
  initialDate,
  onSave,
  onCancel,
}: {
  initialDate: string
  onSave: (date: string) => void
  onCancel: () => void
}) {
  const strings = useMessages().editPlanStartDate
  const dateId = useId()
  const [date, setDate] = useState(initialDate)
  /*
   * Why: the presenter ignores a day the calendar lacks ("2026-02-31", typed where the browser has no date picker), and
   * the dialog sends only its first answer, so saving one would leave the dialog stuck.
   */
  const isDateValid = parsePlanDate(date)?.toISOString().startsWith(date) === true
  return (
    <form
      className="flex flex-col gap-4"
      onSubmit={(event) => {
        event.preventDefault()
        if (isDateValid) onSave(date)
      }}
    >
      <label htmlFor={dateId} className="sr-only">
        {strings.title}
      </label>
      <Input
        id={dateId}
        type="date"
        required
        value={date}
        aria-invalid={!isDateValid}
        onChange={(event) => {
          setDate(event.target.value)
        }}
      />
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          {strings.cancel}
        </Button>
        <Button type="submit" disabled={!isDateValid}>
          {strings.ok}
        </Button>
      </DialogFooter>
    </form>
  )
}

/*
 * Why: a dialog route, the web's take on the date picker dialog of the other UIs, with the browser's date input. It
 * stays open until the ViewModel pops it, after saving the date or on dismiss, so only the first answer is sent: a
 * second (Escape after OK) would pop the screen below too. Nothing shows while the stored date loads.
 */
export function EditPlanStartDateContent({
  state,
  events,
}: {
  state: EditPlanStartDate | null
  events: EditPlanStartDateEvents
}) {
  const strings = useMessages().editPlanStartDate
  const once = useOnce()
  // Why: it stays mounted while a screen pushed over it covers it, so it closes until that screen pops.
  const isTop = useIsTopScreen()
  const dismiss = () => {
    once(() => {
      events.handleDismiss()
    })
  }
  return (
    <Dialog
      open={state !== null && isTop}
      onOpenChange={(open) => {
        if (!open) dismiss()
      }}
    >
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{strings.title}</DialogTitle>
          <DialogDescription className="sr-only">{strings.title}</DialogDescription>
        </DialogHeader>
        {state && (
          <StartDateForm
            initialDate={state.initialDate}
            onSave={(date) => {
              once(() => {
                events.handleDateSelected(date)
              })
            }}
            onCancel={dismiss}
          />
        )}
      </DialogContent>
    </Dialog>
  )
}
