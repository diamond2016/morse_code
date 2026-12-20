import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { flushPromises, mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import Encode from '../Encode.vue'

const fetchMock = vi.fn<typeof fetch>()
const dictionary = { A: '.-', '?': '..--..' }
const createObjectURLMock = vi.fn<typeof URL.createObjectURL>()
const revokeObjectURLMock = vi.fn<typeof URL.revokeObjectURL>()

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

function runFrame(): void {
  const callback = rafCallback
  rafCallback = null
  callback?.(0)
}

function setAudioTime(wrapper: ReturnType<typeof mount>, seconds: number): void {
  const element = wrapper.get('audio').element as HTMLAudioElement
  Object.defineProperty(element, 'currentTime', { value: seconds, configurable: true })
}

function syncResponse(morse: string, events: unknown[], durationMs: number): Response {
  return new Response(JSON.stringify({ morse, unitMs: 100, durationMs, events }), {
    headers: { 'Content-Type': 'application/json' },
  })
}

const dotDashEvents = [
  { kind: 'DOT', symbol: '.', startMs: 0, endMs: 100, wordIndex: 0, letterIndex: 0, symbolIndex: 0 },
  { kind: 'PAUSE_SYMBOL', symbol: null, startMs: 100, endMs: 200, wordIndex: 0, letterIndex: 0, symbolIndex: 1 },
  { kind: 'DASH', symbol: '-', startMs: 200, endMs: 500, wordIndex: 0, letterIndex: 0, symbolIndex: 1 },
]

const dotDotEvents = [
  { kind: 'DOT', symbol: '.', startMs: 0, endMs: 100, wordIndex: 0, letterIndex: 0, symbolIndex: 0 },
  { kind: 'PAUSE_SYMBOL', symbol: null, startMs: 100, endMs: 200, wordIndex: 0, letterIndex: 0, symbolIndex: 1 },
  { kind: 'DOT', symbol: '.', startMs: 200, endMs: 300, wordIndex: 0, letterIndex: 0, symbolIndex: 1 },
]

describe('Encode', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    createObjectURLMock.mockReset().mockReturnValue('blob:morse-audio')
    revokeObjectURLMock.mockReset()
    rafCallback = null
    nextFrameId = 0
    rafMock.mockClear()
    cancelMock.mockClear()
    vi.stubGlobal('requestAnimationFrame', rafMock)
    vi.stubGlobal('cancelAnimationFrame', cancelMock)
    vi.stubGlobal('fetch', fetchMock)
    vi.stubGlobal('URL', {
      createObjectURL: createObjectURLMock,
      revokeObjectURL: revokeObjectURLMock,
    })
    vi.spyOn(HTMLMediaElement.prototype, 'pause').mockImplementation(() => {})
  })

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
  })

  it('encodes valid text and renders the Morse response', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ morse: '.- ..--..' }), {
      headers: { 'Content-Type': 'application/json' },
    }))

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('a?')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[aria-label="Encoded Morse code result"]').text()).toBe('.- ..--..')
    expect(fetchMock).toHaveBeenCalledWith('/api/encode', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ text: 'a?' }),
    }))
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({
      message: 'Text encoded successfully.',
      severity: 'success',
    })
  })

  it('blocks unsupported characters and identifies them before sending', async () => {
    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A@')

    expect(wrapper.text()).toContain('Unsupported character: “@”')
    await wrapper.get('form').trigger('submit')

    expect(fetchMock).not.toHaveBeenCalled()
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({ severity: 'error' })
  })

  it('reports request failures in the shared status event', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ message: 'Service unavailable.' }), {
      status: 503,
      headers: { 'Content-Type': 'application/json' },
    }))

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({
      message: 'Service unavailable. Encoding failed.',
      severity: 'error',
    })
  })

  it('generates and exposes audio playback controls after encoding', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '.-' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(new Uint8Array([73, 68, 51]), {
        headers: { 'Content-Type': 'audio/mpeg' },
      }))
      .mockResolvedValueOnce(syncResponse('.-', dotDashEvents, 500))

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A')
    await wrapper.get('#encode-play-sound').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(fetchMock).toHaveBeenNthCalledWith(1, '/api/encode', expect.any(Object))
    expect(fetchMock).toHaveBeenNthCalledWith(2, '/api/encode-sound', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ text: 'A' }),
    }))
    expect(fetchMock).toHaveBeenNthCalledWith(3, '/api/encode-sync', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ text: 'A' }),
    }))
    expect(wrapper.get('[aria-label="Encoded Morse code result"]').text()).toBe('.-')
    expect(wrapper.get('audio').attributes()).toMatchObject({
      src: 'blob:morse-audio',
      controls: '',
    })
    expect(createObjectURLMock).toHaveBeenCalledWith(expect.any(Blob))

    await wrapper.get('audio').trigger('play')
    expect(wrapper.text()).toContain('Playing Morse audio.')
    await wrapper.get('audio').trigger('ended')
    expect(wrapper.text()).toContain('Audio ready. Use the player controls to listen.')
  })

  it('retains the Morse output and reports an audio-generation failure', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '.-' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ message: 'Audio unavailable.' }), {
        status: 503,
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(syncResponse('.-', dotDashEvents, 500))

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A')
    await wrapper.get('#encode-play-sound').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[aria-label="Encoded Morse code result"]').text()).toBe('.-')
    expect(wrapper.find('audio').exists()).toBe(false)
    // The timeline still arrived, so the output renders as highlightable tokens.
    expect(wrapper.findAll('.morse-symbol')).toHaveLength(2)
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({
      message: 'Audio unavailable. Morse output is available, but audio generation failed.',
      severity: 'error',
    })
  })

  it('reports playback failures and revokes audio URLs when replaced and unmounted', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '.-' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(new Uint8Array([73]), {
        headers: { 'Content-Type': 'audio/mpeg' },
      }))
      .mockResolvedValueOnce(syncResponse('.-', dotDashEvents, 500))
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '..' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(new Uint8Array([68]), {
        headers: { 'Content-Type': 'audio/mpeg' },
      }))
      .mockResolvedValueOnce(syncResponse('..', dotDotEvents, 300))

    createObjectURLMock
      .mockReturnValueOnce('blob:first')
      .mockReturnValueOnce('blob:second')

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A')
    await wrapper.get('#encode-play-sound').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    await wrapper.get('audio').trigger('error')
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({ severity: 'error' })
    expect(wrapper.get('[aria-label="Encoded Morse code result"]').text()).toBe('.-')

    await wrapper.get('textarea').setValue('?')
    await wrapper.get('form').trigger('submit')
    await flushPromises()
    expect(revokeObjectURLMock).toHaveBeenCalledWith('blob:first')

    wrapper.unmount()
    expect(revokeObjectURLMock).toHaveBeenCalledWith('blob:second')
  })

  it('renders one span per symbol and highlights the active symbol while playing', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '.-' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(new Uint8Array([73, 68, 51]), {
        headers: { 'Content-Type': 'audio/mpeg' },
      }))
      .mockResolvedValueOnce(syncResponse('.-', dotDashEvents, 500))

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A')
    await wrapper.get('#encode-play-sound').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.findAll('.morse-symbol')).toHaveLength(2)
    expect(wrapper.get('[aria-label="Encoded Morse code result"]').text()).toBe('.-')

    setAudioTime(wrapper, 0.05)
    await wrapper.get('audio').trigger('play')
    runFrame()
    await nextTick()
    expect(wrapper.findAll('.morse-symbol')[0]!.attributes('data-active')).toBe('true')
    expect(wrapper.findAll('.morse-symbol')[1]!.attributes('data-active')).toBe('false')

    // During the intra-letter pause no symbol is active, but the letter stays tinted.
    setAudioTime(wrapper, 0.15)
    runFrame()
    await nextTick()
    expect(wrapper.findAll('.morse-symbol').every((symbol) => symbol.attributes('data-active') === 'false')).toBe(true)
    expect(wrapper.find('.morse-letter').attributes('data-letter-active')).toBe('true')

    setAudioTime(wrapper, 0.25)
    runFrame()
    await nextTick()
    expect(wrapper.findAll('.morse-symbol')[1]!.attributes('data-active')).toBe('true')

    // Pausing freezes the highlight; ending clears it.
    await wrapper.get('audio').trigger('pause')
    setAudioTime(wrapper, 0.05)
    runFrame()
    await nextTick()
    expect(wrapper.findAll('.morse-symbol')[1]!.attributes('data-active')).toBe('true')

    await wrapper.get('audio').trigger('ended')
    await nextTick()
    expect(wrapper.findAll('.morse-symbol').every((symbol) => symbol.attributes('data-active') === 'false')).toBe(true)
  })

  it('plays audio without highlighting when the timeline request fails', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '.-' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(new Uint8Array([73, 68, 51]), {
        headers: { 'Content-Type': 'audio/mpeg' },
      }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ message: 'Sync unavailable.' }), {
        status: 503,
        headers: { 'Content-Type': 'application/json' },
      }))

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A')
    await wrapper.get('#encode-play-sound').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('audio').exists()).toBe(true)
    expect(wrapper.findAll('.morse-symbol')).toHaveLength(0)
    expect(wrapper.get('[aria-label="Encoded Morse code result"]').text()).toBe('.-')
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({
      message: 'Text encoded. Morse audio is ready for playback.',
      severity: 'success',
    })

    setAudioTime(wrapper, 0.05)
    await wrapper.get('audio').trigger('play')
    runFrame()
    await nextTick()
    expect(wrapper.findAll('.morse-symbol')).toHaveLength(0)
  })

  it('renders Morse tokens without an audio element when only the timeline request succeeds', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '.-' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ message: 'Audio unavailable.' }), {
        status: 503,
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(syncResponse('.-', dotDashEvents, 500))

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A')
    await wrapper.get('#encode-play-sound').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('audio').exists()).toBe(false)
    expect(wrapper.findAll('.morse-symbol')).toHaveLength(2)
    expect(wrapper.get('[aria-label="Encoded Morse code result"]').text()).toBe('.-')
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({
      message: 'Audio unavailable. Morse output is available, but audio generation failed.',
      severity: 'error',
    })
  })

  it('renders the Morse output in a readable size with a tighter layout (issue #2)', () => {
    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })

    const output = wrapper.get('[aria-label="Encoded Morse code result"]')
    expect(output.classes()).toContain('text-lg')
    expect(output.classes()).not.toContain('text-sm')

    // The panel must not push the output to the bottom, leaving a large gap.
    expect(wrapper.get('section').classes()).not.toContain('justify-between')
  })
})