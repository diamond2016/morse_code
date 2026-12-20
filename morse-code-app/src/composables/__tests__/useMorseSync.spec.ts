import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { mount } from '@vue/test-utils'
import { defineComponent, ref } from 'vue'

import { useMorseSync } from '../useMorseSync'
import type { EncodeSyncResponse } from '@/services/morseApi'

const timeline: EncodeSyncResponse = {
  morse: '.-',
  unitMs: 100,
  durationMs: 500,
  events: [
    { kind: 'DOT', symbol: '.', startMs: 0, endMs: 100, wordIndex: 0, letterIndex: 0, symbolIndex: 0 },
    { kind: 'PAUSE_SYMBOL', symbol: null, startMs: 100, endMs: 200, wordIndex: 0, letterIndex: 0, symbolIndex: 1 },
    { kind: 'DASH', symbol: '-', startMs: 200, endMs: 500, wordIndex: 0, letterIndex: 0, symbolIndex: 1 },
  ],
}

let rafCallback: FrameRequestCallback | null = null
let nextFrameId = 0

const rafMock = vi.fn<(callback: FrameRequestCallback) => number>((callback) => {
  rafCallback = callback
  nextFrameId += 1
  return nextFrameId
})
const cancelMock = vi.fn<(id: number) => void>((id) => {
  if (id === nextFrameId) {
    rafCallback = null
  }
})

function runFrame(timestamp = 0): void {
  const callback = rafCallback
  rafCallback = null
  callback?.(timestamp)
}

function setCurrentTime(element: HTMLAudioElement, seconds: number): void {
  Object.defineProperty(element, 'currentTime', { value: seconds, configurable: true })
}

function mountSync() {
  const audio = ref<HTMLAudioElement | null>(null)
  const timelineRef = ref<EncodeSyncResponse | null>(null)
  let api: ReturnType<typeof useMorseSync> | undefined
  const wrapper = mount(
    defineComponent({
      setup() {
        api = useMorseSync(audio, timelineRef)
        return () => null
      },
    }),
  )
  return { wrapper, audio, timelineRef, api: () => api as ReturnType<typeof useMorseSync> }
}

describe('useMorseSync', () => {
  beforeEach(() => {
    rafCallback = null
    nextFrameId = 0
    rafMock.mockClear()
    cancelMock.mockClear()
    vi.stubGlobal('requestAnimationFrame', rafMock)
    vi.stubGlobal('cancelAnimationFrame', cancelMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('advances activeEvent across dot, pause and dash boundaries and follows seeks', () => {
    const { audio, timelineRef, api } = mountSync()
    const element = document.createElement('audio')
    audio.value = element
    timelineRef.value = timeline

    setCurrentTime(element, 0.05)
    element.dispatchEvent(new Event('play'))
    expect(api().isSynced.value).toBe(true)
    runFrame()
    expect(api().activeEvent.value).toMatchObject({ kind: 'DOT', symbol: '.', startMs: 0 })

    setCurrentTime(element, 0.15)
    runFrame()
    expect(api().activeEvent.value).toMatchObject({ kind: 'PAUSE_SYMBOL', symbol: null, startMs: 100 })

    setCurrentTime(element, 0.25)
    runFrame()
    expect(api().activeEvent.value).toMatchObject({ kind: 'DASH', symbol: '-', startMs: 200 })

    // Seeking backwards jumps straight to the correct event.
    setCurrentTime(element, 0.05)
    runFrame()
    expect(api().activeEvent.value).toMatchObject({ kind: 'DOT', symbol: '.' })
  })

  it('freezes the highlight on pause and clears it on ended', () => {
    const { audio, timelineRef, api } = mountSync()
    const element = document.createElement('audio')
    audio.value = element
    timelineRef.value = timeline

    setCurrentTime(element, 0.05)
    element.dispatchEvent(new Event('play'))
    runFrame()
    expect(api().activeEvent.value).toMatchObject({ kind: 'DOT' })

    element.dispatchEvent(new Event('pause'))
    expect(api().isSynced.value).toBe(false)
    expect(cancelMock).toHaveBeenCalled()
    expect(api().activeEvent.value).toMatchObject({ kind: 'DOT' })

    // No frame runs while paused, so a changed position must not move the highlight.
    setCurrentTime(element, 0.3)
    runFrame()
    expect(api().activeEvent.value).toMatchObject({ kind: 'DOT' })

    element.dispatchEvent(new Event('ended'))
    expect(api().activeEvent.value).toBeNull()
    expect(api().isSynced.value).toBe(false)
  })

  it('stays unsynced when no timeline is loaded', () => {
    const { audio, api } = mountSync()
    const element = document.createElement('audio')
    audio.value = element

    setCurrentTime(element, 0.05)
    element.dispatchEvent(new Event('play'))
    runFrame()
    expect(api().activeEvent.value).toBeNull()
  })

  it('cancels the loop and clears the highlight on unmount', () => {
    const { wrapper, audio, timelineRef, api } = mountSync()
    const element = document.createElement('audio')
    audio.value = element
    timelineRef.value = timeline

    setCurrentTime(element, 0.05)
    element.dispatchEvent(new Event('play'))
    runFrame()
    expect(api().activeEvent.value).toMatchObject({ kind: 'DOT' })

    wrapper.unmount()
    expect(cancelMock).toHaveBeenCalled()
    expect(api().activeEvent.value).toBeNull()
    expect(api().isSynced.value).toBe(false)
  })
})
