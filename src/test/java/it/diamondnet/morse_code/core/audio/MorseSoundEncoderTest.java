package it.diamondnet.morse_code.core.audio;

import it.diamondnet.morse_code.core.exception.MorseException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link MorseSoundEncoder} using in-memory stand-in clips, so no real
 * audio files are required.
 */
class MorseSoundEncoderTest {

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

    private final SoundClips clips = new SoundClips(
            new byte[]{MARK_DOT},
            new byte[]{MARK_DASH},
            new byte[]{MARK_SYMBOL},
            new byte[]{MARK_LETTER},
            new byte[]{MARK_WORD});

    private final MorseSoundEncoder encoder = new MorseSoundEncoder(clips);

    @Test
    void translateDot() {
        assertThat(encoder.translate(".")).isEqualTo(new byte[]{MARK_DOT});
    }

    @Test
    void translateDash() {
        assertThat(encoder.translate("-")).isEqualTo(new byte[]{MARK_DASH});
    }

    @Test
    void translateIntraLetterGap() {
        // A = ".-": dot, symbol pause, dash
        assertThat(encoder.translate(".-")).isEqualTo(new byte[]{MARK_DOT, MARK_SYMBOL, MARK_DASH});
    }

    @Test
    void translateInterLetterGap() {
        // "E I" = ". ..": dot, letter pause, dot, symbol pause, dot
        assertThat(encoder.translate(". ..")).isEqualTo(
                new byte[]{MARK_DOT, MARK_LETTER, MARK_DOT, MARK_SYMBOL, MARK_DOT});
    }

    @Test
    void translateInterWordGap() {
        // "E F" = ".    ..": dot, word pause, dot, symbol pause, dot
        assertThat(encoder.translate(".    ..")).isEqualTo(
                new byte[]{MARK_DOT, MARK_WORD, MARK_DOT, MARK_SYMBOL, MARK_DOT});
    }

    @Test
    void translateRejectsNull() {
        assertThatThrownBy(() -> encoder.translate(null))
                .isInstanceOf(MorseException.class);
    }
}
