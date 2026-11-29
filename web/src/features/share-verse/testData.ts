import { vi } from 'vitest'

import type { ShareCardBackgroundOption, ShareVerseEvents, ShareVerseImageEvents, ShareVerseState } from './model'

export const violet: ShareCardBackgroundOption = {
  name: 'VIOLET',
  startColor: '#4D5C96FF',
  endColor: '#A4699EFF',
  textColor: '#FFFFFFFF',
  subtitleColor: '#FFFFFFB8',
}

export const parchment: ShareCardBackgroundOption = {
  name: 'PARCHMENT',
  startColor: '#F7EDDEFF',
  endColor: '#E9D5BDFF',
  textColor: '#3A2F22FF',
  subtitleColor: '#3A2F22A6',
}

export function aState(overrides: Partial<ShareVerseState> = {}): ShareVerseState {
  return {
    quote: 'For God so loved the world',
    reference: 'John 3:16',
    versionAbbreviation: 'KJV',
    shareText: 'John 3:16 KJV\nFor God so loved the world',
    imageFileName: 'bible_planner_john_3_16.png',
    background: 'VIOLET',
    backgrounds: [violet, parchment],
    customHue: 265,
    customLightness: 42,
    customSaturation: 0.5,
    minCustomLightness: 20,
    maxCustomLightness: 80,
    isColorPickerOpen: false,
    font: 'LORA',
    fonts: ['LORA', 'CAVEAT'],
    isWatermarkShown: true,
    streakDays: 0,
    isStreakShown: false,
    isProUser: false,
    isReady: true,
    ...overrides,
  }
}

export function fakeShareEvents() {
  return {
    handleShareAsTextClick: vi.fn<() => void>(),
    handleShareAsImageClick: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies ShareVerseEvents
}

export function fakeImageEvents() {
  return {
    handleBackgroundClick: vi.fn<(background: string) => void>(),
    handleFontClick: vi.fn<(font: string) => void>(),
    handleCustomColorClick: vi.fn<() => void>(),
    handleCustomColorChange: vi.fn<(hue: number, lightness: number) => void>(),
    handleStreakToggleClick: vi.fn<() => void>(),
    handleWatermarkToggleClick: vi.fn<() => void>(),
    handleShareImageReady: vi.fn<(imageBytes: Int8Array) => void>(),
    handleDownloadImageReady: vi.fn<(imageBytes: Int8Array) => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies ShareVerseImageEvents
}
