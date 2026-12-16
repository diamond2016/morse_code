package it.diamondnet.morse_code.core.audio;

import it.diamondnet.morse_code.core.exception.MorseException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Translates a Morse string into a single MP3 byte stream by concatenating the
 * pre-recorded {@link SoundClips} according to the Morse timing rules.
 *
 * <p>The Morse string produced by {@link it.diamondnet.morse_code.core.service.MorseService}
 * uses a single space to separate letters within a word and four spaces to separate words;
 * this class maps each element to the matching clip:</p>
 * <ul>
 *     <li>{@code .} -&gt; the dot clip; {@code -} -&gt; the dash clip;</li>
 *     <li>the gap between two symbols of the same letter -&gt; the symbol-pause clip;</li>
 *     <li>the gap between two letters -&gt; the letter-pause clip;</li>
 *     <li>the gap between two words -&gt; the word-pause clip.</li>
 * </ul>
 *
 * <p>The class is stateless and thread-safe: {@link #translate(String)} allocates a fresh
 * output stream on every call and never retains the supplied input.</p>
 *
 * @see SoundClips
 * @see it.diamondnet.morse_code.core.service.MorseService
 */
@Component
public class MorseSoundEncoder {

    /** Four spaces separating two words in the Morse representation. */
    private static final String WORD_SEPARATOR = "    ";

    /** Single space separating two letters within a word. */
    private static final String LETTER_SEPARATOR = " ";

    private final SoundClips soundClips;

    /**
     * @param soundClips the pre-recorded audio clips to concatenate
     */
    public MorseSoundEncoder(SoundClips soundClips) {
        this.soundClips = soundClips;
    }

    /**
     * Translates a Morse string into a concatenated MP3 byte stream.
     *
     * <p>Dots and dashes are emitted as their tone clips; the gap between two symbols of the
     * same letter uses the symbol-pause clip, the gap between two letters uses the letter-pause
     * clip, and the gap between two words uses the word-pause clip. Characters other than
     * {@code .} and {@code -} are skipped.</p>
     *
     * @param morse the Morse string made of {@code .}, {@code -}, single spaces (letter gaps)
     *              and four-space runs (word gaps)
     * @return the concatenated MP3 bytes (never {@code null})
     * @throws MorseException if {@param morse} is {@code null}
     */
    public byte[] translate(String morse) {
        if (morse == null) {
            throw new MorseException("morse must not be null", HttpStatus.BAD_REQUEST);
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        String[] words = morse.split(WORD_SEPARATOR, -1);
        for (int wordIndex = 0; wordIndex < words.length; wordIndex++) {
            String word = words[wordIndex];
            if (word.isEmpty()) {
                continue;
            }
            appendGap(output, wordIndex == 0, soundClips.pauseWord());
            String[] letters = word.split(LETTER_SEPARATOR, -1);
            for (int letterIndex = 0; letterIndex < letters.length; letterIndex++) {
                String letter = letters[letterIndex];
                if (letter.isEmpty()) {
                    continue;
                }
                appendGap(output, letterIndex == 0, soundClips.pauseLetter());
                appendSymbols(output, letter);
            }
        }
        return output.toByteArray();
    }

    /**
     * Appends the tone clips for each symbol of a single letter, inserting the symbol-pause
     * clip between consecutive symbols.
     *
     * @param output the stream being built
     * @param letter a single letter's Morse representation
     */
    private void appendSymbols(ByteArrayOutputStream output, String letter) {
        for (int index = 0; index < letter.length(); index++) {
            char symbol = letter.charAt(index);
            if (index > 0) {
                appendBytes(output, soundClips.pauseSymbol());
            }
            appendTone(output, symbol);
        }
    }

    /**
     * Writes the MP3 bytes for a single tone, mapping {@code .} to the dot clip and {@code -}
     * to the dash clip; any other character is skipped.
     *
     * @param output the stream being built
     * @param symbol the Morse symbol to play
     */
    private void appendTone(ByteArrayOutputStream output, char symbol) {
        byte[] clip;
        if (symbol == '.') {
            clip = soundClips.dot();
        } else if (symbol == '-') {
            clip = soundClips.dash();
        } else {
            return;
        }
        appendBytes(output, clip);
    }

    /**
     * Writes {@param gap} bytes before the following tone when {@param isFirst} is {@code false},
     * so the first element of its kind emits no leading gap.
     *
     * @param output the stream being built
     * @param isFirst whether this element is the first of its kind (no preceding gap)
     * @param gap the gap clip to write before the tone, or nothing when {@param isFirst}
     */
    private void appendGap(ByteArrayOutputStream output, boolean isFirst, byte[] gap) {
        if (!isFirst) {
            appendBytes(output, gap);
        }
    }

    /**
     * Copies {@param bytes} into {@param output}, propagating any {@link IOException} as a
     * {@link RuntimeException} because a {@link ByteArrayOutputStream} never fails.
     *
     * @param output the stream being built
     * @param bytes the bytes to append
     */
    private void appendBytes(ByteArrayOutputStream output, byte[] bytes) {
        try {
            output.write(bytes);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
