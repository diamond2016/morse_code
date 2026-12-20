package it.diamondnet.morse_code.core.audio;

/**
 * A single {@link SoundClip} in a Morse playback timeline, together with the position of the
 * following tone in the encoded text.
 *
 * <p>The position fields are zero-based. {@code wordIndex} and {@code letterIndex} identify the
 * word and letter the next tone belongs to, so a pause carries the position of the tone that
 * follows it: {@link SoundClip#PAUSE_SYMBOL} carries the index of the next symbol of the same
 * letter, while {@link SoundClip#PAUSE_LETTER} and {@link SoundClip#PAUSE_WORD} carry
 * {@code symbolIndex} 0, the first symbol of the next letter. The clip's duration in Morse time
 * units is {@link SoundClip#units()}.</p>
 *
 * @param clip        the clip to play
 * @param wordIndex   zero-based index of the word containing the next tone
 * @param letterIndex zero-based index of the letter containing the next tone
 * @param symbolIndex zero-based index of the next tone within its letter
 * @see MorseSoundEncoder#timeline(String)
 */
public record TimedClip(SoundClip clip, int wordIndex, int letterIndex, int symbolIndex) {
}
