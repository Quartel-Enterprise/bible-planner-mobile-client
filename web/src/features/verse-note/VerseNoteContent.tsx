import { Trash2 } from 'lucide-react'
import { useId, useMemo, useState } from 'react'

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
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Textarea } from '@/components/ui/textarea'
import { useNotesField } from '@/features/day/useNotesField'
import { useMessages } from '@/i18n/I18nProvider'
import { bookName } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import type { BookNames, VerseNoteEvents, VerseNoteState } from './model'

function DeleteConfirmation({
  reference,
  isOpen,
  events,
  answer,
}: {
  reference: string
  isOpen: boolean
  events: VerseNoteEvents
  answer: (action: () => void) => void
}) {
  const strings = useMessages().verseNote
  return (
    <AlertDialog
      open={isOpen}
      onOpenChange={(open) => {
        if (!open) events.handleDeleteCancel()
      }}
    >
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{strings.deleteTitle(reference)}</AlertDialogTitle>
          <AlertDialogDescription>{strings.deleteBody}</AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel
            onClick={(event) => {
              event.preventDefault()
              events.handleDeleteCancel()
            }}
          >
            {strings.cancel}
          </AlertDialogCancel>
          <AlertDialogAction
            className="bg-destructive text-white hover:bg-destructive/90"
            onClick={(event) => {
              event.preventDefault()
              answer(() => {
                events.handleDeleteConfirm()
              })
            }}
          >
            {strings.deleteConfirm}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}

/*
 * Why: the verse note editor, a dialog route over the reader or the annotations, like the other UIs' sheet: the passage
 * and its text, the editor, and the buttons to save or delete the note. It stays open until its ViewModel pops it from
 * the shared back stack, after the note is saved or deleted or on dismiss, so its buttons, Escape and a click outside
 * only send events, the first of those once: a second one before the stack pops would pop the screen below too. The
 * field keeps what the user types and skips the state's echoes of it, so a note that loads late never overwrites it.
 */
export function VerseNoteContent({
  state,
  bookNames,
  events,
}: {
  state: VerseNoteState
  bookNames: BookNames
  events: VerseNoteEvents
}) {
  const strings = useMessages().verseNote
  const isTop = useIsTopScreen()
  const fieldId = useId()
  const answer = useOnce()
  // Why: the answer is spent once Save is sent, so a removal asked meanwhile could never be confirmed.
  const [isSaveSent, setIsSaveSent] = useState(false)
  const notes = useMemo(() => ({ notes: state.text }), [state.text])
  const [text, setText] = useNotesField(notes, (next) => {
    events.handleTextChange(next)
  })
  const reference = `${bookName(state.bookId, bookNames)} ${String(state.chapterNumber)}:${state.verseNumbers}`
  const dismiss = () => {
    answer(() => {
      events.handleDismiss()
    })
  }
  return (
    <Dialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) dismiss()
      }}
    >
      <DialogContent className="max-h-[90svh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{state.isExisting ? strings.editTitle : strings.title}</DialogTitle>
          <DialogDescription className="font-medium text-foreground">{reference}</DialogDescription>
        </DialogHeader>
        {state.quote !== '' && (
          <blockquote className="line-clamp-3 border-l-2 pl-3 font-serif text-sm text-muted-foreground italic">
            {state.quote}
          </blockquote>
        )}
        <form
          id={fieldId}
          onSubmit={(event) => {
            event.preventDefault()
            if (!state.isSaveEnabled) return
            answer(() => {
              setIsSaveSent(true)
              events.handleSaveClick()
            })
          }}
        >
          <Textarea
            aria-label={state.isExisting ? strings.editTitle : strings.title}
            placeholder={strings.placeholder}
            value={text}
            autoFocus
            className="min-h-40"
            onChange={(event) => {
              setText(event.target.value)
            }}
          />
        </form>
        <DialogFooter className="sm:justify-between">
          {state.isExisting ? (
            <Button
              variant="ghost"
              className="text-destructive hover:text-destructive"
              disabled={isSaveSent}
              onClick={() => {
                events.handleDeleteClick()
              }}
            >
              <Trash2 aria-hidden />
              {strings.delete}
            </Button>
          ) : (
            <span aria-hidden />
          )}
          <div className="flex flex-col-reverse gap-2 sm:flex-row">
            <Button variant="outline" onClick={dismiss}>
              {strings.cancel}
            </Button>
            <Button type="submit" form={fieldId} disabled={!state.isSaveEnabled}>
              {strings.save}
            </Button>
          </div>
        </DialogFooter>
      </DialogContent>
      <DeleteConfirmation
        reference={reference}
        isOpen={isTop && state.isDeleteConfirmationVisible}
        events={events}
        answer={answer}
      />
    </Dialog>
  )
}
