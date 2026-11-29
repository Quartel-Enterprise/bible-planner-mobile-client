import { useEffect, useRef, type ReactNode } from 'react'

interface PhotoPicker {
  /** Opens the browser's file chooser; call it from the click itself, since browsers open it only for one. */
  open: () => void
  /** The hidden file input, to render inside the dialog that picks. */
  input: ReactNode
}

/*
 * Why: the web's gallery picker, the browser's file chooser for images (the other UIs' photo picker). The camera is
 * left out, as the shared state says for the web. The input is cleared after each pick, so picking the same file
 * again after a refused one still reports it.
 */
export function usePhotoPicker(onPicked: (file: File) => void): PhotoPicker {
  const inputRef = useRef<HTMLInputElement>(null)
  const onPickedRef = useRef(onPicked)
  useEffect(() => {
    onPickedRef.current = onPicked
  })
  return {
    open: () => {
      inputRef.current?.click()
    },
    input: (
      <input
        ref={inputRef}
        type="file"
        accept="image/*"
        hidden
        onChange={(event) => {
          const file = event.currentTarget.files?.[0]
          event.currentTarget.value = ''
          if (file) onPickedRef.current(file)
        }}
      />
    ),
  }
}
