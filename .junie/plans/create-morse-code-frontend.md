---
sessionId: session-261218-120704-gvgp
---

# Requirements

### Overview & Goals
Turn the existing Vue scaffold into a responsive Morse encoder/decoder that consumes the Spring API and gives users clear validation, progress, result, and error feedback.

### Scope
- Keep the existing single-page Vue 3 + TypeScript + Vite + Tailwind app and assets.
- Use two main panels (Encode and Decode), side by side on desktop and stacked on narrow screens, with `InfoView` below; keep `AppHeader` at the top. This follows your selected layout and the current `MainView.vue` structure.
- Implement the existing API operations for encoding, decoding, and MP3 generation. Add a read-only dictionary endpoint so client validation can use the backend’s canonical `morse.json`.
- Exclude synchronized word highlighting, routing changes, conversion history, and new dark-mode work. Sound synchronization is deferred per your selection.

### Functional Requirements
- Encode accepts letters in either case, digits, symbols present in the backend dictionary, and whitespace for word separation. Normalize case consistently with the backend; reject unsupported symbols before submitting and identify them in the UI. Use the actual dictionary, including `?`, rather than the incomplete generated list in the issue.
- On a valid Encode action, call `POST /api/encode` with `{text}` and render the returned `{morse}`. If sound is enabled, request `POST /api/encode-sound` after encoding and expose usable playback controls for its MP3 response.
- Decode accepts only `.`, `-`, and literal spaces; report invalid characters before sending. Call `POST /api/decode` with `{morse}`, render `{text}`, and present any returned `skippedTokens` as feedback.
- Show loading/disabled states during requests, handle empty input and HTTP/network failures, and use the bottom status area for concise success/error messages.
- Keep labels, keyboard operation, image alternative text, and status announcements accessible.

### Assumptions
- No dictionary-access choice was returned. The plan uses the recommended default: add `GET /api/dictionary`, backed by `MorseDictionary`, rather than duplicating the source file in the frontend build.
- The selected same-origin `/api` approach assumes production hosting also proxies `/api` to Spring; Vite will proxy it to `localhost:8080` during development.

# Technical Design

### Current Implementation
- `morse-code-app/src/components/MainView.vue` already lays out Encode and Decode in a responsive two-column grid with `InfoView` below.
- `Encode.vue`, `Decode.vue`, and `InfoView.vue` are static scaffolds; their inputs, buttons, and outputs are not reactive or connected to the backend. `AppHeader.vue` already imports `logo.png`, and Encode/Decode already import their section images.
- `morse-code-app/vite.config.ts` has no API proxy. The frontend already has TypeScript, Vitest, `vue-tsc`, and Vite build scripts in `package.json`.
- `MorseController` exposes `POST /api/encode`, `POST /api/decode`, and `POST /api/encode-sound`. `MorseService` uppercases encode input, collapses whitespace, and skips unsupported symbols. `MorseDictionary` loads the sole `src/main/resources/morse.json` from the classpath, but exposes no entries or browser endpoint.
- `MorseControllerTest` uses Spring Boot + MockMvc integration tests. `morse-code-app/src/__tests__/App.spec.ts` is a starter test that currently asserts obsolete scaffold text.

### Key Decisions
- Preserve the existing component layout. Keep form inputs/results/loading state local to each panel; have panels report shared status to `MainView`, which supplies it to `InfoView`.
- Centralize typed HTTP operations in a new frontend `morseApi` module. Use `/api` URLs and add a Vite development proxy to `http://localhost:8080`; deployed hosting must route the same path to Spring.
- **Assumption pending confirmation:** expose the backend dictionary as `GET /api/dictionary`, returning the symbol-to-Morse map from `MorseDictionary`. Add a read-only accessor returning its existing unmodifiable map and have `MainView` load the dictionary once, then provide it to Encode for client-side validation. This avoids a second, drifting frontend copy.
- Allow whitespace as encode word separators, validate other characters against uppercase dictionary keys, and preserve the backend’s uppercase behavior. Decode validation remains limited to dots, dashes, and literal spaces.
- For sound, retain the encoded result if audio generation fails; represent the MP3 as a browser Blob/object URL and release the URL when replaced or when the component unmounts. Do not implement timing-based highlighting.
- Follow repository guidance: document new public/protected Java APIs with Javadoc and keep Vue SFCs in `<script setup lang="ts">` with explicit types.

### Data Flow
```mermaid
graph LR
 App[App.vue] --> Main[MainView.vue]
 Main --> Encode[Encode.vue]
 Main --> Decode[Decode.vue]
 Encode --> API[morseApi]
 Decode --> API
 API --> Controller[MorseController]
 Controller --> Service[MorseService]
 Controller --> Sound[MorseSoundService]
 JSON[morse.json] --> Dictionary[MorseDictionary]
 Dictionary --> Controller
 Main --> Info[InfoView.vue]
```

### File Structure
- Modify `src/main/java/it/diamondnet/morse_code/core/MorseDictionary.java` to expose its immutable entries and `src/main/java/it/diamondnet/morse_code/web/controller/MorseController.java` to serve `GET /api/dictionary`.
- Extend `src/test/java/it/diamondnet/morse_code/web/controller/MorseControllerTest.java` for the dictionary contract.
- Add `morse-code-app/src/services/morseApi.ts` for typed encode/decode/sound/dictionary calls and `morse-code-app/src/utils/morseValidation.ts` for pure validation helpers.
- Modify `morse-code-app/vite.config.ts` for the `/api` development proxy; update `morse-code-app/src/components/MainView.vue`, `Encode.vue`, `Decode.vue`, and `InfoView.vue` to connect state, validation, results, errors, and status.
- Replace/update `morse-code-app/src/__tests__/App.spec.ts` and add focused tests for the API module, validation helpers, and interactive components under `morse-code-app/src/**/__tests__/`.

### Risks
- The issue’s listed encode alphabet omits `?`, but `morse.json` includes it; using the endpoint as source of truth resolves this discrepancy.
- A dictionary-fetch failure must not silently fall back to a hard-coded list; show an error and prevent encode until validation data is available.
- `POST /api/encode-sound` returns raw `audio/mpeg`, not JSON. Revoke generated object URLs to avoid resource leaks, and surface playback/network failures without discarding the Morse output.
- Browser same-origin deployment depends on a production reverse proxy, which is not configured in the inspected repository.

# Testing

### Validation Approach
- Add unit tests for the pure validators, typed API functions, and Vue component interactions using the existing Vitest and Vue Test Utils setup.
- Extend the existing Spring MockMvc integration test to verify `GET /api/dictionary` returns the canonical map, including `?`, and does not change current endpoint behavior.
- Run the frontend test suite and `npm run build` in `morse-code-app/`; run `./mvnw test` for the backend contract change.

### Key Scenarios
- Valid lower- and uppercase input, digits, punctuation, and word whitespace pass encode validation; unsupported characters are identified and do not trigger a request.
- Dictionary loading succeeds before Encode becomes available; a failed dictionary request leaves validation unavailable and displays an actionable status.
- Encode and Decode show the server result, expose loading state, and surface 400/network failures. Decode displays returned skipped tokens.
- With sound disabled, encode calls only `/api/encode`; with sound enabled it calls encode then sound, handles the MP3 response, and provides playback state/control.
- Responsive layout retains two conversion panels plus a bottom status area on narrow and wide viewports.

### Edge Cases
- Empty or whitespace-only submissions, newline/tab input under the literal-space Decode rule, punctuation supported by the actual dictionary, and invalid Morse tokens returned in `skippedTokens`.
- Sound succeeds after encoding but playback fails, or sound generation fails after the Morse output has already been rendered; in both cases preserve the text result and show an audio-specific error.
- Replacing audio and unmounting the Encode panel releases any object URL.

# Delivery Steps

### ✓ Step 1: Expose the canonical Morse dictionary through the backend
The Spring API serves the canonical symbol-to-code table from `MorseDictionary` for frontend validation.
- Add a documented read-only accessor in `src/main/java/it/diamondnet/morse_code/core/MorseDictionary.java` that returns the existing unmodifiable symbol-to-code map.
- Extend `src/main/java/it/diamondnet/morse_code/web/controller/MorseController.java` with `GET /api/dictionary` returning that map; do not create a separately maintained dictionary.
- Extend `src/test/java/it/diamondnet/morse_code/web/controller/MorseControllerTest.java` to verify the response and entries such as `?`, while retaining existing endpoint assertions.

### ✓ Step 2: Add typed frontend API, validation helpers, and development proxy
The Vue app has a typed API boundary, reusable validation rules, and a working local `/api` route to Spring.
- Add `morse-code-app/src/services/morseApi.ts` for dictionary, encode, decode, and audio requests with typed payloads, HTTP error handling, and Blob handling for `audio/mpeg`.
- Add `morse-code-app/src/utils/morseValidation.ts` for dictionary-based encode validation and dot/dash/literal-space decode validation, including invalid-symbol reporting.
- Configure `morse-code-app/vite.config.ts` to proxy `/api` to `http://localhost:8080` without rewriting endpoint paths.
- Add Vitest coverage for valid/invalid symbols, whitespace/case behavior, JSON responses, HTTP errors, and MP3 responses.

### ✓ Step 3: Connect Encode, Decode, and shared status UI
The two conversion panels perform validated API requests and render responsive results and user feedback.
- Update `morse-code-app/src/components/MainView.vue` to fetch the dictionary once, pass it to Encode, receive panel status events, and populate `InfoView`.
- Update `Encode.vue` and `Decode.vue` with reactive inputs/results, validation feedback, disabled/loading states, and calls through `morseApi`; preserve existing Tailwind styling and assets.
- Update `InfoView.vue` to accept a typed message/severity and announce status accessibly; keep the two-panel desktop layout, mobile stacking, and bottom status placement.
- Replace the stale `App.spec.ts` assertion and add component tests for successful requests, invalid input blocking, skipped decode tokens, and request failures.

### ✓ Step 4: Add MP3 retrieval and playback controls
The Encode panel can request and play the full Morse MP3 without synchronized highlighting.
- Connect the existing sound checkbox to the sequential encode then `POST /api/encode-sound` flow in `Encode.vue`.
- Add accessible playback controls/state for the returned audio Blob and handle playback or audio-request errors while retaining the encoded Morse output.
- Revoke Blob object URLs when audio is replaced or the component is unmounted; add mocked audio tests for successful playback, failures, and cleanup.
- Verify the finished frontend with the Vitest suite and `npm run build`; verify backend tests with `./mvnw test`.