import { onBeforeUnmount, ref, watch, type Ref } from 'vue'

import type { EncodeSyncResponse, TimedEvent } from '@/services/morseApi'

/**
 * Synchronizes Morse text highlighting with audio playback.
 *
 * While the player is playing, a `requestAnimationFrame` loop re-derives the
 * active timeline event from `HTMLAudioElement.currentTime` on every frame
 * (media position, in milliseconds), so highlighting follows pauses, seeks,
 * and replay without any timer drift. The loop starts on `play`, freezes the
 * highlight on `pause` (keeping the last event), and clears it on `ended`.
 * When the timeline is replaced or cleared, any frozen highlight is dropped.
 *
 * Highlighting is visual only: this composable never announces events, so
 * screen readers are not flooded with per-symbol messages.
 *
 * @param audioRef Ref to the `<audio>` element, or `null` while no player is rendered.
 * @param timelineRef Ref to the current `EncodeSyncResponse`, or `null` when no
 *   timeline is available (for example when "Play sound" is off or the sync
 *   request failed). A `null` timeline simply yields no active event.
 * @returns `activeEvent` — the timeline event sounding at the current media
 *   position, or `null` when paused at a cleared state, before playback, or
 *   when no timeline is loaded — and `isSynced`, which is `true` only while
 *   the animation loop is running during playback.
 */
export function useMorseSync(
  audioRef: Ref<HTMLAudioElement | null>,
  timelineRef: Ref<EncodeSyncResponse | null>,
) {
  const activeEvent = ref<TimedEvent | null>(null)
  const isSynced = ref(false)
  let frameId: number | null = null
  let attachedElement: HTMLAudioElement | null = null

  function findActiveEvent(events: TimedEvent[], timeMs: number): TimedEvent | null {
    let low = 0
    let high = events.length - 1
    let candidate: TimedEvent | null = null
    while (low <= high) {
      const middle = Math.floor((low + high) / 2)
      const middleEvent = events[middle]
      if (middleEvent && middleEvent.startMs <= timeMs) {
        candidate = middleEvent
        low = middle + 1
      } else {
        high = middle - 1
      }
    }
    if (candidate && timeMs < candidate.endMs) {
      return candidate
    }
    return null
  }

  function stopLoop(clearHighlight: boolean): void {
    if (frameId !== null) {
      cancelAnimationFrame(frameId)
      frameId = null
    }
    isSynced.value = false
    if (clearHighlight) {
      activeEvent.value = null
    }
  }

  function tick(): void {
    const element = audioRef.value
    if (!element) {
      stopLoop(true)
      return
    }
    const timeline = timelineRef.value
    activeEvent.value = timeline ? findActiveEvent(timeline.events, element.currentTime * 1000) : null
    frameId = requestAnimationFrame(tick)
  }

  function handlePlay(): void {
    if (frameId !== null) {
      return
    }
    isSynced.value = true
    frameId = requestAnimationFrame(tick)
  }

  function handlePause(): void {
    stopLoop(false)
  }

  function handleEnded(): void {
    stopLoop(true)
  }

  function attach(element: HTMLAudioElement): void {
    if (attachedElement === element) {
      return
    }
    detach()
    attachedElement = element
    element.addEventListener('play', handlePlay)
    element.addEventListener('pause', handlePause)
    element.addEventListener('ended', handleEnded)
  }

  function detach(): void {
    if (!attachedElement) {
      return
    }
    attachedElement.removeEventListener('play', handlePlay)
    attachedElement.removeEventListener('pause', handlePause)
    attachedElement.removeEventListener('ended', handleEnded)
    attachedElement = null
    stopLoop(true)
  }

  watch(
    audioRef,
    (element) => {
      if (element) {
        attach(element)
      } else {
        detach()
      }
    },
    { immediate: true, flush: 'sync' },
  )

  watch(
    timelineRef,
    () => {
      // A new (or cleared) timeline invalidates any highlight from the previous encode.
      stopLoop(true)
    },
    { flush: 'sync' },
  )

  onBeforeUnmount(() => {
    detach()
  })

  return { activeEvent, isSynced }
}
