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
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[aria-label="Decoded text result"]').text()).toBe('HI')
    expect(wrapper.text()).toContain('Skipped unrecognized Morse token: ..-....')
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({ severity: 'warning' })
    expect(fetchMock).toHaveBeenCalledWith('/api/decode', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ morse: '.... .. ..-....' }),
    }))
  })

  it('rejects non-Morse characters before sending', async () => {
    const wrapper = mount(Decode)
    await wrapper.get('textarea').setValue('.-\tX\n')

    expect(wrapper.text()).toContain('Only dots, dashes, and literal spaces are allowed')
    await wrapper.get('form').trigger('submit')

    expect(fetchMock).not.toHaveBeenCalled()
    expect(wrapper.emitted('status')?.at(-1)?.[0]).toMatchObject({ severity: 'error' })
  })

  it('reports request failures in the shared status event', async () => {
    fetchMock.mockRejectedValue(new TypeError('network down'))

    const wrapper = mount(Decode)
    await wrapper.get('textarea').setValue('.-')
    await wrapper.get('form').trigger('submit')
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