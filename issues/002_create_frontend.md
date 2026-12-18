### Create frontend

The frontend will be so designed:

root: `morse_code-app`

- App.vue: used only only to start application and make routing
- AppHeader.vue contains header with logo

- MainView.vue: the main page, divided in 2 sections (plus header) in vertical + a small bottom area:

- Encode.vue: section where you input text to be encoded in Morse
- > multiline
- > It has security check (allowed only characters on morse dictionary)
- > Button with "Encode" trigger the action
- > Right of the button a checkbox "play sound". If enabled,  it will encode morse in text, and then produces sound
- > Text encoded is written in the "encoded test" area.


- Decode.vue: section where you put morse encoded or you input the morse to decode
- > multiline
- > It has security check (allowed only characters on morse dictionary)
- > Button with "Decode" trigger the action
- > Morse decoded is written as text in the "decoded test" area.

- InfoView.vue: Small area bottom, used to display to the user info or error messages

### playing sound 

When encode with sound, after showing the Morse encoded text, it produces sound.  

Calls /api/encode and then /api/encode-sound

System may a new button "Play sound" appear.

Using browser capabilities, user can play the mp3 received from the server.

**Enhancement Step 2**: During playing, this is the tricky part to be studied, the sound is played, word by word, and the text of Morse word corresponding to the sound is highlighted in sync. 

(this is to decide if possible, probably encoding word by word ?). 

### images 

add to every section buttons Encode, Decode  images as background. 

The buttons are based on image: see in morse_code-app/ `src/assets/encode.png` and `src/asets/decode.png`. 

There is also a top border logo for the app. Logo top left at `src/assets/logo.png`.

---
## Frontend Requirements (generated Dec 16 2026)

### 1. Framework & Build
- Vue 3 with Composition API (`<script setup>` syntax)
- TypeScript support (as per DESIGN.md)
- Vite build tool (already configured in morse_code-app/)
- Tailwind CSS 4 for styling (CSS-first with `@theme`)

### 2. Page Structure (initially No Routing)
- MainView.vue - single page containing all content
- Horizontal layout with three sections side-by-side
- No Vue Router needed (it is configured anyway)

### 3. App Header
- AppHeader.vue component
- Display app logo from src/assets/logo.png
- Fixed header at top of page

### 4. Encode Section
- Multiline text input area
- Frontend validation: only allow characters from morse.json dictionary (A-Z, 0-9, + - = ( ) ' ! , . / : ; @)
- Security check: reject/skip characters not in the Morse dictionary
- Encode button using encode.png image
- Sound checkbox: when enabled, triggers /api/encode-sound backend endpoint
- Display area for encoded Morse code output
- Input text should be upper-cased (per backend behavior)

### 5. Decode Section
- Multiline Morse code input area
- Validation: only allow ., -, and space characters
- Decode button using decode.png image
- Display area for decoded text output
- Backend returns {"text": "...", "skippedTokens": [...]}

### 6. Sound Integration
- Sound produced via /api/encode-sound backend endpoint
- When sound checkbox is enabled in Encode section:
  1. Text is encoded to Morse via /api/encode
  2. Then /api/encode-sound is called to get MP3 stream
  3. Audio plays with synchronized highlighting of Morse text
- Play button appears during sound playback
- Highlighted text sync with audio playback (to implement if possible)

### 7. Visual Design
- Border around each section (where Encode/Decode buttons are)
- Top border logo at left side (logo.png)
- Buttons based on images: encode.png and decode.png (already in src/assets/)
- Consistent styling with Tailwind CSS 4

### 8. API Integration
- Backend endpoints to consume:
  - POST /api/encode - {"text": "..."} → {"morse": "..."}
  - POST /api/decode - {"morse": "..."} → {"text": "...", "skippedTokens": [...]}
  - POST /api/encode-sound - {"text": "..."} → MP3 audio stream
- Use Fetch API or axios for HTTP calls
- Handle errors (400 Bad Request for invalid input)

### 9. Input Validation (Don't Trust Backend)
The validation uses the same resource of the backend that is the source of truth, readd only: `morse.json`. 
- Encode: Validate input characters against Morse dictionary before sending
- Decode: Validate Morse code format (only ., -, space) before sending
- Display client-side error messages for invalid input
- Show which characters/tokens are valid/invalid

### 10. State Management
- Reactive text inputs and outputs
- Sound checkbox state (boolean)
- Button loading states
- Error state management

### 11. Testing with Vitest
- Unit tests for components
- API integration tests (mock backend)
- Sound functionality tests (if feasible)
- Validation logic tests

### 12. Asset Usage
- Existing assets in morse_code-app/src/assets/:
  - encode.png - Encode button image
  - decode.png - Decode button image
  - logo.png - Top left app logo
- New assets may be needed for buttons/icons

### 13. Error Handling
- Invalid input feedback (400 Bad Request handling)
- Network error handling
- Display user-friendly error messages
- Empty state handling

### 14. Accessibility (basic)
- Focus management
- Alt text for images
- Keyboard navigation support

### 15. Future considerations (out of scope for now)
- Routing between pages
- Conversion history
- Dark mode
- Advanced sound synchronization

