import { beforeEach, describe, expect, it, vi } from 'vitest'

import { messages } from '@/i18n/messages'
import { cardContent, type CardContent } from './shareCard'
import { aState } from './testData'
import { CardPngPreparer } from './useCardPng'

const strings = messages.en.shareVerse

function aCard(font = 'LORA'): CardContent {
  return cardContent(aState({ font }), strings)
}

/** A render whose drawings finish only when the test says so, in the order they started. */
function controlledRender() {
  const pending: { content: CardContent; resolve: (bytes: Int8Array) => void; reject: (error: Error) => void }[] = []
  const render = vi.fn(
    (content: CardContent) =>
      new Promise<Int8Array>((resolve, reject) => {
        pending.push({ content, resolve, reject })
      }),
  )
  return { render, pending }
}

async function flush() {
  for (let index = 0; index < 5; index++) await Promise.resolve()
}

beforeEach(() => {
  vi.spyOn(console, 'error').mockImplementation(() => undefined)
})

describe('CardPngPreparer', () => {
  it('draws the card ahead and hands out its PNG right away', async () => {
    const { render, pending } = controlledRender()
    const preparer = new CardPngPreparer(render)
    const card = aCard()

    preparer.update(card)
    expect(preparer.ready()).toBeNull()
    pending[0]?.resolve(new Int8Array([1]))
    await flush()

    expect(preparer.ready()).toEqual(new Int8Array([1]))
    expect(render.mock.calls).toEqual([[card]])
  })

  it('draws nothing while there is no card', () => {
    const { render } = controlledRender()
    const preparer = new CardPngPreparer(render)

    preparer.update(null)

    expect(render).not.toHaveBeenCalled()
    expect(preparer.ready()).toBeNull()
  })

  it('never hands out the PNG of a card that has since changed', async () => {
    const { render, pending } = controlledRender()
    const preparer = new CardPngPreparer(render)

    preparer.update(aCard('LORA'))
    pending[0]?.resolve(new Int8Array([1]))
    await flush()
    preparer.update(aCard('CAVEAT'))

    expect(preparer.ready()).toBeNull()
    pending[1]?.resolve(new Int8Array([2]))
    await flush()
    expect(preparer.ready()).toEqual(new Int8Array([2]))
  })

  it('draws one card at a time, skipping the changes made meanwhile except the last', async () => {
    const { render, pending } = controlledRender()
    const preparer = new CardPngPreparer(render)
    const last = aCard('ROBOTO')

    preparer.update(aCard('LORA'))
    preparer.update(aCard('CAVEAT'))
    preparer.update(last)
    expect(render).toHaveBeenCalledOnce()
    pending[0]?.resolve(new Int8Array([1]))
    await flush()

    expect(render).toHaveBeenCalledTimes(2)
    expect(render.mock.calls[1]?.[0]).toBe(last)
  })

  it('resolves a waiting click with the current card once it is drawn', async () => {
    const { render, pending } = controlledRender()
    const preparer = new CardPngPreparer(render)

    preparer.update(aCard('LORA'))
    const next = preparer.next()
    preparer.update(aCard('CAVEAT'))
    pending[0]?.resolve(new Int8Array([1]))
    await flush()
    pending[1]?.resolve(new Int8Array([2]))

    await expect(next).resolves.toEqual(new Int8Array([2]))
  })

  it('draws a failed card again when a click asks, rejecting if it fails again', async () => {
    const { render, pending } = controlledRender()
    const preparer = new CardPngPreparer(render)

    preparer.update(aCard())
    pending[0]?.reject(new Error('No PNG'))
    await flush()
    expect(preparer.ready()).toBeNull()
    expect(render).toHaveBeenCalledOnce()

    const retry = preparer.next()
    expect(render).toHaveBeenCalledTimes(2)
    pending[1]?.reject(new Error('No PNG'))
    await expect(retry).rejects.toThrow('The card could not be drawn')

    const success = preparer.next()
    pending[2]?.resolve(new Int8Array([3]))
    await expect(success).resolves.toEqual(new Int8Array([3]))
  })
})
