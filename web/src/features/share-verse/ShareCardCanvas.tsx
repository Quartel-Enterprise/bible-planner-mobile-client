import { useEffect, useRef, useState } from 'react'

import { CARD_HEIGHT, CARD_WIDTH, cardAssets, drawCard, type CardContent } from './shareCard'

/*
 * Why: the card's preview draws with drawCard, as the shared image does, so what is shared is what the user saw. It
 * draws at once with what is there (the font's fallback, no logo) and again once the font and logo load.
 */
export function ShareCardCanvas({ content, label }: { content: CardContent; label: string }) {
  const canvasRef = useRef<HTMLCanvasElement>(null)
  const [assets, setAssets] = useState<{ font: string; logo: HTMLImageElement | null } | null>(null)
  useEffect(() => {
    let isActive = true
    void cardAssets(content.font).then((logo) => {
      if (isActive) setAssets({ font: content.font, logo })
    })
    return () => {
      isActive = false
    }
  }, [content.font])
  useEffect(() => {
    const canvas = canvasRef.current
    if (!canvas) return
    const scale = window.devicePixelRatio || 1
    const width = Math.round(CARD_WIDTH * scale)
    const height = Math.round(CARD_HEIGHT * scale)
    // Why: setting a canvas's size reallocates its pixels, so it is only set when it changes, not on each slider step.
    if (canvas.width !== width) canvas.width = width
    if (canvas.height !== height) canvas.height = height
    const context = canvas.getContext('2d')
    if (!context) return
    drawCard(context, content, scale, assets?.logo ?? null)
  }, [content, assets])
  return (
    <canvas
      ref={canvasRef}
      role="img"
      aria-label={label}
      className="shrink-0 rounded-[22px] shadow-lg"
      style={{ width: CARD_WIDTH, height: CARD_HEIGHT }}
    />
  )
}
