/** A failure the dialog stays open after, announced at once, as the other UIs' snackbar over the dialog. */
export function ErrorNotice({ text }: { text: string }) {
  return (
    <p role="alert" className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
      {text}
    </p>
  )
}
