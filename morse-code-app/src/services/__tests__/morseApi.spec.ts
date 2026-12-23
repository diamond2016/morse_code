import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { decodeAudio, decodeMorse, encodeText, fetchDictionary, fetchEncodeSound, fetchEncodeSync, MorseApiError } from '../morseApi'

const fetchMock = vi.fn<typeof fetch>()

describe('morseApi', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('fetches the backend dictionary', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ A: '.-' }), {
      headers: { 'Content-Type': 'application/json' },
    }))

    await expect(fetchDictionary()).resolves.toEqual({ A: '.-' })
    expect(fetchMock).toHaveBeenCalledWith('/api/dictionary', { method: 'GET' })
  })

  it('posts the encode and decode payloads', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(JSON.stringify({ morse: '.... ..' }), {
        headers: { 'Content-Type': 'application/json' },
      }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ text: 'HI', skippedTokens: [] }), {
        headers: { 'Content-Type': 'application/json' },
      }))

    await expect(encodeText('Hi')).resolves.toEqual({ morse: '.... ..' })
    await expect(decodeMorse('.... ..')).resolves.toEqual({ text: 'HI', skippedTokens: [] })
    expect(fetchMock).toHaveBeenNthCalledWith(1, '/api/encode', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ text: 'Hi' }),
    }))
    expect(fetchMock).toHaveBeenNthCalledWith(2, '/api/decode', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ morse: '.... ..' }),
    }))
  })

  it('surfaces HTTP failures with status and backend message', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ message: 'Text is required.' }), {
      status: 400,
      headers: { 'Content-Type': 'application/json' },
    }))

    await expect(encodeText('')).rejects.toMatchObject({
      name: 'MorseApiError',
      status: 400,
      message: 'Text is required.',
    })
  })

  it('normalizes network failures to MorseApiError', async () => {
    fetchMock.mockRejectedValue(new TypeError('network down'))

    await expect(fetchDictionary()).rejects.toBeInstanceOf(MorseApiError)
  })

  it('posts the encode-sync payload and parses the timeline', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({
      morse: '.... ..',
      unitMs: 100,
      durationMs: 1300,
      events: [
        { kind: 'DOT', symbol: '.', startMs: 0, endMs: 100, wordIndex: 0, letterIndex: 0, symbolIndex: 0 },
        { kind: 'PAUSE_SYMBOL', symbol: null, startMs: 100, endMs: 200, wordIndex: 0, letterIndex: 0, symbolIndex: 1 },
        { kind: 'DASH', symbol: '-', startMs: 600, endMs: 900, wordIndex: 0, letterIndex: 0, symbolIndex: 3 },
      ],
    }), {
      headers: { 'Content-Type': 'application/json' },
    }))

    await expect(fetchEncodeSync('HI')).resolves.toMatchObject({
      morse: '.... ..',
      unitMs: 100,
      durationMs: 1300,
    })
    expect(fetchMock).toHaveBeenCalledWith('/api/encode-sync', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ text: 'HI' }),
    }))
  })

  it('uploads audio and target frequency as multipart form data', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ text: 'HI', skippedTokens: [] }), {
      headers: { 'Content-Type': 'application/json' },
    }))
    const file = new File(['audio'], 'tone.wav', { type: 'audio/wav' })

    await expect(decodeAudio(file, 700)).resolves.toEqual({ text: 'HI', skippedTokens: [] })

    const request = fetchMock.mock.calls[0]?.[1]
    expect(fetchMock).toHaveBeenCalledWith('/api/decode-sound', expect.objectContaining({ method: 'POST' }))
    expect(request?.headers).toBeUndefined()
    expect(request?.body).toBeInstanceOf(FormData)
    const formData = request?.body as FormData
    expect(formData.get('source')).toBe(file)
    expect(formData.get('targetFreqHz')).toBe('700')
  })

  it('surfaces encode-sync HTTP failures as MorseApiError', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ message: 'Text is required.' }), {
      status: 400,
      headers: { 'Content-Type': 'application/json' },
    }))

    await expect(fetchEncodeSync('')).rejects.toMatchObject({
      name: 'MorseApiError',
      status: 400,
      message: 'Text is required.',
    })
  })

  it('returns MP3 responses as audio Blobs', async () => {
    fetchMock.mockResolvedValue(new Response(new Uint8Array([73, 68, 51]), {
      headers: { 'Content-Type': 'audio/mpeg' },
    }))

    const audio = await fetchEncodeSound('HI')

    expect(audio).toBeInstanceOf(Blob)
    expect(audio.type).toBe('audio/mpeg')
    expect(audio.size).toBe(3)
    expect(fetchMock).toHaveBeenCalledWith('/api/encode-sound', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ text: 'HI' }),
    }))
  })
})