from pydub import AudioSegment
from pydub.generators import Sine

# Impostazioni base
FREQ = 600          # Frequenza in Hz
UNIT_MS = 100       # Durata di 1 unità in millisecondi (100 ms ≈ 12 parole/minuto)
FADE_MS = 5         # Fade per evitare click audio

# Generazione dei toni e dei silenzi
dot = Sine(FREQ).to_audio_segment(duration=UNIT_MS).fade_in(FADE_MS).fade_out(FADE_MS)
dash = Sine(FREQ).to_audio_segment(duration=UNIT_MS * 3).fade_in(FADE_MS).fade_out(FADE_MS)

pause_symbol = AudioSegment.silent(duration=UNIT_MS)
pause_letter = AudioSegment.silent(duration=UNIT_MS * 3)
pause_word = AudioSegment.silent(duration=UNIT_MS * 7)

# Esportazione in MP3
files = {
    "1_dot.mp3": dot,
    "2_dash.mp3": dash,
    "3_pause_symbol.mp3": pause_symbol,
    "4_pause_letter.mp3": pause_letter,
    "5_pause_word.mp3": pause_word,
}

for filename, audio in files.items():
    audio.export(filename, format="mp3", bitrate="192k")
    print(f"Creato: {filename}")
