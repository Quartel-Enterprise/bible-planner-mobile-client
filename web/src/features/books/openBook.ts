import { createContext } from 'react'

/** The book the main screen shows beside the Books tab, and how to close it. */
export interface OpenBook {
  readonly bookId: string
  readonly close: () => void
}

/** The open book, null while none is: the Books tab marks its row and replaces it when another book is picked. */
export const OpenBookContext = createContext<OpenBook | null>(null)
