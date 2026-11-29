import { useEffect, useRef, useState } from 'react'

/** What a presenter's observe function returns: the shared library's JsWatch, or a test's fake. */
export interface Watch {
  cancel(): void
}

/** A presenter of the shared library: it owns one ViewModelHolder and clears it on dispose(). */
export interface Disposable {
  dispose(): void
}

/** How usePresenter keeps its presenter. */
export interface PresenterOptions {
  /**
   * For a presenter whose dispose() changes shared state (the verse selection panel's clears the selection, so the
   * panel opened on it would draw nothing): StrictMode's unmount and mount in development keeps the component's refs,
   * so the presenter it made is kept instead of disposed and made again, and a real unmount disposes it once the
   * current task's microtasks run, by when a StrictMode mount would have taken it back. Read once, on mount.
   */
  isLasting?: boolean
}

/**
 * Keeps one shared ViewModel, through its presenter, for the life of a screen and disposes it when the screen goes
 * away, which clears its ViewModelHolder and cancels its viewModelScope like Android does. It is created in an
 * effect, so StrictMode's mount, unmount and mount never leaves a disposed presenter behind.
 */
export function usePresenter<P extends Disposable>(create: () => P, options?: PresenterOptions): P | null {
  const [presenter, setPresenter] = useState<P | null>(null)
  // Why: the presenter belongs to the mount, so a new create function or option on a later render changes nothing.
  const createRef = useRef(create)
  const isLastingRef = useRef(options?.isLasting === true)
  const keptRef = useRef<{ presenter: P; isMounted: boolean } | null>(null)
  useEffect(() => {
    const isLasting = isLastingRef.current
    const kept = keptRef.current ?? { presenter: createRef.current(), isMounted: true }
    kept.isMounted = true
    if (isLasting) keptRef.current = kept
    setPresenter(kept.presenter)
    return () => {
      kept.isMounted = false
      setPresenter(null)
      if (!isLasting) {
        kept.presenter.dispose()
        return
      }
      queueMicrotask(() => {
        if (kept.isMounted) return
        kept.presenter.dispose()
        if (keptRef.current === kept) keptRef.current = null
      })
    }
  }, [])
  return presenter
}

/**
 * Mirrors one of a presenter's flows into React state: null until its first value. The watch is cancelled when the
 * presenter changes or the screen goes away.
 */
export function useWatch<P, S>(
  presenter: P | null,
  observe: (presenter: P, onChange: (value: S) => void) => Watch,
): S | null {
  const [value, setValue] = useState<S | null>(null)
  // Why: observe only picks which flow to watch, so an inline arrow function doesn't restart the watch each render.
  const observeRef = useRef(observe)
  useEffect(() => {
    if (!presenter) return
    const watch = observeRef.current(presenter, (next) => {
      setValue(() => next)
    })
    return () => {
      watch.cancel()
      setValue(null)
    }
  }, [presenter])
  return value
}

/**
 * Runs onAction for each one-off action a presenter's flow emits (a scroll to the top, a snackbar's message), from the
 * presenter's creation until it changes or the screen goes away. An action may carry a value, which onAction receives.
 * The latest onAction runs, so an inline arrow function is fine.
 */
export function useAction<P, A = void>(
  presenter: P | null,
  observe: (presenter: P, onAction: (action: A) => void) => Watch,
  onAction: (action: NoInfer<A>) => void,
): void {
  const observeRef = useRef(observe)
  const onActionRef = useRef(onAction)
  useEffect(() => {
    onActionRef.current = onAction
  })
  useEffect(() => {
    if (!presenter) return
    const watch = observeRef.current(presenter, (action) => {
      onActionRef.current(action)
    })
    return () => {
      watch.cancel()
    }
  }, [presenter])
}
