# Morse Code — System Design

System design notes for the Morse Code Converter: a Spring Boot backend that
encodes and decodes text and Morse, renders Morse as playable MP3 audio, and a
Vue 3 frontend that drives it through a web UI.

**Status:** v1.1.0 — current release, including the synchronized
audio-highlighting feature (`/api/encode-sync` + `useMorseSync`).

## Backend

### Technology Stack

| Layer | Technology |
|---|---|
| Runtime | Java 25, Spring Boot 4.2 |
| HTTP | Spring Web |
| Documentation | Springdoc OpenAPI / Swagger UI |
| Build | Maven (Checkstyle, Lombok, JaCoCo) |

### API Endpoints

All endpoints live under `/api` and accept and return JSON, except `encode-sound`
which returns a raw MP3 byte stream.

| Method | Path | Description |
|---|---|---|
| GET | `/api/dictionary` | Canonical symbol-to-Morse-code map (insertion-ordered). |
| POST | `/api/encode` | Encode text into Morse code. |
| POST | `/api/decode` | Decode Morse code into text, reporting skipped tokens. |
| POST | `/api/encode-sound` | Encode text into a raw MP3 byte stream (`Content-Type: audio/mpeg`). |
| POST | `/api/encode-sync` | Encode text into a timed playback timeline (JSON) for synchronized highlighting. |

The dictionary is loaded once at startup from `morse.json` into an
insertion-ordered map and is the single source of truth for symbol codes.

### Synchronized timeline

`POST /api/encode-sync` is backed by `MorseSyncService`, which walks the same
`MorseSoundEncoder.timeline(...)` clip sequence used to mix the MP3 in
`MorseSoundService` and accumulates half-open millisecond intervals from each
clip's `units()` at `UNIT_MS = 100`. No audio bytes are produced, so the
timeline cannot drift from what is heard; `encode-sound` and `encode-sync`
share the sequencer instead of duplicating the timing logic. Coverage for the
backend is reported (informationally, without a gate) by JaCoCo during
`./mvnw verify`.

### Package layout

```
src/main/java/it/diamondnet/morse_code/
├── MorseCodeApplication.java        # Spring Boot entry point
├── core/                            # Dictionary, services, domain
│   ├── MorseDictionary.java         # Loads morse.json once (insertion-ordered)
│   ├── DecodeResult.java            # Decode output (text + skipped tokens)
│   ├── exception/MorseException.java
│   ├── service/                     # MorseService, MorseSoundService, MorseSyncService
│   └── audio/                       # SoundClips, SoundClip, TimedClip, MorseSoundEncoder, AudioMixer
└── web/
    ├── controller/                  # MorseController (REST endpoints)
    ├── dto/                         # Request/response records (incl. EncodeSyncResponse, TimedEvent) + ApiError
    └── exception/                   # GlobalExceptionHandler
```

## Frontend

### Technology Stack

| Layer | Technology |
|---|---|
| Framework | Vue 3 (Composition API, `<script setup>`) |
| Language | TypeScript |
| Styling | Tailwind CSS 4 (CSS-first) |
| Build | Vite (proxies `/api` to the backend in dev) |
| Routing | Vue Router (createWebHistory) |
| Assets | PNG images (logo, encode, decode icons) |
| Testing | Vitest |
| Linting | ESLint + Oxlint, Prettier |

### Client API

The frontend talks to the backend through a single typed `fetch` wrapper
(`src/services/morseApi.ts`) that returns a `MorseApiError` carrying the HTTP
status and backend message for both JSON and `audio/mpeg` responses. On mount,
`MainView.vue` fetches `/api/dictionary` once and uses it to validate input
client-side before every request.

When "Play sound" is on, `Encode.vue` fetches `/api/encode-sound` and
`/api/encode-sync` in parallel (`Promise.allSettled`, so either failure degrades
gracefully). `src/composables/useMorseSync.ts` drives highlighting from
`requestAnimationFrame` over `HTMLAudioElement.currentTime`, binary-searching the
timeline events; pauses keep the previous letter tinted, `ended` clears all
highlights, and a `null` timeline falls back to the plain `<pre>` rendering.

## Structure

```
├── pom.xml                          # Maven build (Spring Boot 4.2, Java 25, Checkstyle, JaCoCo)
├── morse-code-app/                    # Vue 3 + TypeScript + Tailwind CSS 4
│   ├── package.json
│   ├── vite.config.ts
│   └── src/
│       ├── components/                # App, header, Encode, Decode, InfoView
│       ├── composables/useMorseSync.ts  # Audio-synced highlighting
│       ├── services/morseApi.ts       # Typed API client
│       ├── utils/morseValidation.ts   # Client-side validation
│       ├── router/index.ts
│       ├── types.ts
│       └── __tests__/                 # Vitest specs, co-located per module
├── src/main/java/it/diamondnet/morse_code/
│   ├── MorseCodeApplication.java
│   ├── core/                          # Dictionary, services, audio
│   └── web/                           # controller, dto, exception
├── src/main/resources/
│   ├── application.yml                # Server port, Swagger UI, logging
│   ├── morse.json                     # Morse table (source of truth)
│   └── sounds/                        # Pre-recorded MP3 clips (only the five numbered ones are loaded)
└── src/test/java/...                  # Unit and integration tests
```

## How to manage pauses

• Dot (·): a short sound, lasting 1 unit of time.
• Dash (─): a long sound, equal to 3 units of time (three times the duration of a dot).
• Pause between dots and dashes of the same letter: a silence of 1 unit.
• Pause between different letters: a silence of 3 units.
• Pause between words: a silence of 7 units.
• Tone: approximately 600–700 Hz.
• Unit length (`UNIT_MS`): 100 ms.
