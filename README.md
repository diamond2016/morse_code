# Morse Code Converter

A Spring Boot backend that encodes plain text into Morse code and decodes Morse
code back into text, plus an endpoint that renders text as playable Morse audio
(an MP3 stream built from pre-recorded sound clips). A Vue 3 + TypeScript
frontend provides a responsive, accessible web UI for all three operations.

The backend is a port of an original Python project and follows the ITU Morse
timing rules.

**Status:** v1.2.0 — the current release, adding audio decode plus the
synchronized audio-highlighting feature described below. See
[What's new in v1.2.0](#whats-new-in-v120) and
[What's new in v1.1.0](#whats-new-in-v110).

## Features

- **Text → Morse** — encode text to Morse code.
- **Morse → Text** — decode Morse code, reporting any tokens it cannot map.
- **Morse from audio** — decode Morse code from an uploaded audio file
  (`POST /api/decode-sound`), with an optional target tone frequency.
- **Text → Audio** — encode text to a raw MP3 stream using the standard Morse
  timing (dot, dash, and the symbol / letter / word pauses).
- **Timed timeline** — encode text to a JSON playback timeline
  (`/api/encode-sync`) derived from the same clip sequence as the MP3, so the
  UI can highlight each symbol in sync with the audio.
- **Complete dictionary** — the full ITU table (A–Z, 0–9 and the symbols
  `+ - = ( ) ' ! , . / : ; ? @`) loaded once from `morse.json`.
- **OpenAPI / Swagger UI** — interactive docs at `/swagger-ui.html`.
- **Web UI** — a Vue 3 + TypeScript frontend at `morse-code-app/` with live
  validation, an embedded audio player, dark mode, and a responsive, accessible
  layout.

## Technology

| Layer | Technology |
|---|---|
| Runtime | Java 25, Spring Boot 4.2 |
| HTTP | Spring Web |
| Documentation | Springdoc OpenAPI / Swagger UI |
| Build | Maven (Checkstyle, Lombok, JaCoCo) |
| Frontend | Vue 3 + TypeScript + Tailwind CSS 4 (see [Frontend](#frontend)) |

## What's new in v1.2.0

- **Audio decode** — new `POST /api/decode-sound` endpoint (`MorseAudioDecoderService`)
  decodes Morse code from an uploaded audio file. It accepts a multipart `source` field and
  an optional `targetFreqHz` (default `600` Hz, accepted range `1–3950` Hz), returns
  `{"text": "...", "skippedTokens": [...]}`, and deletes the staged temporary file
  afterwards (including on failure).
- **Morse audio preprocessing** — `MorseAudioPreprocessorImpl` now runs its filter in
  Hertz, improving tone detection for decoded audio.
- **Release** — tagged and published as `v1.2.0` on GitHub.

## What's new in v1.1.0

- **Synchronized audio highlighting** — new `POST /api/encode-sync` endpoint
  (`MorseSyncService`) returns a timed event timeline built from the same clip
  sequence as `encode-sound`, and the Vue UI (`useMorseSync`) highlights each
  Morse symbol in sync with playback. If the timeline request fails, audio
  still plays as before.
- **Coverage reporting** — `./mvnw verify` now also generates a JaCoCo report
  at `target/site/jacoco/` (informational only; no minimum-coverage gate).
- **Versions** — backend (`pom.xml`) and frontend (`package.json`) bumped from
  `1.0.0` to `1.1.0`.

## API

All endpoints accept and return JSON (except `encode-sound`, which returns a raw
MP3 byte stream).

| Method | Path | Description |
|---|---|---|
| GET | `/api/dictionary` | Get the canonical symbol-to-Morse-code map. |
| POST | `/api/encode` | Encode text into Morse code. |
| POST | `/api/decode` | Decode Morse code into text. |
| POST | `/api/encode-sound` | Encode text into a raw MP3 byte stream (`Content-Type: audio/mpeg`). |
| POST | `/api/encode-sync` | Encode text into a timed playback timeline (JSON) for synchronized highlighting. |
| POST | `/api/decode-sound` | Decode Morse code from an uploaded audio file (multipart), with an optional target tone frequency. |

### Dictionary

```bash
curl -s http://localhost:8080/api/dictionary
# {"A":".-","B":"-..."}
```

Returns the insertion-ordered symbol-to-code map. The frontend fetches this once
at startup to validate input before every request.

### Encode

```bash
curl -s -X POST http://localhost:8080/api/encode \
  -H "Content-Type: application/json" -d '{"text":"HI"}'
# {"morse":".... .."}
```

The request body is `{"text": "..."}`; the response is `{"morse": "..."}`.
Text is upper-cased, whitespace runs are collapsed to a single space, and
characters absent from the dictionary are skipped.

### Decode

```bash
curl -s -X POST http://localhost:8080/api/decode \
  -H "Content-Type: application/json" -d '{"morse":".. -"}'
# {"text":"IE","skippedTokens":[]}
```

The request body is `{"morse": "..."}`; the response is
`{"text": "...", "skippedTokens": [...]}`. Words are split on runs of four or
more spaces; unrecognised tokens are returned in `skippedTokens`.

### Encode to audio (MP3)

```bash
curl -s -X POST http://localhost:8080/api/encode-sound \
  -H "Content-Type: application/json" -d '{"text":"HI"}' -o hi.mp3
```

The response is the MP3 bytes with `Content-Type: audio/mpeg`. Input that is
`null`, blank, or contains no encodable characters is rejected with `400
Bad Request` rather than an empty stream.

### Encode-sync (timed timeline)

```bash
curl -s -X POST http://localhost:8080/api/encode-sync \
  -H "Content-Type: application/json" -d '{"text":"HI"}'
# {"morse":".... ..","unitMs":100,"durationMs":1300,"events":[...]}
```

Returns the Morse code plus a flat event list describing the same clip sequence
`encode-sound` plays: each event has a `kind` (`DOT`, `DASH`, `PAUSE_SYMBOL`,
`PAUSE_LETTER`, `PAUSE_WORD`), a `symbol` (`.`/`-` for tones, `null` for pauses), a
half-open `[startMs, endMs)` interval, and the `wordIndex`/`letterIndex`/`symbolIndex`
of the following tone. Intervals are contiguous and `durationMs` is the last event's
`endMs`. The time unit is fixed at 100 ms. Timings use nominal clip durations
(`unitMs × units`); decoded PCM was calibrated against this and measured within
0.05 ms per clip, so drift stays well under the ±50 ms tolerance.

### Decode from audio

```bash
curl -s -X POST http://localhost:8080/api/decode-sound \
  -F "source=@test.mp3"
# {"text":"HELLO","skippedTokens":[]}
```

Uploads an audio file (`multipart/form-data`, field `source`) and decodes the Morse
code it contains. `targetFreqHz` is optional and defaults to `600` Hz; values outside
`1–3950` Hz are rejected with `400 Bad Request`. The staged temporary file is deleted
after decoding, including when decoding fails. Input with no decodable Morse is rejected
with `400 Bad Request`.

### Errors

Invalid input returns `400 Bad Request` with a JSON body describing the problem
(for example `{"text": "text is required"}`).

## Morse timing rules

| Element | Duration |
|---|---|
| Dot (`·`) | 1 unit |
| Dash (`─`) | 3 units |
| Pause within a letter (between symbols) | 1 unit |
| Pause between letters | 3 units |
| Pause between words | 7 units |
| Tone | ~600–700 Hz |
| Unit length (`UNIT_MS`) | 100 ms |

## Project layout

```
morse-code/
├── src/main/java/it/diamondnet/morse_code/
│   ├── MorseCodeApplication.java        # Spring Boot entry point
│   ├── core/                            # Dictionary, services, domain
│   │   ├── MorseDictionary.java         # Loads morse.json once (insertion-ordered)
│   │   ├── service/                     # MorseService, MorseSoundService, MorseSyncService
│   │   └── audio/                       # SoundClips, SoundClip, TimedClip, MorseSoundEncoder, AudioMixer
│   └── web/
│       ├── controller/                  # MorseController (REST endpoints)
│       ├── dto/                         # Request/response records (incl. EncodeSyncResponse, TimedEvent)
│       └── exception/                   # Global error handling
├── src/main/resources/
│   ├── application.yml                  # Server port, Swagger UI, logging
│   ├── morse.json                       # Morse table (source of truth)
│   └── sounds/                          # 5 pre-recorded MP3 clips (the only ones loaded at runtime)
└── src/test/java/...                    # Unit and integration tests
```

## Building and running

```bash
# Run the API (http://localhost:8080, Swagger UI at /swagger-ui.html)
./mvnw spring-boot:run

# Run the tests
./mvnw test

# Full build (compiles, runs tests, Checkstyle, JaCoCo report)
./mvnw verify
```

`./mvnw verify` writes the coverage report to `target/site/jacoco/index.html`.

## Dictionary and sounds

- **`src/main/resources/morse.json`** — the Morse table, loaded once at startup
  into an insertion-ordered map. It is the single source of truth for symbol
  codes; add or correct entries there.
- **`src/main/resources/sounds/`** — the five MP3 clips used by the audio
  endpoint (`1_dot.mp3`, `2_dash.mp3`, `3_pause_symbol.mp3`,
  `4_pause_letter.mp3`, `5_pause_word.mp3`).

## Frontend

A Vue 3 + TypeScript + Tailwind CSS 4 frontend lives under `morse-code-app/`. It
provides a responsive, accessible web UI that drives the backend API: type text to
encode it to Morse (with an option to play the generated audio), enter Morse code
to decode it, and view live status and validation feedback.

![example frontend](morse-code-app/public/morse-code.png)

### Running the frontend

Start the Spring Boot app first, then run the dev server. Vite proxies `/api`
requests to the backend (`http://localhost:8080`), so the UI and API talk over a
single origin.

```sh
cd morse-code-app
npm install
npm run dev
```

Build a static bundle into `dist/` for deployment:

```sh
npm run build
```

Other scripts: `npm run preview` (preview the production build),
`npm run test:unit` (Vitest), and `npm run lint` (ESLint + Oxlint).

### Structure

```
morse-code-app/src/
├── components/                    # Vue 3 SFCs (<script setup lang="ts">)
│   ├── App.vue                    # Root layout: header + main view
│   ├── AppHeader.vue              # Branding header
│   ├── MainView.vue               # Loads the dictionary, hosts the panels
│   ├── Encode.vue                 # Text → Morse, with optional audio playback
│   ├── Decode.vue                 # Morse → Text
│   └── InfoView.vue               # Colored status banner
├── composables/useMorseSync.ts    # Syncs highlighting with audio playback
├── services/morseApi.ts           # Typed API client (fetch wrapper)
├── utils/morseValidation.ts       # Client-side input validation
├── router/index.ts                # Vue Router setup
├── types.ts                       # Shared types
└── __tests__/                     # Vitest specs, co-located per module
```

### Highlights

- **Typed API client** — a `fetch` wrapper (`services/morseApi.ts`) with a
  `MorseApiError` that surfaces backend messages and HTTP status for both JSON
  and binary (`audio/mpeg`) responses.
- **Live validation** — the dictionary is fetched once at startup and used to
  validate input client-side before every request.
- **Audio playback** — encode can fetch the MP3 stream and play it through an
  embedded `<audio>` player, with object-URL cleanup on unmount.
- **Synchronized highlighting** — when "Play sound" is on, the UI also fetches the
  `/api/encode-sync` timeline and highlights each Morse symbol (with its letter
  tinted through pauses) in sync with the audio, driven by
  `requestAnimationFrame` over `audio.currentTime` (`src/composables/useMorseSync.ts`).
  If the timeline request fails, audio still plays exactly as before.
- **Responsive & accessible** — a two-panel grid that stacks on mobile, ARIA
  roles/labels, and light/dark theming via Tailwind `dark:` variants.
- **Tests & linting** — Vitest unit tests plus ESLint/Oxlint and Prettier.

## Documentation

- **`AGENTS.md`** — conventions for AI agents and contributors (Javadoc,
  Conventional Commits, naming, Checkstyle).
- **`DESIGN.md`** — system design notes (stack, endpoints, timing rules).
