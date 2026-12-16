### Create frontend

The frontend will be so designed:

root: `morse_code-app`

- App.vue: used only only to start application and make routing
- AppHeader.vue contains header with logo
- MainView.vue: the main page, divided in three sections the header and the sections (vertical):

- Encode.vue: section where you input text to be encoded in Morse
- > multiline
- > It has security check (allowed only characters on morse dictionary)
- > On the right top border button with "Encode" trigger the action
- > Right of the button a checkbox "sound". If enabled,  it will encode morse in text, and then produces sound
- > Text encoded is written in the "Decode" view.


- Decode.vue: section where you put morse encoded or you input the morse to decode
- > multiline
- > It has security check (allowed only characters on morse dictionary)
- > On the right top border button with "Decode" trigger the action
- > Morse decoded is written as text in "Encode" view.

### playing sound 

When encode with sound, first shows the Morse encoded then plays teh sound appears a button "Play"

During playing, this is the tricky part, the sound is played and the text of Morse is highlighted in sync 

(this is to decide if possible). 

### images 

Every section has a border (where the button Encode/Decode is). 

The buttons are based on image: see in morse_code-app/ `src/assets/encode.png` and `src/asets/decode.png`. 

There is also a top border logo for the app. Logo top left at `src/assets/logo.png`.

