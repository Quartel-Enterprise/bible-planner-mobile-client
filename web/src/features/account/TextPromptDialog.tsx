import { useId, useRef, useState } from 'react'

import { Input } from '@/components/ui/input'
import { AccountAlertDialog } from './AccountAlertDialog'

interface Props {
  title: string
  description?: string
  label: string
  initialValue: string
  maxLength?: number
  saveLabel: string
  cancelLabel: string
  onSave: (value: string) => void
  onCancel: () => void
}

/*
 * Why: the other UIs' alert dialog with a text field (rename a device, the profile's name): the field keeps what the
 * user types, starting from the current value, and Save is off while it is blank. The ViewModel trims the value and
 * closes the route, without saving when nothing changed.
 */
export function TextPromptDialog({
  title,
  description,
  label,
  initialValue,
  maxLength,
  saveLabel,
  cancelLabel,
  onSave,
  onCancel,
}: Props) {
  const [value, setValue] = useState(initialValue)
  const inputId = useId()
  const inputRef = useRef<HTMLInputElement>(null)
  return (
    <AccountAlertDialog
      title={title}
      description={description}
      cancelLabel={cancelLabel}
      confirmLabel={saveLabel}
      isConfirmEnabled={value.trim() !== ''}
      initialFocus={inputRef}
      onCancel={onCancel}
      onConfirm={() => {
        onSave(value)
      }}
    >
      <div className="flex flex-col gap-2">
        <label htmlFor={inputId} className="text-sm font-medium">
          {label}
        </label>
        <Input
          ref={inputRef}
          id={inputId}
          value={value}
          maxLength={maxLength}
          placeholder={label}
          autoComplete="off"
          onChange={(event) => {
            setValue(event.target.value)
          }}
        />
      </div>
    </AccountAlertDialog>
  )
}
