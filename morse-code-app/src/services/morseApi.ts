export type MorseDictionary = Readonly<Record<string, string>>

export interface EncodeResponse {
  morse: string
}

export interface DecodeResponse {
  text: string
  skippedTokens: string[]
}

export type TimedEventKind = 'DOT' | 'DASH' | 'PAUSE_SYMBOL' | 'PAUSE_LETTER' | 'PAUSE_WORD'

export interface TimedEvent {
  kind: TimedEventKind
  symbol: string | null
  startMs: number
  endMs: number
  wordIndex: number
  letterIndex: number
  symbolIndex: number
}

export interface EncodeSyncResponse {
  morse: string
  unitMs: number
  durationMs: number
  events: TimedEvent[]
}

export class MorseApiError extends Error {
  readonly status: number | null

  constructor(message: string, status: number | null = null) {
    super(message)
    this.name = 'MorseApiError'
    this.status = status
  }
}

async function requestJson<T>(path: string, options: RequestInit): Promise<T> {
  let response: Response
  try {
    response = await fetch(path, options)
  } catch {
    throw new MorseApiError('Unable to connect to the Morse service.')
  }

  if (!response.ok) {
    throw new MorseApiError(await responseErrorMessage(response), response.status)
  }

  try {
    return await response.json() as T
  } catch {
    throw new MorseApiError('The Morse service returned an invalid response.', response.status)
  }
}

async function responseErrorMessage(response: Response): Promise<string> {
  const fallbackMessage = `The Morse service returned HTTP ${response.status}.`
  const contentType = response.headers.get('content-type') ?? ''

  if (contentType.includes('application/json')) {
    try {
      const payload: unknown = await response.json()
      if (isRecord(payload)) {
        for (const key of ['message', 'detail', 'title']) {
          if (typeof payload[key] === 'string') {
            return payload[key]
          }
        }
      }
    } catch {
      return fallbackMessage
    }
    return fallbackMessage
  }

  try {
    const message = await response.text()
    return message || fallbackMessage
  } catch {
    return fallbackMessage
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function postJson<T>(path: string, payload: object): Promise<T> {
  return requestJson<T>(path, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(payload),
  })
}

/** Retrieves the canonical symbol-to-Morse-code table from the backend. */
export function fetchDictionary(): Promise<MorseDictionary> {
  return requestJson<MorseDictionary>('/api/dictionary', { method: 'GET' })
}

/** Sends text to the backend encoder and returns its Morse representation. */
export function encodeText(text: string): Promise<EncodeResponse> {
  return postJson<EncodeResponse>('/api/encode', { text })
}

/** Sends Morse code to the backend decoder and returns decoded text and skipped tokens. */
export function decodeMorse(morse: string): Promise<DecodeResponse> {
  return postJson<DecodeResponse>('/api/decode', { morse })
}

/** Uploads an audio file to decode Morse and returns decoded text and skipped tokens. */
export function decodeAudio(file: File, targetFreqHz = 600): Promise<DecodeResponse> {
  const formData = new FormData()
  formData.append('source', file)
  formData.append('targetFreqHz', String(targetFreqHz))
  return requestJson<DecodeResponse>('/api/decode-sound', {
    method: 'POST',
    body: formData,
  })
}

/** Requests the timed playback timeline used to highlight Morse symbols in sync with the audio. */
export function fetchEncodeSync(text: string): Promise<EncodeSyncResponse> {
  return postJson<EncodeSyncResponse>('/api/encode-sync', { text })
}

/** Requests the complete Morse audio as an MP3 Blob. */
export async function fetchEncodeSound(text: string): Promise<Blob> {
  let response: Response
  try {
    response = await fetch('/api/encode-sound', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ text }),
    })
  } catch {
    throw new MorseApiError('Unable to connect to the Morse service.')
  }

  if (!response.ok) {
    throw new MorseApiError(await responseErrorMessage(response), response.status)
  }

  return response.blob()
}