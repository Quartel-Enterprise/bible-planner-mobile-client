import { useEffect, useState } from 'react'

import { renderCardPng, type CardContent } from './shareCard'

interface DrawnCard {
  readonly content: CardContent
  /** The PNG, or null when drawing it failed. */
  readonly imageBytes: Int8Array | null
}

interface Waiter {
  resolve: (imageBytes: Int8Array) => void
  reject: (error: Error) => void
}

/*
 * Why: Safari only opens the share sheet while the click that asked for it is still running, and drawing the card (its
 * fonts, the logo, then toBlob) takes longer than that. So the card's PNG is drawn ahead, each time the card changes,
 * and the click shares the one already drawn. One drawing runs at a time: a change made meanwhile (a slider dragged)
 * is drawn once that one ends, skipping the ones in between, and a PNG drawn for a card that has since changed is
 * never handed out.
 */
export class CardPngPreparer {
  private wanted: CardContent | null = null
  private drawn: DrawnCard | null = null
  private isDrawing = false
  private waiters: Waiter[] = []

  constructor(private readonly render: (content: CardContent) => Promise<Int8Array>) {}

  /** The card to draw next, null while there is none (the passage still loading). */
  update(content: CardContent | null): void {
    this.wanted = content
    this.pump()
  }

  /** The current card's PNG when it is drawn already, for a click to share right away. */
  ready(): Int8Array | null {
    const drawn = this.drawn
    return drawn !== null && drawn.content === this.wanted ? drawn.imageBytes : null
  }

  /** Resolves with the current card's PNG once it is drawn, drawing it again if the last try failed. */
  next(): Promise<Int8Array> {
    const imageBytes = this.ready()
    if (imageBytes !== null) return Promise.resolve(imageBytes)
    if (this.drawn?.content === this.wanted) this.drawn = null
    return new Promise((resolve, reject) => {
      this.waiters.push({ resolve, reject })
      this.pump()
    })
  }

  private pump(): void {
    const target = this.wanted
    if (this.isDrawing || target === null) return
    if (this.drawn?.content === target) {
      this.settle(this.drawn)
      return
    }
    this.isDrawing = true
    void this.render(target)
      .then(
        (imageBytes) => imageBytes,
        (error: unknown) => {
          console.error('Drawing the card failed', error)
          return null
        },
      )
      .then((imageBytes) => {
        this.isDrawing = false
        this.drawn = { content: target, imageBytes }
        this.pump()
      })
  }

  private settle(drawn: DrawnCard): void {
    const waiters = this.waiters
    this.waiters = []
    for (const waiter of waiters) {
      if (drawn.imageBytes !== null) waiter.resolve(drawn.imageBytes)
      else waiter.reject(new Error('The card could not be drawn'))
    }
  }
}

/** Keeps the PNG of content drawn ahead of the share and save clicks (see CardPngPreparer). */
export function useCardPng(content: CardContent | null): CardPngPreparer {
  const [preparer] = useState(() => new CardPngPreparer(renderCardPng))
  useEffect(() => {
    preparer.update(content)
  }, [preparer, content])
  return preparer
}
