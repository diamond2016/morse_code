import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { flushPromises, mount } from '@vue/test-utils'
import App from '../App.vue'

const fetchMock = vi.fn<typeof fetch>()

describe('App', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('loads the dictionary and displays the conversion panels', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ A: '.-', '?': '..--..' }), {
      headers: { 'Content-Type': 'application/json' },
    }))

    const wrapper = mount(App)
    await flushPromises()

    expect(wrapper.text()).toContain('Encode')
    expect(wrapper.text()).toContain('Decode')
    expect(wrapper.text()).toContain('Ready for encoding and decoding.')
    expect(fetchMock).toHaveBeenCalledOnce()
    expect(fetchMock).toHaveBeenCalledWith('/api/dictionary', { method: 'GET' })
  })

  it('reports dictionary load failures and keeps encoding unavailable', async () => {
    fetchMock.mockRejectedValue(new TypeError('network down'))

    const wrapper = mount(App)
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toContain('Could not load the Morse dictionary')
    expect(wrapper.get('button.btn-encode').attributes('disabled')).toBeDefined()
  })
})
