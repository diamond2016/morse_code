import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { flushPromises, mount } from '@vue/test-utils'
import Decode from '../Decode.vue'

const fetchMock = vi.fn<typeof fetch>()

describe('Decode', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('renders decoded text and skipped tokens from the server', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ text: 'HI', skippedTokens: ['..-....'] }), {
      headers: { 'Content-Type': 'application/json' },
    }))

    const wrapper = mount(Decode)
    await wrapper.get('textarea').setValue('.... .. ..-....')
    await wrapper.get('#morse-decode-form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[aria-label="Decoded text result"]').text()).toBe('HI')
    expect(wrapper.text()).toContain('Skipped unrecognized Morse token: ..-....')
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({ severity: 'warning' })
    expect(fetchMock).toHaveBeenCalledWith('/api/decode', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ morse: '.... .. ..-....' }),
    }))
  })

  it('uploads an audio file and renders the decoded response', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ text: 'SOS', skippedTokens: [] }), {
      headers: { 'Content-Type': 'application/json' },
    }))
    const wrapper = mount(Decode)
    const file = new File(['audio'], 'signal.wav', { type: 'audio/wav' })
    const fileInput = wrapper.get('input[type="file"]')
    Object.defineProperty(fileInput.element, 'files', { value: [file] })
    await fileInput.trigger('change')
    await wrapper.get('#decode-audio-frequency').setValue('700')
    await wrapper.get('#audio-decode-form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[aria-label="Decoded text result"]').text()).toBe('SOS')
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({ severity: 'success' })
    const request = fetchMock.mock.calls[0]?.[1]
    expect(fetchMock).toHaveBeenCalledWith('/api/decode-sound', expect.objectContaining({ method: 'POST' }))
    expect((request?.body as FormData).get('source')).toBe(file)
    expect((request?.body as FormData).get('targetFreqHz')).toBe('700')
  })

  it('rejects non-Morse characters before sending', async () => {
    const wrapper = mount(Decode)
    await wrapper.get('textarea').setValue('.-\tX\n')

    expect(wrapper.text()).toContain('Only dots, dashes, and literal spaces are allowed')
    await wrapper.get('#morse-decode-form').trigger('submit')

    expect(fetchMock).not.toHaveBeenCalled()
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({ severity: 'error' })
  })

  it('reports request failures in the shared status event', async () => {
    fetchMock.mockRejectedValue(new TypeError('network down'))

    const wrapper = mount(Decode)
    await wrapper.get('textarea').setValue('.-')
    await wrapper.get('#morse-decode-form').trigger('submit')
    await flushPromises()

    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({
      message: 'Unable to connect to the Morse service.',
      severity: 'error',
    })
  })

  it('renders the decoded text in a readable size with a tighter layout (issue #2)', () => {
    const wrapper = mount(Decode)

    const output = wrapper.get('[aria-label="Decoded text result"]')
    expect(output.classes()).toContain('text-lg')
    expect(output.classes()).not.toContain('text-sm')

    // The panel must not push the output to the bottom, leaving a large gap.
    expect(wrapper.get('section').classes()).not.toContain('justify-between')
  })
})