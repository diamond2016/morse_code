import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { flushPromises, mount } from '@vue/test-utils'
import Encode from '../Encode.vue'

const fetchMock = vi.fn<typeof fetch>()
const dictionary = { A: '.-', '?': '..--..' }
const createObjectURLMock = vi.fn<typeof URL.createObjectURL>()
const revokeObjectURLMock = vi.fn<typeof URL.revokeObjectURL>()

describe('Encode', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    createObjectURLMock.mockReset().mockReturnValue('blob:morse-audio')
    revokeObjectURLMock.mockReset()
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

    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })
    await wrapper.get('textarea').setValue('A')
    await wrapper.get('#encode-play-sound').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[aria-label="Encoded Morse code result"]').text()).toBe('.-')
    expect(wrapper.find('audio').exists()).toBe(false)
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
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '..' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(new Uint8Array([68]), {
        headers: { 'Content-Type': 'audio/mpeg' },
      }))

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

  it('renders the Morse output in a readable size with a tighter layout (issue #2)', () => {
    const wrapper = mount(Encode, { props: { dictionary, dictionaryLoading: false } })

    const output = wrapper.get('[aria-label="Encoded Morse code result"]')
    expect(output.classes()).toContain('text-lg')
    expect(output.classes()).not.toContain('text-sm')

    // The panel must not push the output to the bottom, leaving a large gap.
    expect(wrapper.get('section').classes()).not.toContain('justify-between')
  })
})