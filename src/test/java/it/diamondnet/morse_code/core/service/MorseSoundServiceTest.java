package it.diamondnet.morse_code.core.service;

import it.diamondnet.morse_code.core.MorseDictionary;
import it.diamondnet.morse_code.core.audio.MorseSoundEncoder;
import it.diamondnet.morse_code.core.audio.SoundClips;
import it.diamondnet.morse_code.core.exception.MorseException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link MorseSoundService} wiring the real {@link MorseService} to a
 * {@link MorseSoundEncoder} backed by in-memory stand-in clips.
 */
class MorseSoundServiceTest {

    /** Stand-in byte for the dot clip. */
    private static final byte MARK_DOT = 1;

    /** Stand-in byte for the dash clip. */
    private static final byte MARK_DASH = 2;

    /** Stand-in byte for the symbol-pause clip. */
    private static final byte MARK_SYMBOL = 3;

    /** Stand-in byte for the letter-pause clip. */
    private static final byte MARK_LETTER = 4;

    /** Stand-in byte for the word-pause clip. */
    private static final byte MARK_WORD = 5;

    private final MorseSoundService service = new MorseSoundService(
            new MorseService(new MorseDictionary()),
            new MorseSoundEncoder(new SoundClips(
                    new byte[]{MARK_DOT},
                    new byte[]{MARK_DASH},
                    new byte[]{MARK_SYMBOL},
                    new byte[]{MARK_LETTER},
                    new byte[]{MARK_WORD})));

    @Test
    void encodeSoundRejectsNull() {
        assertThatThrownBy(() -> service.encodeSound(null))
                .isInstanceOf(MorseException.class);
    }

    @Test
    void encodeSoundRejectsNoEncodableCharacters() {
        assertThatThrownBy(() -> service.encodeSound("   "))
                .isInstanceOf(MorseException.class);
    }

    @Test
    void encodeSoundEncodesSingleLetter() {
        assertThat(service.encodeSound("E")).isEqualTo(new byte[]{MARK_DOT});
    }

    @Test
    void encodeSoundEncodesLettersAndWordGap() {
        // "E I" -> ".    .." -> dot, word pause, dot, symbol pause, dot
        assertThat(service.encodeSound("E I")).isEqualTo(
                new byte[]{MARK_DOT, MARK_WORD, MARK_DOT, MARK_SYMBOL, MARK_DOT});
    }
}
