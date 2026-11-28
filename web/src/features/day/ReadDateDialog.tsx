import { useEffect, useId, useState } from 'react'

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
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { useMessages } from '@/i18n/I18nProvider'
import { parsePlanDate } from '@/lib/format'
import { parseTimeInput, timeInputValue } from './format'
import type { DayDatePicker, DayEvents } from './model'

interface Props {
  datePicker: DayDatePicker
  events: DayEvents
}

/*
 * Why: the ViewModel edits the completed date in two steps, the date and then the time, each a picker on the other
 * UIs. The browser's native date and time inputs are one form here, so Done sends both steps together.
 */
function ReadDateForm({ datePicker, events }: Props) {
  const { day: strings } = useMessages()
  const dateId = useId()
  const timeId = useId()
  const [date, setDate] = useState(datePicker.initialDate)
  const [time, setTime] = useState(timeInputValue(datePicker.initialHour, datePicker.initialMinute))
  // Why: ISO dates compare as text; typing can still reach a later day than the input's max allows picking.
  const isDateValid = parsePlanDate(date) !== null && date <= datePicker.latestSelectableDate
  const parsedTime = parseTimeInput(time)

  return (
    <form
      className="flex flex-col gap-4"
      onSubmit={(event) => {
        event.preventDefault()
        if (!isDateValid || !parsedTime) return
        events.handleEditReadDate(date, parsedTime.hour, parsedTime.minute)
      }}
    >
      <div className="flex flex-col gap-2">
        <label htmlFor={dateId} className="text-sm font-medium">
          {strings.completedDate}
        </label>
        <Input
          id={dateId}
          type="date"
          required
          value={date}
          max={datePicker.latestSelectableDate}
          aria-invalid={!isDateValid}
          onChange={(event) => {
            setDate(event.target.value)
          }}
        />
      </div>
      <div className="flex flex-col gap-2">
        <label htmlFor={timeId} className="text-sm font-medium">
          {strings.selectTime}
        </label>
        <Input
          id={timeId}
          type="time"
          required
          value={time}
          aria-invalid={!parsedTime}
          onChange={(event) => {
            setTime(event.target.value)
          }}
        />
      </div>
      <DialogFooter>
        <Button
          type="button"
          variant="outline"
          onClick={() => {
            events.handleDismissPicker()
          }}
        >
          {strings.cancel}
        </Button>
        <Button type="submit" disabled={!isDateValid || !parsedTime}>
          {strings.done}
        </Button>
      </DialogFooter>
    </form>
  )
}

/**
 * The completed date editor, open while the ViewModel shows its picker and the day is the top screen; Escape or a click
 * outside dismisses it.
 */
export function ReadDateDialog({ datePicker, events }: Props) {
  const { day: strings } = useMessages()
  const isTop = useIsTopScreen()
  const isPickerVisible = datePicker.visiblePicker != null
  const isOpen = isPickerVisible && isTop
  // Why: Radix portals the dialog out of the hidden screen, so a screen pushed over the day dismisses the picker.
  useEffect(() => {
    if (!isTop && isPickerVisible) events.handleDismissPicker()
  }, [isTop, isPickerVisible, events])
  return (
    <Dialog
      open={isOpen}
      onOpenChange={(open) => {
        if (!open) events.handleDismissPicker()
      }}
    >
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{strings.editCompletedDate}</DialogTitle>
          <DialogDescription className="sr-only">
            {strings.completedDate}, {strings.selectTime}
          </DialogDescription>
        </DialogHeader>
        {isOpen && <ReadDateForm datePicker={datePicker} events={events} />}
      </DialogContent>
    </Dialog>
  )
}
