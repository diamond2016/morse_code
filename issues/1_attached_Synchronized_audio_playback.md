# Issue #1 — Synchronized audio playback with text highlighting for encoding

> Attachment to GitHub issue [#1](https://github.com/diamond2016/morse_code/issues/1)
> "Add synchronized audio playback with text highlighting for encoding" (state: OPEN, label: `enhancement`).
>
> Status: **plan only — not implemented.** Written 2026-12-20.
>
> This file replaces an earlier draft (2026-12-15) that proposed creating `POST /api/encode-sound`.
> That endpoint, its service, and the frontend "Play sound" player **already exist** and were
> verified against the current codebase before this rewrite. The remaining work in issue #1 is
> only the *synchronization*: a timing timeline from the backend and highlighting in the UI.

---

## 1. Issue requirements (as stated)

- **Synchronized audio:** play the encoded Morse as audio, respecting real Morse timing — the
  standard durations for a dit, a dah, and the pauses between marks, between letters, and between words.
- **Frontend highlighting:** while audio plays, highlight the Morse text in sync with what is being heard.
- **Timing accuracy:** small timing tolerances are acceptable, but pauses should match real Morse
  as closely as possible.
- **Scoping:** implement as an **addition** to the existing "play sound" behavior (do not remove or
  break it). Validate that playback feels smooth and sync is accurate. A future iteration may replace
  the simple "play with sound" behavior with the synchronized one.

## 2. Current state (verified in the codebase)

### 2.1 Backend — audio already works, timing is implicit

| Piece | Location | Behaviour |
|---|---|---|
| `POST /api/encode` | `MorseController.java:67` | `EncodeRequest{text}` → `EncodeResponse{morse}` via `MorseService.encode` |
| `POST /api/encode-sound` | `MorseController.java:81` | `EncodeRequest{text}` → raw MP3 bytes, `produces = "audio/mpeg"` |
| `MorseSoundService.encodeSound` | `core/service/MorseSoundService.java:56` | `encode` → `MorseSoundEncoder.sequence(morse)` → `AudioMixer.mix(sequence)`; rejects `null` and text with no encodable characters with `MorseException` (400) |
| `MorseSoundEncoder.sequence` | `core/audio/MorseSoundEncoder.java:54` | Pure, stateless: Morse string → ordered `List<SoundClip>`; single space = letter gap, four spaces = word gap; first element emits no leading gap |
| `AudioMixerImpl.mix` | `core/audio/impl/AudioMixerImpl.java:82` | JAVE2/FFmpeg: decodes each clip to 16-bit 44.1 kHz mono PCM, concatenates samples, re-encodes with LAME at 192 kbps. It already computes per-clip sample `offsets[]` (line 84–90) but **discards them** |
| `SoundClip` | `core/audio/SoundClip.java:16` | Enum of the five clips; carries only the MP3 filename — **no duration field** |
| Timing rules | `MorseService`, `DESIGN.md`, `README.md` | dot = 1 unit, dash = 3, intra-letter pause = 1, inter-letter pause = 3, inter-word pause = 7; unit = **100 ms** |

Measured clip durations (`ffprobe`, `src/main/resources/sounds/*.mp3`):

| Clip | Measured | Nominal |
|---|---|---|
| `1_dot.mp3` | 0.099977 s | 100 ms |
| `2_dash.mp3` | 0.299977 s | 300 ms |
| `3_pause_symbol.mp3` | 0.099955 s | 100 ms |
| `4_pause_letter.mp3` | 0.299955 s | 300 ms |
| `5_pause_word.mp3` | 0.699955 s | 700 ms |

The clips match nominal timing to ~20 µs, but decoded PCM length after MP3 decode may include
encoder delay/padding per clip (see §5 — calibration step).

### 2.2 Frontend — player exists, no highlighting, no timeline data

| Piece | Location | Behaviour |
|---|---|---|
| `fetchEncodeSound` | `morse-code-app/src/services/morseApi.ts:99` | `POST /api/encode-sound` → `Blob` only |
| `Encode.vue` | `morse-code-app/src/components/Encode.vue` | "Play sound" checkbox; on encode, fetches MP3 blob → `URL.createObjectURL` → native `<audio controls>`; handles only `play`/`pause`/`ended`/`error` events; renders `morseOutput` as plain `<pre>` text |
| Tests | `Encode.spec.ts`, `morseApi.spec.ts` | Cover encode + audio fetch; no `currentTime`/highlight tests |

### 2.3 Gap to close

There is **no API that returns when each Morse symbol sounds**. The only timing information is
inside the MP3 clips. The frontend therefore cannot know which `.` or `-` is audible at any
`audio.currentTime`. The fix must (a) expose a timeline from the backend, derived from the
*same* clip sequence used to build the MP3 (single source of truth), and (b) drive highlighting
from `HTMLAudioElement.currentTime`, not from timers.

## 3. Backend API proposals

### 3.1 Options considered

| # | Proposal | Verdict |
|---|---|---|
| A | New `POST /api/encode-sync` → JSON timeline; reuse `POST /api/encode-sound` for MP3 bytes | **Recommended** |
| B | Single response: JSON `{ morse, events, audio: <base64 MP3> }` | Rejected: +33% payload, no streaming, breaks the existing binary contract if applied to `encode-sound` |
| C | Add `?includeTimeline=true` to `POST /api/encode-sound`, returning `multipart/mixed` (MP3 part + JSON part) | Rejected for v1: `<audio>` cannot consume a multipart body directly; the client must split parts and build two blobs — more code for no gain over A |
| D | Extend `POST /api/encode` with a `timed` flag | Rejected: mixes text encoding with audio timing; the timeline depends on the audio pipeline, not just the dictionary |
| E | WebSocket/SSE streaming of audio + cues | Rejected: overkill for a short, fully precomputable clip |
| F | Client-side Web Audio synthesis (oscillator, no backend audio) | Deferred: perfect sync, but changes the sound character away from the pre-recorded clips and abandons `encode-sound`; keep as a future iteration, not v1 |
| G | Return timeline in an HTTP header / custom header on `encode-sound` | Rejected: headers cannot hold a structured event list cleanly |

### 3.2 Recommended design (A)

Two requests, one core pipeline:

```
POST /api/encode-sync       { "text": "HI" }   → 200 JSON timeline (new)
POST /api/encode-sound      { "text": "HI" }   → 200 audio/mpeg (existing, unchanged)
```

- The frontend issues both in parallel when "Play sound" is on. Each is independently valid, so a
  timeline failure degrades gracefully to today's behaviour (play without highlighting), and an
  audio failure still leaves the timeline (highlighting simply never starts).
- Both endpoints share `MorseService.encode` and `MorseSoundEncoder`, so the timeline and the
  audio are guaranteed to describe the same clip sequence. No second encoding path, no drift
  between what is heard and what is highlighted.
- Naming alternatives considered: `/api/encode-timed`, `/api/encode-highlight`,
  `/api/encode-with-timeline`. `encode-sync` is preferred — it names the feature (sync), not an
  implementation detail, and stays parallel to `encode-sound`.

Request: reuse the existing `EncodeRequest` (`@NotBlank text`), same validation and same error
mapping (`GlobalExceptionHandler` → `ApiError`; blank/empty-encodable → 400, as `encode-sound` does).

Response (see §4 for the format decision and example):

```json
{
  "morse": ".... ..",
  "unitMs": 100,
  "durationMs": 1300,
  "events": [
    { "kind": "DOT", "symbol": ".", "startMs": 0, "endMs": 100, "wordIndex": 0, "letterIndex": 0, "symbolIndex": 0 },
    { "kind": "PAUSE_SYMBOL", "symbol": null, "startMs": 100, "endMs": 200, "wordIndex": 0, "letterIndex": 0, "symbolIndex": 1 },
    { "kind": "DASH", "symbol": "-", "startMs": 600, "endMs": 900, "wordIndex": 0, "letterIndex": 0, "symbolIndex": 3 },
    { "kind": "PAUSE_LETTER", "symbol": null, "startMs": 900, "endMs": 1200, "wordIndex": 0, "letterIndex": 1, "symbolIndex": 0 }
  ]
}
```

## 4. Output format proposals

The timeline must let the frontend answer, for any `audio.currentTime`, "which symbol is
currently sounding?" and "which letter/word is it in?" — without re-implementing Morse timing.

| # | Format | Example shape | Pros | Cons | Verdict |
|---|---|---|---|---|---|
| 1 | **Flat event list** (one entry per clip, pauses included) | `events[]` with `kind`, `symbol`, `startMs`, `endMs`, `wordIndex`, `letterIndex`, `symbolIndex` | 1:1 with the `List<SoundClip>` the mixer plays; trivial binary search by time; pauses are explicit, so "silence between letters" is representable; no ambiguity about which event owns a millisecond | Frontend must group by `letterIndex`/`wordIndex` to render letters | **Recommended** |
| 2 | Letter-grouped tree | `letters[] → { text, startMs, endMs, symbols[] }`, `words[]` | Matches how the eye reads Morse; letter-level highlighting is free | Two representations to keep consistent; word/letter boundaries duplicate the `morse` string | Rejected as wire format; grouping is cheap client-side from flat `letterIndex`/`wordIndex` |
| 3 | Index-aligned map | `{ index, startMs, endMs }` per character of the `morse` string | Simplest rendering: one `<span>` per character | Spaces (letter/word separators) have no sound; a pause must be attached to a neighbouring character, which is ambiguous and hides the pause itself | Rejected |
| 4 | Units-only timeline | `{ startUnit, endUnit }` + top-level `unitMs` | Compact; survives a future speed change by rescaling | Frontend must multiply; less self-describing | Rejected: `startMs`/`endMs` cost nothing and remove a conversion (and a bug source) |
| 5 | Sample-accurate timeline | `{ startSample, endSample, sampleRate }` | Ground truth from the mixer's `offsets[]` | Couples the UI to backend sample rate and MP3 priming; useless until measured (§5) | Future (v2) if nominal drift exceeds tolerance |
| 6 | WebVTT / TTML cue track | `WEBVTT` cues with timestamps | Standard subtitle format | No native binding to `<audio>`; the client must parse and poll anyway; pauses and letter context are awkward | Rejected |

### 4.1 Recommended payload (format 1, fully worked example)

For input `"HI"` (`MorseService.encode` → `".... .."`), `unitMs = 100`:

```json
{
  "morse": ".... ..",
  "unitMs": 100,
  "durationMs": 1300,
  "events": [
    { "kind": "DOT",          "symbol": ".",  "startMs": 0,    "endMs": 100,  "wordIndex": 0, "letterIndex": 0, "symbolIndex": 0 },
    { "kind": "PAUSE_SYMBOL", "symbol": null, "startMs": 100,  "endMs": 200,  "wordIndex": 0, "letterIndex": 0, "symbolIndex": 1 },
    { "kind": "DOT",          "symbol": ".",  "startMs": 200,  "endMs": 300,  "wordIndex": 0, "letterIndex": 0, "symbolIndex": 1 },
    { "kind": "PAUSE_SYMBOL", "symbol": null, "startMs": 300,  "endMs": 400,  "wordIndex": 0, "letterIndex": 0, "symbolIndex": 2 },
    { "kind": "DOT",          "symbol": ".",  "startMs": 400,  "endMs": 500,  "wordIndex": 0, "letterIndex": 0, "symbolIndex": 2 },
    { "kind": "PAUSE_SYMBOL", "symbol": null, "startMs": 500,  "endMs": 600,  "wordIndex": 0, "letterIndex": 0, "symbolIndex": 3 },
    { "kind": "DOT",          "symbol": ".",  "startMs": 600,  "endMs": 700,  "wordIndex": 0, "letterIndex": 0, "symbolIndex": 3 },
    { "kind": "PAUSE_LETTER", "symbol": null, "startMs": 700,  "endMs": 1000, "wordIndex": 0, "letterIndex": 1, "symbolIndex": 0 },
    { "kind": "DOT",          "symbol": ".",  "startMs": 1000, "endMs": 1100, "wordIndex": 0, "letterIndex": 1, "symbolIndex": 0 },
    { "kind": "PAUSE_SYMBOL", "symbol": null, "startMs": 1100, "endMs": 1200, "wordIndex": 0, "letterIndex": 1, "symbolIndex": 1 },
    { "kind": "DOT",          "symbol": ".",  "startMs": 1200, "endMs": 1300, "wordIndex": 0, "letterIndex": 1, "symbolIndex": 1 }
  ]
}
```

Field rules:

- `kind` — the `SoundClip` name (`DOT`, `DASH`, `PAUSE_SYMBOL`, `PAUSE_LETTER`, `PAUSE_WORD`).
- `symbol` — `"."` or `"-"` for tones; `null` for pauses (pauses have no glyph to highlight).
- `startMs`/`endMs` — cumulative, half-open interval `[startMs, endMs)`; `endMs` of event *n* equals
  `startMs` of event *n+1*; `durationMs` is the last event's `endMs` (no trailing pause is emitted,
  matching the encoder's "first element emits no leading gap" rule).
- `wordIndex`/`letterIndex` — zero-based, incrementing on `PAUSE_WORD` / `PAUSE_LETTER` respectively;
  `symbolIndex` — zero-based position of the *next* tone within its letter (pauses carry the index
  of the tone that follows them, so a pause can be highlighted as "the gap before symbol *k*").
- Highlighting granularity is a frontend choice over this data: symbol-level (highlight the active
  `.`/`-`), letter-level (highlight every symbol sharing the active `letterIndex`), or word-level.
  Default: **symbol-level**, with the whole letter subtly tinted — both derive from the same lookup.

## 5. Timing accuracy — nominal vs. measured

Nominal timing (`unitMs × clip units`) is simple and matches the clips to ~20 µs by `ffprobe`.
Three things can still make the *played* MP3 drift from the timeline:

1. **Per-clip MP3 decode padding.** `AudioMixerImpl.decodePcm` decodes each clip separately; each
   decode may contribute encoder delay / priming silence, so the concatenated PCM can be longer
   than `units × 100 ms` per clip, accumulating over a long message.
2. **Final LAME encode priming.** The re-encoded MP3 has its own delay; browsers usually report
   `currentTime` relative to the first audible sample, but this must be verified, not assumed.
3. **`playbackRate`.** If the user changes rate, wall-clock `currentTime` scales while the timeline
   does not. v1: do not expose a rate control (the native `<audio controls>` shows one — see §7.3).

**Calibration step (blocking, before shipping):** decode each of the five clips exactly as
`AudioMixerImpl` does, record decoded PCM sample counts, and compare cumulative offsets against
nominal. If drift stays within **±50 ms over a 10-second message** (the tolerance the issue allows),
ship nominal timing. If not, switch the timeline to measured per-clip durations (format 5 in §4,
or keep `startMs`/`endMs` but compute them from measured durations) and, if needed, trim leading
silence in `decodePcm`. Record the measured numbers in the test that performs the calibration
(see §8) so the decision is reproducible.

## 6. Backend design

Keep the existing pipeline untouched; add a timeline branch that reuses it.

1. **`SoundClip` gains a duration.** Add an `int units` field (`DOT=1`, `DASH=3`,
   `PAUSE_SYMBOL=1`, `PAUSE_LETTER=3`, `PAUSE_WORD=7`) and a `units()` accessor. This is the
   single place where "how long does this clip last" is stated; `MorseSoundEncoder` and the
   timeline builder both read it. Do not hard-code durations in the timeline code.
2. **`MorseSoundEncoder` gains a context-aware traversal.** Add
   `List<TimedClip> timeline(String morse)` returning records carrying the `SoundClip` plus
   `wordIndex`, `letterIndex`, `symbolIndex`, computed in the *same* word/letter/symbol walk as
   `sequence()`. Refactor `sequence()` to delegate (`timeline(morse)` → map to `SoundClip`) so
   there is exactly one traversal — the existing `MorseSoundEncoderTest` cases must pass
   unchanged. `TimedClip` is a `record` in `core/audio` (package-private visibility is fine if
   only the service consumes it; prefer public + Javadoc per `AGENTS.md`).
3. **New service `MorseSyncService`** (`core/service`), depending only on `MorseService` and
   `MorseSoundEncoder` (no `AudioMixer` — no audio bytes are produced). `EncodeSyncResponse
   encodeSync(String text)` mirrors `MorseSoundService.encodeSound`'s guards (`null` → 400,
   no encodable characters → 400), walks `timeline(morse)` accumulating `startMs`/`endMs` from
   `unitMs × clip.units()`, and returns the DTO. A constant `UNIT_MS = 100` (named constant, no
   magic numbers) — the value already documented in `DESIGN.md`/`README.md`.
4. **DTOs in `web/dto`:** `EncodeSyncResponse` (`morse`, `unitMs`, `durationMs`, `events`) and
   `TimedEvent` (`kind`, `symbol`, `startMs`, `endMs`, `wordIndex`, `letterIndex`,
   `symbolIndex`). Follow existing DTO style (Lombok `@Getter`/`@AllArgsConstructor` for the
   response; `symbol` as `String` so Jackson emits JSON `null` for pauses — do not use a
   `Character` with a default value). `kind` serializes as the enum name.
5. **Controller:** add `POST /api/encode-sync` to `MorseController` with `@Operation` /
   `@ApiResponse` annotations matching the other endpoints, delegating to the new service.
   No change to `encode`, `decode`, `encode-sound`, or `GlobalExceptionHandler`.
6. **Speed parameter: deferred.** A `unitMs` request field would require resampling/trimming the
   fixed-duration clips, not just rescaling the timeline. v1 keeps `unitMs` fixed at 100 and
   exposes it in the response so a future speed feature has a contract to change. Note this in
   the endpoint's OpenAPI description.

## 7. Frontend design

Preserve the current flow exactly when the new data is unavailable; add highlighting on top.

1. **API client** (`src/services/morseApi.ts`): add `EncodeSyncResponse` / `TimedEvent`
   interfaces (camelCase as in §4.1) and `fetchEncodeSync(text): Promise<EncodeSyncResponse>`
   using the existing `postJson` helper. `fetchEncodeSound` stays as-is.
2. **Fetch both in parallel** in `Encode.vue`'s `handleEncode` (when "Play sound" is on):
   `Promise.allSettled([fetchEncodeSound, fetchEncodeSync])` so one failure does not cancel the
   other. Audio failure → today's error status; timeline failure → play without highlighting
   (status stays success, no extra message needed beyond the existing one).
3. **Render the Morse output as token spans** instead of a single `<pre>` string: one `<span>`
   per symbol (`.`, `-`) plus separator spans for the single-space / four-space gaps, grouped by
   `wordIndex`/`letterIndex` so letters and words wrap as units. Spans get a stable key from
   `(wordIndex, letterIndex, symbolIndex)`. A `timeline` ref holds the current
   `EncodeSyncResponse | null`; when it is `null`, fall back to the plain `<pre>` rendering
   (current behaviour for `playSound = false`).
4. **Highlighting driver — `requestAnimationFrame`, never timers.** While playing, loop
   `rAF` → read `audioPlayer.currentTime * 1000` → binary-search `events` for the active event
   (last event with `startMs <= t < endMs`) → set `activeKey`. No `setTimeout`/`setInterval`
   scheduling (they drift and break on pause/seek). Cancel the loop on `pause`/`ended`/unmount;
   on `pause`, freeze the highlight at the current position; on `ended`, clear all highlights
   and reset `activeKey`. Seek is handled for free because every frame re-derives state from
   `currentTime`. Extract this into a composable `src/composables/useMorseSync.ts` (per
   `AGENTS.md` naming) taking the `<audio>` element ref and timeline, returning
   `{ activeEvent, isSynced }` — keep `Encode.vue` template-focused.
5. **Playback-rate guard.** If the native controls' rate changes, `currentTime` scales but the
   timeline does not. v1 decision: leave the native controls (no custom rate UI exists), and
   document the known limitation; if a rate control is added later, scale `t` by
   `audio.playbackRate` before the lookup. Do not attempt to fix this by re-fetching.
6. **Accessibility.** Highlighting is visual only: do not move `aria-live` announcements per
   symbol (screen readers would flood). Keep the existing status messages (`Playing Morse
   audio.` / `Morse audio playback finished.`) and `aria-label` on the player. Highlighted
   spans use a distinct background + `font-weight` (not colour alone), respecting the existing
   dark-mode palette.

## 8. Testing strategy

### Backend

- **`MorseSoundEncoderTest` (extend):** `timeline(".")` → one `TimedClip(DOT, 0,0,0)`;
  `timeline(".-")` → dot, `PAUSE_SYMBOL`, dash with correct `symbolIndex` progression;
  `timeline(". ..")` → `PAUSE_LETTER` advances `letterIndex`; `timeline(".    ..")` →
  `PAUSE_WORD` advances `wordIndex`; `null` → `IllegalArgumentException` (same as `sequence`).
  Existing `sequence(...)` tests must pass unchanged after the delegation refactor.
- **`MorseSyncServiceTest` (new, unit):** `"HI"` → `morse=".... .."`, `unitMs=100`,
  `durationMs=1300`, events exactly as §4.1; `null` and `"!!!"`-style no-encodable input →
  `MorseException` 400 (mirror `MorseSoundServiceTest`).
- **`MorseControllerTest` (extend):** `POST /api/encode-sync` with `"HI"` → 200, `$.morse`,
  `$.unitMs=100`, `$.durationMs=1300`, `$.events.length()=11`, first event `kind=DOT`,
  `startMs=0`, `endMs=100`; blank text → 400. Existing `encodeSoundReturnsMp3` unchanged.
- **Calibration test (one-off, kept as documentation):** decode each clip via the same path as
  `AudioMixerImpl.decodePcm` and assert decoded PCM duration vs nominal within the §5 tolerance;
  record measured sample counts in the test's Javadoc. If it fails, that is the signal to switch
  to measured durations — do not weaken the assertion silently.

### Frontend

- **`morseApi.spec.ts` (extend):** `fetchEncodeSync` posts `{ text }` to `/api/encode-sync` and
  parses the timeline shape; non-2xx → `MorseApiError`.
- **`useMorseSync.spec.ts` (new):** with a fake `HTMLAudioElement` and a canned timeline,
  advancing `currentTime` moves `activeEvent` across dot → pause → dash boundaries; pause
  freezes it; `ended` clears it; seek jumps directly to the correct event.
- **`Encode.spec.ts` (extend):** when both fetches succeed, rendering shows one span per symbol
  and the active symbol gets the highlight class while playing; when only `fetchEncodeSound`
  succeeds, playback still works and no spans are highlighted (degradation); when only
  `fetchEncodeSync` succeeds, the Morse text still renders and no audio element appears.
  Mock `requestAnimationFrame`/`cancelAnimationFrame` — do not rely on real timers.

### Manual QA (acceptance gate)

1. Start backend + frontend; encode `"SOS"` and `"HELLO WORLD"` with "Play sound" on.
2. Confirm highlight advances symbol-by-symbol, pauses visibly hold on the previous letter, and
   the inter-word gap (7 units) is clearly longer than the inter-letter gap.
3. Pause mid-playback → highlight freezes; seek → highlight jumps correctly; replay → starts at
   the first symbol. Compare `durationMs` from the API against `ffprobe` duration of the MP3
   returned by `/api/encode-sound` for the same input; drift must be within ±50 ms.

## 9. Implementation steps (ordered)

1. **Calibration first** (§5): measure decoded PCM durations; decide nominal vs. measured.
2. **Backend core:** `SoundClip.units()`; `TimedClip` + `MorseSoundEncoder.timeline()` with
   `sequence()` delegating; extend `MorseSoundEncoderTest`.
3. **Backend service + DTOs:** `MorseSyncService`, `EncodeSyncResponse`, `TimedEvent`;
   add `MorseSyncServiceTest`.
4. **Controller:** `POST /api/encode-sync` + OpenAPI annotations; extend `MorseControllerTest`.
   Run `./mvnw verify` (Checkstyle included).
5. **Frontend client:** types + `fetchEncodeSync` in `morseApi.ts`; extend `morseApi.spec.ts`.
6. **Frontend highlighting:** `useMorseSync.ts` composable; token-span rendering in
   `Encode.vue`; parallel `Promise.allSettled` fetch; keep the plain-`<pre>` fallback.
7. **Frontend tests:** `useMorseSync.spec.ts`, extend `Encode.spec.ts`; run
   `npm run build` (includes `vue-tsc`) and `npm run test:unit`.
8. **Docs:** update `DESIGN.md` (new endpoint row + timeline format) and `README.md` (endpoint
   table, sync description, calibration result). One conventional commit per logical step, e.g.
   `feat(sync): add /api/encode-sync timeline endpoint`, `feat(frontend): highlight Morse
   symbols in sync with audio`.

## 10. Acceptance criteria (mapped to the issue)

- [ ] `POST /api/encode-sync` returns the §4.1 payload for any encodable text; `POST
      /api/encode-sound` is byte-for-byte unchanged in behaviour.
- [ ] With "Play sound" on, each `.`/`-` is highlighted while it sounds, and pauses hold the
      highlight on the preceding letter — for single letters, multi-letter words, and
      multi-word input.
- [ ] Highlight follows pause and seek correctly; `ended` clears all highlights.
- [ ] Highlight drift vs. audible audio ≤ ±50 ms over a 10-second message (manual QA, §8).
- [ ] If the timeline request fails, audio still plays exactly as before (no regression);
      if audio fails, the encoded Morse text still renders.
- [ ] All existing backend and frontend tests pass; `./mvnw verify` and `npm run build` are green.

## 11. Open decisions / future iterations

1. **Nominal vs. measured durations** — decided by the §5 calibration step, not by preference.
2. **Default highlight granularity** — symbol-level (with letter tint) is the recommendation;
   if manual QA shows letter-level reads better for learners, flip the default in the composable
   only (data supports both).
3. **Speed control** — deferred (§6.6); would need clip resampling, not just timeline rescaling.
4. **Replace "play sound"** — per the issue, only after this is validated; the new behaviour
   should then become the default and the old plain-player path removed in a separate change.
5. **Web Audio synthesis (proposal F)** — revisit if the pre-recorded-clip approach ever needs
   per-user speed/pitch control; it would replace, not extend, the current audio pipeline.
6. **Sample-accurate timeline (format 5)** — only if measured drift exceeds tolerance and the
   §5 fix of trimming decode padding is insufficient.

## 12. Conventions to honour

- Javadoc on every new public/protected type, constructor, and method (Checkstyle
  `MissingJavadocType`/`MissingJavadocMethod` active); first line a complete sentence ending
  in a period. 4-space indent, no tabs, lines ≤ 160 chars, braces on all control blocks,
  `switch` needs a `default`, one statement per line, `static final` constants in
  `UPPER_SNAKE_CASE`, no magic numbers.
- Vue 3 `<script setup lang="ts">`, explicit prop/emit/state typing, `computed()` for derived
  state, Tailwind utility classes, composables named `use*` in camelCase.
- Conventional Commits, one logical change per commit.

